package com.nstudio.mtoolkit

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.nstudio.mtoolkit.databinding.ActivityAccountsBinding
import java.util.concurrent.Executors

class AccountsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAccountsBinding
    private lateinit var adapter: AccountAdapter
    private val executor = Executors.newSingleThreadExecutor()
    private val liveMap = mutableMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAccountsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AccountAdapter(
            items = emptyList(),
            activeUid = null,
            liveMap = liveMap,
            onSelect = { acc ->
                AccountManager.setActiveCookie(this, acc.cookie)
                Toast.makeText(this, "Đã chọn ${acc.label}", Toast.LENGTH_SHORT).show()
                renderAccounts()
            },
            onDelete = { acc ->
                AccountManager.removeAccount(this, acc.uid)
                liveMap.remove(acc.uid)
                renderAccounts()
            }
        )

        binding.accountsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.accountsRecyclerView.adapter = adapter

        binding.addAccountButton.setOnClickListener {
            startActivity(Intent(this, WebViewActivity::class.java))
        }
        binding.copyCookieButton.setOnClickListener { copyActiveCookie() }
        binding.checkLiveButton.setOnClickListener { checkAllLive() }
        binding.clearSessionButton.setOnClickListener {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
                .edit()
                .remove(WebViewActivity.KEY_COOKIE)
                .apply()
            Toast.makeText(this, "Đã xóa cookie & cache phiên", Toast.LENGTH_SHORT).show()
            renderAccounts()
        }
        binding.backButton.setOnClickListener { finish() }
        renderAccounts()
    }

    override fun onResume() {
        super.onResume()
        val active = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        if (!active.isNullOrEmpty()) {
            AccountManager.saveAccount(this, active)
        }
        renderAccounts()
    }

    private fun copyActiveCookie() {
        val active = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        if (active.isNullOrEmpty()) {
            Toast.makeText(this, "Chưa có cookie đang dùng", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("fb_cookie", active))
        Toast.makeText(this, "Đã copy cookie vào bộ nhớ tạm", Toast.LENGTH_SHORT).show()
    }

    private fun checkAllLive() {
        val accounts = AccountManager.getAccounts(this)
        if (accounts.isEmpty()) return
        binding.checkLiveButton.isEnabled = false

        executor.execute {
            accounts.forEach { acc ->
                liveMap[acc.uid] = if (FbApiClient.checkLive(acc.cookie)) "LIVE" else "DIE"
            }
            runOnUiThread {
                binding.checkLiveButton.isEnabled = true
                renderAccounts()
            }
        }
    }

    private fun renderAccounts() {
        val accounts = AccountManager.getAccounts(this)
        val activeCookie = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        val activeUid = activeCookie?.let { FbApiClient.extractUserId(it) }
        adapter.update(accounts, activeUid, liveMap)
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
