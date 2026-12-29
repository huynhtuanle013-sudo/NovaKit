package com.nstudio.mtoolkit

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nstudio.mtoolkit.databinding.ActivityToolDetailBinding
import java.util.concurrent.Executors

class ToolDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityToolDetailBinding
    private val executor = Executors.newSingleThreadExecutor()
    private var toolId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityToolDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        toolId = intent.getStringExtra(EXTRA_ID) ?: ""
        val title = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
        val description = intent.getStringExtra(EXTRA_DESCRIPTION) ?: ""

        binding.detailTitle.text = title
        binding.detailDescription.text = description
        binding.shieldSwitch.visibility = if (toolId == "avatar_guard") View.VISIBLE else View.GONE

        binding.loginButton.setOnClickListener {
            startActivity(Intent(this, WebViewActivity::class.java))
        }

        binding.runButton.setOnClickListener {
            executeTool()
        }

        binding.backButton.setOnClickListener { finish() }
        binding.copyLogButton.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("mtoolkit_log", binding.outputLog.text))
            Toast.makeText(this, "Đã copy log", Toast.LENGTH_SHORT).show()
        }
        updateCookieStatus()
    }

    override fun onResume() {
        super.onResume()
        updateCookieStatus()
    }

    private fun getSavedCookie(): String? {
        return getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
    }

    private fun updateCookieStatus() {
        val cookie = getSavedCookie()
        val uid = cookie?.let { FbApiClient.extractUserId(it) }
        binding.cookieStatus.text = if (uid.isNullOrEmpty()) {
            "Trạng thái: Chưa đăng nhập"
        } else {
            "Trạng thái: Đã kết nối (UID: $uid)"
        }
    }

    private fun executeTool() {
        val cookie = getSavedCookie()
        if (cookie.isNullOrEmpty()) {
            binding.outputLog.text = "Vui lòng bấm 'Đăng nhập' trước khi thực thi."
            return
        }

        binding.runButton.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE
        binding.outputLog.text = "Đang lấy token phiên làm việc cho $toolId..."

        val enableShield = binding.shieldSwitch.isChecked
        executor.execute {
            val message = ToolExecutor.run(applicationContext, toolId, cookie, enableShield).fold(
                onSuccess = { it },
                onFailure = { err -> "[$toolId] Lỗi: ${err.message}" }
            )

            runOnUiThread {
                binding.runButton.isEnabled = true
                binding.progressBar.visibility = View.GONE
                binding.outputLog.text = message
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }

    companion object {
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESCRIPTION = "extra_description"
    }
}
