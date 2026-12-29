package com.nstudio.mtoolkit

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private var activeUidState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshSession()
        setContent {
            NovaKitTheme {
                MainScreen(
                    activeUid = activeUidState,
                    onOpenAccounts = {
                        startActivity(Intent(this, AccountsActivity::class.java))
                    },
                    onOpenTool = { item ->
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
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSession()
    }

    private fun refreshSession() {
        val cookie = getSharedPreferences(WebViewActivity.PREFS_NAME, MODE_PRIVATE)
            .getString(WebViewActivity.KEY_COOKIE, null)
        activeUidState = cookie?.let { FbApiClient.extractUserId(it) }
    }
}

@Composable
fun NovaKitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF6366F1),
            secondary = Color(0xFF38BDF8),
            background = Color(0xFF0B0E14),
            surface = Color(0xFF141926),
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC)
        ),
        content = content
    )
}

@Composable
fun MainScreen(
    activeUid: String?,
    onOpenAccounts: () -> Unit,
    onOpenTool: (ToolItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    val categories = listOf("Tất cả", "Tài khoản", "Quét & Tải", "Tự động")

    val filtered = remember(query, selectedCategory) {
        ToolCatalog.all.filter { item ->
            val matchCat = selectedCategory == "Tất cả" || item.category == selectedCategory
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.description.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B0E14), Color(0xFF111622))
                )
            )
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text(
            text = "NovaKit",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF8FAFC)
        )
        Text(
            text = "Quản lý & tự động hóa thông minh",
            fontSize = 13.sp,
            color = Color(0xFF94A3B8)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141926))
                .border(1.dp, Color(0xFF262E42), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (activeUid != null) Color(0xFF10B981) else Color(0xFFF59E0B))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (activeUid != null) "Đang hoạt động • UID: $activeUid" else "Chưa kết nối tài khoản",
                color = Color(0xFFF8FAFC),
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenAccounts) {
                Text("Tài khoản", color = Color(0xFF38BDF8), fontSize = 13.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Tìm kiếm công cụ...", color = Color(0xFF64748B), fontSize = 14.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF6366F1),
                unfocusedBorderColor = Color(0xFF262E42),
                focusedContainerColor = Color(0xFF141926),
                unfocusedContainerColor = Color(0xFF141926)
            )
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, fontSize = 13.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.id }) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF141926))
                        .border(1.dp, Color(0xFF232B3E), RoundedCornerShape(18.dp))
                        .clickable { onOpenTool(item) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E2538)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = item.iconText, fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = Color(0xFFF8FAFC),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.description,
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "›",
                        color = Color(0xFF64748B),
                        fontSize = 22.sp
                    )
                }
            }
        }
    }
}
