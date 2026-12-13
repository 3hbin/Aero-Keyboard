package com.aero.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = androidx.compose.ui.graphics.Color(0xFFD0BCFF),
                    onPrimary = androidx.compose.ui.graphics.Color(0xFF381E72),
                    primaryContainer = androidx.compose.ui.graphics.Color(0xFF4F378B),
                    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFEADDFF),
                    secondary = androidx.compose.ui.graphics.Color(0xFFCCC2DC),
                    surface = androidx.compose.ui.graphics.Color(0xFF1C1B1F),
                    onSurface = androidx.compose.ui.graphics.Color(0xFFE6E1E5),
                    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF49454F),
                    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFCAC4D0)
                )
            ) {
                var opacity by remember { mutableIntStateOf(KeyboardPreferences.opacity(this)) }
                var keyHeight by remember { mutableIntStateOf(KeyboardPreferences.keyHeightDp(this)) }
                var sound by remember { mutableStateOf(KeyboardPreferences.sound(this)) }
                var vibration by remember { mutableStateOf(KeyboardPreferences.vibration(this)) }
                var oneHanded by remember { mutableIntStateOf(KeyboardPreferences.oneHanded(this)) }
                var theme by remember { mutableStateOf(KeyboardPreferences.theme(this)) }
                var language by remember { mutableStateOf(KeyboardPreferences.language(this)) }

                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "Aero Keyboard",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Cài đặt • Material 3",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Key height
                        SettingCard {
                            Text("Chiều cao phím: ${keyHeight}dp", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = keyHeight.toFloat(),
                                onValueChange = {
                                    keyHeight = it.toInt()
                                    KeyboardPreferences.setKeyHeightDp(this@SettingsActivity, keyHeight)
                                },
                                valueRange = 44f..72f,
                                steps = 13
                            )
                            Text(
                                "Mặc định 56dp. Kéo để phím to/nhỏ hơn.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Opacity
                        SettingCard {
                            Text("Độ trong suốt nền: $opacity%", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = opacity.toFloat(),
                                onValueChange = {
                                    opacity = it.toInt()
                                    KeyboardPreferences.setOpacity(this@SettingsActivity, opacity)
                                },
                                valueRange = 30f..100f
                            )
                        }

                        SettingSwitch("Âm thanh khi nhấn", sound) {
                            sound = it
                            KeyboardPreferences.setSound(this@SettingsActivity, it)
                        }
                        SettingSwitch("Rung khi nhấn", vibration) {
                            vibration = it
                            KeyboardPreferences.setVibration(this@SettingsActivity, it)
                        }

                        // One-handed
                        SettingCard {
                            Text("Chế độ một tay", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    1 to "Trái",
                                    0 to "Đầy đủ",
                                    2 to "Phải"
                                ).forEach { (v, label) ->
                                    FilterChip(
                                        selected = oneHanded == v,
                                        onClick = {
                                            oneHanded = v
                                            KeyboardPreferences.setOneHanded(this@SettingsActivity, v)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        // Theme
                        SettingCard {
                            Text("Giao diện", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("dark" to "Tối", "light" to "Sáng").forEach { (v, label) ->
                                    FilterChip(
                                        selected = theme == v,
                                        onClick = {
                                            theme = v
                                            KeyboardPreferences.setTheme(this@SettingsActivity, v)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        // Language
                        SettingCard {
                            Text("Ngôn ngữ mặc định", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("en" to "English", "vi" to "Tiếng Việt").forEach { (v, label) ->
                                    FilterChip(
                                        selected = language == v,
                                        onClick = {
                                            language = v
                                            KeyboardPreferences.setLanguage(this@SettingsActivity, v)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Text(
                                "VI dùng Telex cơ bản (s/f/r/x/j, aa, aw, dd…). Có thể đổi nhanh trên thanh công cụ bàn phím.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }

                        Spacer(Modifier.height(4.dp))

                        Button(
                            onClick = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) { Text("Mở cài đặt bàn phím Android") }

                        OutlinedButton(
                            onClick = {
                                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
                                    .showInputMethodPicker()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) { Text("Chọn Aero Keyboard") }

                        Text(
                            "v1.2 — Phím chỉnh dp, emoji, clipboard, mic, dịch, một tay, Telex VI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Lưu ý: Emoji phụ thuộc font hệ thống. Mic cần quyền Micro. Dịch mở Google Translate. Bàn phím nổi (floating) chưa có trong bản này.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
