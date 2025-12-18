package com.example.ricediseaseapp2

import android.graphics.Color

object DiseaseInfo {
    fun getColor(diseaseName: String): Int {
        return when (diseaseName) {
            "Rice Blast" -> Color.parseColor("#FF6347")
            "Brown Spot" -> Color.parseColor("#FFA500")
            "Bacterial Leaf Blight" -> Color.parseColor("#ADFF2F")
            "Healthy" -> Color.parseColor("#3CB371")
            else -> Color.GRAY
        }
    }

    fun getTreatment(diseaseName: String): String {
        return when (diseaseName) {
            "Rice Blast" -> "💊 Trị liệu Offline:\n- Triệu chứng: Vết bệnh hình thoi.\n- Thuốc: Tricyclazole, Isoprothiolane."
            "Brown Spot" -> "💊 Trị liệu Offline:\n- Triệu chứng: Đốm tròn nâu.\n- Thuốc: Propiconazole, Carbendazim."
            "Bacterial Leaf Blight" -> "💊 Trị liệu Offline:\n- Lá vàng cháy.\n- Thuốc: Kháng sinh Xanthomonas."
            "Healthy" -> "🎉 Cây khỏe mạnh!"
            else -> "⚠️ Không xác định được bệnh."
        }
    }
}
