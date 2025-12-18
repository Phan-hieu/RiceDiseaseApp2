package com.example.ricediseaseapp2

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.lifecycle.lifecycleScope
import com.example.ricediseaseapp2.database.AppDatabase
import com.example.ricediseaseapp2.database.HistoryRecord
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConsultationActivity : AppCompatActivity() {

    // --- CẤU HÌNH API ---
    private val geminiModel = GenerativeModel(
        modelName = "gemini-2.5-flash-lite",
        apiKey = "AIzaSyAFTsKnwdXbQ79hsffexdaisSmgkj7B3v8"
    )

    // --- KHAI BÁO BIẾN (Để hết lỗi đỏ Unresolved reference) ---
    private lateinit var markwon: Markwon
    private lateinit var tvDiseaseName: TextView
    private lateinit var ivResultImage: ImageView
    private lateinit var cardOfflineWarning: CardView

    // Các biến mới gây lỗi đỏ của bạn, giờ đã được khai báo:
    private lateinit var layoutOfflineData: LinearLayout
    private lateinit var cardOnlineAdvice: CardView
    private lateinit var tvSymptoms: TextView
    private lateinit var tvSolution: TextView
    private lateinit var tvAdvice: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_consultation)

        // Setup nút Back
        findViewById<TextView>(R.id.tvHeader).setOnClickListener { finish() }

        // Cấu hình Markwon
        markwon = Markwon.builder(this)
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder.headingTextSizeMultipliers(floatArrayOf(1.4f, 1.2f, 1.1f, 1f, 0.83f, 0.67f))
                        .linkColor(Color.parseColor("#2E7D32"))
                }
            })
            .build()

        // --- ÁNH XẠ VIEW (Kết nối Code với XML) ---

        ivResultImage = findViewById(R.id.ivResultImage)
        tvDiseaseName = findViewById(R.id.tvDiseaseName)
        cardOfflineWarning = findViewById(R.id.cardOfflineWarning)

        layoutOfflineData = findViewById(R.id.layoutOfflineData)
        cardOnlineAdvice = findViewById(R.id.cardOnlineAdvice)
        tvSymptoms = findViewById(R.id.tvSymptoms)
        tvSolution = findViewById(R.id.tvSolution)
        tvAdvice = findViewById(R.id.tvAdvice)

        // Lấy dữ liệu từ màn hình trước
        val diseaseName = intent.getStringExtra("DISEASE_NAME") ?: "Không xác định"
        val imagePath = intent.getStringExtra("IMAGE_PATH")
        val rawLabel = intent.getStringExtra("RAW_LABEL") ?: ""

        tvDiseaseName.text = diseaseName

        var bitmap: Bitmap? = null
        if (!imagePath.isNullOrEmpty()) {
            val file = File(imagePath)
            if (file.exists()) {
                bitmap = BitmapFactory.decodeFile(file.absolutePath)
                ivResultImage.setImageBitmap(bitmap)
            }
        }

        // Lưu lịch sử
        saveDiagnosisToHistory(diseaseName, imagePath)

        // Bắt đầu xử lý
        handleExpertAdvice(bitmap, diseaseName, rawLabel)
    }

    private fun handleExpertAdvice(bitmap: Bitmap?, diseaseName: String, rawLabel: String) {
        if (rawLabel.equals("Healthy", ignoreCase = true) || rawLabel.equals("Khoe manh", ignoreCase = true)) {
            setOnlineUI()
            val content = "# ✅ Cây lúa khỏe mạnh!\n\nHãy tiếp tục duy trì chế độ chăm sóc hiện tại."
            markwon.setMarkdown(tvAdvice, content)
            return
        }

        if (isInternetAvailable()) {
            if (bitmap != null) {
                callGeminiApi(bitmap, diseaseName, rawLabel)
            } else {
                showOfflineData(rawLabel)
            }
        } else {
            showOfflineData(rawLabel)
        }
    }

    private fun callGeminiApi(bitmap: Bitmap, diseaseName: String, rawLabel: String) {
        setOnlineUI()
        tvAdvice.text = "🔄 Đang kết nối với Bác sĩ AI..."

        lifecycleScope.launch {
            try {
                val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 512, 512, true)
                val prompt = "Tôi là nông dân. Cây lúa bị bệnh: '$diseaseName'. Tư vấn ngắn gọn nguyên nhân và thuốc trị."
                val response = geminiModel.generateContent(content {
                    image(scaledBitmap)
                    text(prompt)
                })
                markwon.setMarkdown(tvAdvice, response.text ?: "")
            } catch (e: Exception) {
                showOfflineData(rawLabel)
            }
        }
    }

    private fun showOfflineData(rawLabel: String) {
        setOfflineUI()
        val normLabel = rawLabel.lowercase().trim().replace(" ", "_")
        val offlineData = DiseaseOffline.get(this, normLabel)

        if (offlineData != null) {
            tvSymptoms.text = formatBulletPoints(offlineData.symptoms)
            tvSolution.text = formatBulletPoints(offlineData.solution)
        } else {
            tvSymptoms.text = "Chưa có dữ liệu."
            tvSolution.text = "Vui lòng kết nối mạng."
        }
    }

    private fun setOnlineUI() {
        cardOfflineWarning.visibility = View.GONE
        layoutOfflineData.visibility = View.GONE
        cardOnlineAdvice.visibility = View.VISIBLE
    }

    private fun setOfflineUI() {
        cardOfflineWarning.visibility = View.VISIBLE
        layoutOfflineData.visibility = View.VISIBLE
        cardOnlineAdvice.visibility = View.GONE
    }

    private fun formatBulletPoints(text: String): String {
        if (text.contains("- ") || text.contains("* ")) return text
        return text.split(".").filter { it.isNotBlank() }.joinToString("\n\n") { "• ${it.trim()}" }
    }

    private fun saveDiagnosisToHistory(diseaseName: String, imagePath: String?) {
        if (imagePath == null) return
        val currentDate = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val record = HistoryRecord(diseaseName = diseaseName, imagePath = imagePath, confidence = "Cao", date = currentDate)
        lifecycleScope.launch(Dispatchers.IO) {
            AppDatabase.getDatabase(this@ConsultationActivity).historyDao().insert(record)
        }
    }

    private fun isInternetAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val nw = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(nw) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}