package com.nstudio.mtoolkit

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.concurrent.Executors

class ToolDetailActivity : ComponentActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private var activeUidState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val toolId = intent.getStringExtra(EXTRA_ID) ?: ""
        val title = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
        val description = intent.getStringExtra(EXTRA_DESCRIPTION) ?: ""
        refreshUid()

        setContent {
            NovaKitTheme {
                var enableShield by remember { mutableStateOf(true) }
                var isRunning by remember { mutableStateOf(false) }
                var outputLog by remember { mutableStateOf("Sẵn sàng.") }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B0E14))
                        .padding(18.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        fontSize = 14.sp,
                        color = Color(0xFF94A3B8)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141926))
                            .border(1.dp, Color(0xFF262E42), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = if (activeUidState != null) "Đã kết nối • UID: $activeUidState" else "Chưa đăng nhập",
                            color = Color(0xFFF8FAFC),
                            fontSize = 13.sp
                        )
                    }

                    if (toolId == "avatar_guard") {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bật khiên bảo vệ Avatar",
                                color = Color(0xFFF8FAFC),
                                modifier = Modifier.weight(1f)
                            )
                            Switch(checked = enableShield, onCheckedChange = { enableShield = it })
                        }
                    }

                    if (isRunning) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { startActivity(Intent(this@ToolDetailActivity, WebViewActivity::class.java)) },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Đăng nhập")
                        }
                        Button(
                            onClick = {
                                val cookie = getSavedCookie()
                                if (cookie.isNullOrEmpty()) {
                                    outputLog = "Vui lòng bấm 'Đăng nhập' trước khi thực thi."
                                } else {
                                    isRunning = true
                                    outputLog = "Đang xử lý $toolId..."
                                    executor.execute {
                                        val res = ToolExecutor.run(applicationContext, toolId, cookie, enableShield)
                                            .fold(onSuccess = { it }, onFailure = { "[$toolId] Lỗi: ${it.message}" })
                                        runOnUiThread {
                                            isRunning = false
                                            outputLog = res
                                        }
                                    }
                                }
                            },
                            enabled = !isRunning,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Thực thi")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF141926))
                            .border(1.dp, Color(0xFF262E42), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = outputLog,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { finish() }) {
                            Text("Quay lại", color = Color(0xFF38BDF8))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("mtoolkit_log", outputLog))
                            Toast.makeText(this@ToolDetailActivity, "Đã copy log", Toast.LENGTH_SHORT).show()
                        }) {
                            Text("Copy Log", color = Color(0xFF94A3B8))
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUid()
    }

    private fun getSavedCookie(): String? {
        return getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
    }

    private fun refreshUid() {
        activeUidState = getSavedCookie()?.let { FbApiClient.extractUserId(it) }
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
