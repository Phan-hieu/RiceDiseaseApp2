package com.example.ricediseaseapp2

import android.Manifest
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope

// Thư viện cần thiết
import com.github.chrisbanes.photoview.PhotoView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

// --- IMPORT DATABASE (Đã thêm mới) ---
import com.example.ricediseaseapp2.database.AppDatabase
import com.example.ricediseaseapp2.database.HistoryRecord

class MainActivity : AppCompatActivity() {

    // ==========================================
    // 1. CẤU HÌNH HỆ THỐNG
    // ==========================================
    companion object {
        private const val MODEL_NAME = "rice_efficientnet_b1_final.tflite"
        private const val LABELS_FILE = "labels.txt"
        private const val INPUT_SIZE = 240
        private const val CONFIDENCE_THRESHOLD = 60.0f
    }

    // Biến AI
    private lateinit var interpreter: Interpreter
    private lateinit var labels: List<String>

    // Biến xử lý ảnh
    private var currentPhotoPath: String = ""
    private var currentBitmap: Bitmap? = null
    private var currentDiseaseName: String = ""
    private var currentRawLabel: String = ""

    // ...
    private var currentConfidence: Float = 0.0f // <--- THÊM BIẾN NÀY
    // ...
    // UI Components
    private val imgView by lazy { findViewById<ImageView>(R.id.imageView) }
    private val tvResult by lazy { findViewById<TextView>(R.id.tvResult) }
    private val btnCamera by lazy { findViewById<Button>(R.id.btnTakePhoto) }
    private val btnGallery by lazy { findViewById<Button>(R.id.btnSelectImage) }
    private val btnConsult by lazy { findViewById<Button>(R.id.btnConsult) }
    private val btnHistory by lazy { findViewById<Button>(R.id.btnHistory) }

    // ==========================================
    // 2. KHỞI TẠO CÁC LAUNCHER
    // ==========================================
    private val requestCameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) openCamera()
        else Toast.makeText(this, "Cần cấp quyền Camera!", Toast.LENGTH_SHORT).show()
    }

    private val pickCamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) processImage(getRotatedBitmap(currentPhotoPath))
    }

    private val pickGallery = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        // Lưu ý: Ảnh từ Gallery cần được lưu tạm ra file để có đường dẫn lưu vào DB
        uri?.let {
            val bitmap = uriToBitmap(it)
            // Lưu tạm bitmap ra file để lấy đường dẫn cho History
            saveBitmapToTempFile(bitmap)
            processImage(bitmap)
        }
    }

    // ==========================================
    // 3. ON CREATE
    // ==========================================
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setupModel()

        btnCamera.setOnClickListener { checkPermissionAndOpenCamera() }
        btnGallery.setOnClickListener { pickGallery.launch("image/*") }
        imgView.setOnClickListener { showImageFullScreen() }
        btnConsult.setOnClickListener { goToConsultationScreen() }

        // Sự kiện mở màn hình Lịch sử
        btnHistory.setOnClickListener {
            val intent = Intent(this, HistoryActivity::class.java)
            startActivity(intent)
        }

        btnConsult.visibility = View.GONE
    }

    // ==========================================
    // 4. HÀM TẢI MODEL AI
    // ==========================================
    private fun setupModel() {
        try {
            val options = Interpreter.Options()
            options.setNumThreads(4)
            val modelBuffer = FileUtil.loadMappedFile(this, MODEL_NAME)
            interpreter = Interpreter(modelBuffer, options)
            labels = FileUtil.loadLabels(this, LABELS_FILE)
        } catch (e: Exception) {
            e.printStackTrace()
            tvResult.text = "Lỗi tải Model: ${e.message}"
            tvResult.setTextColor(getColor(android.R.color.holo_red_dark))
        }
    }

    // ==========================================
    // 5. XỬ LÝ ẢNH & SUY LUẬN
    // ==========================================
    private fun processImage(bitmap: Bitmap?) {
        bitmap?.let {
            currentBitmap = it
            imgView.setImageBitmap(it)
            runInference(it)
        } ?: Toast.makeText(this, "Lỗi đọc ảnh!", Toast.LENGTH_SHORT).show()
    }

    private fun runInference(bitmap: Bitmap) {
        if (!::interpreter.isInitialized) {
            Toast.makeText(this, "Model chưa được tải!", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch(Dispatchers.Default) {
            try {
                // 1. Resize ảnh
                val imageProcessor = ImageProcessor.Builder()
                    .add(ResizeOp(INPUT_SIZE, INPUT_SIZE, ResizeOp.ResizeMethod.BILINEAR))
                    .build()

                val tensorImage = TensorImage(DataType.FLOAT32)
                tensorImage.load(bitmap)
                val processedImage = imageProcessor.process(tensorImage)

                // 2. Chạy Model
                val outputBuffer = TensorBuffer.createFixedSize(intArrayOf(1, labels.size), DataType.FLOAT32)
                interpreter.run(processedImage.buffer, outputBuffer.buffer)

                // 3. Lấy kết quả
                val predictions = outputBuffer.floatArray
                val maxIndex = predictions.indices.maxByOrNull { predictions[it] } ?: -1
                var confidence = predictions[maxIndex] * 100
                var label = labels[maxIndex]

                if (label == "Background" || confidence < CONFIDENCE_THRESHOLD) {
                    label = "Background"
                }

                // 4. Cập nhật UI
                withContext(Dispatchers.Main) {
                    currentRawLabel = label
                    currentDiseaseName = getFriendlyName(label)
                    currentConfidence = confidence
                    displayResult(label, confidence)
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvResult.text = "Lỗi AI: ${e.message}"
                }
            }
        }
    }

    // ==========================================
    // 6. CÁC HÀM PHỤ TRỢ
    // ==========================================
    private fun displayResult(label: String, confidence: Float) {
        if (label.equals("Background", ignoreCase = true)) {
            tvResult.text = "⚠️ Không nhận diện được\n(Ảnh mờ hoặc không phải lúa)"
            tvResult.setTextColor(getColor(android.R.color.holo_red_dark))
            btnConsult.visibility = View.GONE
            return
        }

        tvResult.text = "Kết quả: $currentDiseaseName\nĐộ tin cậy: ${"%.2f".format(confidence)}%"
        tvResult.setTextColor(getColor(android.R.color.black))
        btnConsult.visibility = View.VISIBLE
        btnConsult.text = "👉 Gặp Bác Sĩ AI tư vấn"

        // --- TỰ ĐỘNG LƯU VÀO LỊCH SỬ (Nếu độ tin cậy > 70%) ---
        if (confidence > 70.0f && currentPhotoPath.isNotEmpty()) {
            saveResultToDatabase(currentDiseaseName, confidence, currentPhotoPath)
            Toast.makeText(this, "Đã lưu kết quả vào Lịch sử", Toast.LENGTH_SHORT).show()
        }
    }

    // --- HÀM LƯU DB BẠN VỪA THÊM VÀO ---
    private fun saveResultToDatabase(diseaseName: String, confidence: Float, imagePath: String) {
        // 1. Tạo bản ghi
        val currentDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val record = HistoryRecord(
            diseaseName = diseaseName,
            imagePath = imagePath,
            confidence = "%.1f%%".format(confidence),
            date = currentDate
        )

        // 2. Lưu vào Database (Chạy ngầm)
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getDatabase(applicationContext).historyDao().insert(record)
        }
    }

    // Hàm lưu bitmap ra file tạm để lấy path cho Gallery
    private fun saveBitmapToTempFile(bitmap: Bitmap?) {
        if (bitmap == null) return
        try {
            val file = createImageFile() // Tạo file mới, gán vào currentPhotoPath
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
            stream.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun goToConsultationScreen() {
        if (currentBitmap == null) return
        try {
            val cacheFile = File(cacheDir, "temp_consult.jpg")
            val stream = FileOutputStream(cacheFile)
            currentBitmap?.compress(Bitmap.CompressFormat.JPEG, 100, stream)
            stream.close()

            val intent = Intent(this, ConsultationActivity::class.java)
            intent.putExtra("DISEASE_NAME", currentDiseaseName)
            intent.putExtra("RAW_LABEL", currentRawLabel)
            intent.putExtra("IMAGE_PATH", cacheFile.absolutePath)
            intent.putExtra("CONFIDENCE_VALUE", currentConfidence)
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi chuyển màn hình", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun openCamera() {
        try {
            val file = createImageFile()
            val uri = FileProvider.getUriForFile(this, "$packageName.provider", file)
            pickCamera.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(this, "Lỗi Camera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir).apply { currentPhotoPath = absolutePath }
    }

    private fun getRotatedBitmap(path: String): Bitmap? {
        val bitmap = BitmapFactory.decodeFile(path) ?: return null
        val orientation = ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_UNDEFINED)
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun uriToBitmap(uri: Uri): Bitmap? = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }

    private fun getFriendlyName(label: String): String = when (label) {
        "Leaf_blast" -> "Bệnh Đạo Ôn (Leaf blast)"
        "Brown_spot" -> "Bệnh Đốm Nâu (Brown spot)"
        "Neck_Blast" -> "Đạo Ôn Cổ Bông (Neck Blast)"
        "Healthy" -> "Lúa Khỏe Mạnh"
        else -> label
    }

    private fun showImageFullScreen() {
        if (imgView.drawable == null) return
        val dialog = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_fullscreen_image)
        val fullView = dialog.findViewById<PhotoView>(R.id.fullImageView)
        fullView.setImageDrawable(imgView.drawable)
        fullView.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}