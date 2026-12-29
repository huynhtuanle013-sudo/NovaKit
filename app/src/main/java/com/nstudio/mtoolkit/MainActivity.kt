package com.nstudio.mtoolkit

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.nstudio.mtoolkit.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: ToolAdapter
    private var selectedCategory: String = "Tất cả"
    private var searchQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = ToolAdapter(ToolCatalog.all) { item ->
            if (item.id == "account_manager") {
                startActivity(Intent(this, AccountsActivity::class.java))
            } else {
                val intent = Intent(this, ToolDetailActivity::class.java).apply {
                    putExtra(ToolDetailActivity.EXTRA_ID, item.id)
                    putExtra(ToolDetailActivity.EXTRA_TITLE, item.title)
                    putExtra(ToolDetailActivity.EXTRA_DESCRIPTION, item.description)
                }
                startActivity(intent)
            }
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        binding.toolsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.toolsRecyclerView.adapter = adapter

        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim()?.lowercase().orEmpty()
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.categoryChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            selectedCategory = when (checkedIds.firstOrNull()) {
                R.id.chipAccount -> "Tài khoản"
                R.id.chipScan -> "Quét & Tải"
                R.id.chipAuto -> "Tự động hóa"
                else -> "Tất cả"
            }
            applyFilter()
        }

        binding.quickAccountButton.setOnClickListener {
            startActivity(Intent(this, AccountsActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
        updateSessionBanner()
    }

    private fun applyFilter() {
        val filtered = ToolCatalog.all.filter { item ->
            val matchCat = selectedCategory == "Tất cả" || item.category == selectedCategory
            val matchQuery = searchQuery.isEmpty() ||
                item.title.lowercase().contains(searchQuery) ||
                item.description.lowercase().contains(searchQuery)
            matchCat && matchQuery
        }
        adapter.updateItems(filtered)
    }

    override fun onResume() {
        super.onResume()
        updateSessionBanner()
    }

    private fun updateSessionBanner() {
        val cookie = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        val uid = cookie?.let { FbApiClient.extractUserId(it) }
        binding.sessionBannerText.text = if (uid.isNullOrEmpty()) {
            "Chưa kết nối tài khoản"
        } else {
            "Đang hoạt động • UID: $uid"
        }
    }
}
