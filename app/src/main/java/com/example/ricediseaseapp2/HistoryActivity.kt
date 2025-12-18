package com.example.ricediseaseapp2

import android.os.Bundle
import android.view.View // Import cái này để dùng View.VISIBLE / GONE
import android.widget.TextView // Import cái này để ánh xạ TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.ricediseaseapp2.database.AppDatabase
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var rvHistory: RecyclerView
    private lateinit var tvEmpty: TextView // Khai báo thêm biến thông báo trống
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        supportActionBar?.title = "Lịch sử chẩn đoán"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // 1. Ánh xạ View
        rvHistory = findViewById(R.id.rvHistory)
        tvEmpty = findViewById(R.id.tvEmpty) // Ánh xạ TextView "Chưa có lịch sử"

        // 2. Cài đặt RecyclerView
        rvHistory.layoutManager = LinearLayoutManager(this)
        adapter = HistoryAdapter(emptyList())
        rvHistory.adapter = adapter

        // 3. Load dữ liệu từ Database (Tự động cập nhật khi có thay đổi)
        lifecycleScope.launch {
            AppDatabase.getDatabase(this@HistoryActivity).historyDao().getAllHistory()
                .collect { list ->
                    // Cập nhật dữ liệu vào Adapter
                    adapter.updateData(list)

                    // --- LOGIC QUAN TRỌNG: ẨN / HIỆN DANH SÁCH ---
                    if (list.isEmpty()) {
                        // Nếu không có dữ liệu -> Hiện chữ "Chưa có lịch sử", Ẩn danh sách
                        tvEmpty.visibility = View.VISIBLE
                        rvHistory.visibility = View.GONE
                    } else {
                        // Nếu có dữ liệu -> Ẩn chữ, Hiện danh sách
                        tvEmpty.visibility = View.GONE
                        rvHistory.visibility = View.VISIBLE
                    }
                }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}