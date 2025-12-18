package com.example.ricediseaseapp2

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.ricediseaseapp2.database.HistoryRecord
import java.io.File

class HistoryAdapter(private var list: List<HistoryRecord>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val img: ImageView = view.findViewById(R.id.imgHistoryThumb)
        val tvName: TextView = view.findViewById(R.id.tvHistoryName)
        val tvDate: TextView = view.findViewById(R.id.tvHistoryDate)

        // 👇 KHAI BÁO THÊM TEXTVIEW PHẦN TRĂM
        val tvConfidence: TextView = view.findViewById(R.id.tvHistoryConfidence)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]

        holder.tvName.text = item.diseaseName
        holder.tvDate.text = item.date

        // 👇 GÁN DỮ LIỆU PHẦN TRĂM VÀO VIEW
        // (Nếu dữ liệu cũ chưa có %, nó sẽ hiện chữ mặc định hoặc rỗng)
        holder.tvConfidence.text = "Độ tin cậy: ${item.confidence}"

        // Load ảnh
        val file = File(item.imagePath)
        if (file.exists()) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            holder.img.setImageBitmap(bitmap)
        } else {
            holder.img.setImageResource(android.R.drawable.ic_menu_report_image)
        }
    }

    override fun getItemCount() = list.size

    fun updateData(newList: List<HistoryRecord>) {
        list = newList
        notifyDataSetChanged()
    }
}