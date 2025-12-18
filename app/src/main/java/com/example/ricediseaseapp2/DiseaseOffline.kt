package com.example.ricediseaseapp2

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

// Class chứa dữ liệu bệnh
data class DiseaseOffline(
    val name: String,
    val symptoms: String,
    val solution: String
) {
    companion object {
        // Tên file JSON trong thư mục assets
        private const val FILE_NAME = "disease_info.json"

        fun get(context: Context, label: String): DiseaseOffline? {
            try {
                // 1. Đọc file từ Assets ra thành chuỗi String
                val jsonString = readAssetJson(context, FILE_NAME) ?: return null

                // 2. Phân tích JSON (SỬA LẠI PHẦN NÀY)
                // Vì file JSON bắt đầu bằng dấu ngoặc nhọn { ... } nên dùng JSONObject
                val rootObject = JSONObject(jsonString)

                // 3. Tìm trực tiếp bệnh theo key (label)
                // Ví dụ: label là "leaf_blast" thì nó sẽ tìm ngay object "leaf_blast"
                val item = rootObject.optJSONObject(label)

                // Nếu tìm thấy dữ liệu
                if (item != null) {
                    return DiseaseOffline(
                        name = item.optString("name", "Chưa cập nhật tên"),
                        symptoms = item.optString("symptoms", "Đang cập nhật triệu chứng..."),
                        solution = item.optString("solution", "Đang cập nhật giải pháp...")
                    )
                }

            } catch (e: Exception) {
                e.printStackTrace()
            }
            return null
        }

        // Hàm phụ trợ để đọc file text (Giữ nguyên)
        private fun readAssetJson(context: Context, fileName: String): String? {
            return try {
                val inputStream = context.assets.open(fileName)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line)
                }
                reader.close()
                sb.toString()
            } catch (e: Exception) {
                null
            }
        }
    }
}