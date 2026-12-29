package com.nstudio.mtoolkit

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.webkit.CookieManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.concurrent.Executors

class AccountsActivity : ComponentActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private var accountsState by mutableStateOf<List<FbAccount>>(emptyList())
    private var activeUidState by mutableStateOf<String?>(null)
    private var liveMapState by mutableStateOf<Map<String, String>>(emptyMap())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshAccounts()

        setContent {
            NovaKitTheme {
                var isChecking by remember { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B0E14))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Quản lý tài khoản",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { startActivity(Intent(this@AccountsActivity, WebViewActivity::class.java)) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Thêm tài khoản (WebView)")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { copyActiveCookie() },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Copy Cookie", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                if (accountsState.isEmpty()) return@OutlinedButton
                                isChecking = true
                                executor.execute {
                                    val result = accountsState.associate { acc ->
                                        acc.uid to if (FbApiClient.checkLive(acc.cookie)) "LIVE" else "DIE"
                                    }
                                    runOnUiThread {
                                        liveMapState = result
                                        isChecking = false
                                    }
                                }
                            },
                            enabled = !isChecking,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Check Live", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                CookieManager.getInstance().removeAllCookies(null)
                                CookieManager.getInstance().flush()
                                getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
                                    .edit().remove(WebViewActivity.KEY_COOKIE).apply()
                                Toast.makeText(this@AccountsActivity, "Đã xóa cookie & cache", Toast.LENGTH_SHORT).show()
                                refreshAccounts()
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Xóa Cache", fontSize = 12.sp, color = Color(0xFFF59E0B))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(accountsState, key = { it.uid }) { acc ->
                            val isActive = acc.uid == activeUidState
                            val live = liveMapState[acc.uid]?.let { " • $it" } ?: ""
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF141926))
                                    .border(
                                        1.dp,
                                        if (isActive) Color(0xFF6366F1) else Color(0xFF232B3E),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        AccountManager.setActiveCookie(this@AccountsActivity, acc.cookie)
                                        refreshAccounts()
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${acc.label} (${acc.uid})",
                                        color = Color(0xFFF8FAFC),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    )
                                    Text(
                                        text = (if (isActive) "ĐANG DÙNG" else "Chạm để chọn") + live,
                                        color = if (isActive) Color(0xFF10B981) else Color(0xFF94A3B8),
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(onClick = {
                                    AccountManager.removeAccount(this@AccountsActivity, acc.uid)
                                    refreshAccounts()
                                }) {
                                    Text("Xóa", color = Color(0xFFF59E0B))
                                }
                            }
                        }
                    }

                    TextButton(onClick = { finish() }) {
                        Text("Quay lại", color = Color(0xFF38BDF8))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val active = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        if (!active.isNullOrEmpty()) {
            AccountManager.saveAccount(this, active)
        }
        refreshAccounts()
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

    private fun refreshAccounts() {
        accountsState = AccountManager.getAccounts(this)
        val activeCookie = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        activeUidState = activeCookie?.let { FbApiClient.extractUserId(it) }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
