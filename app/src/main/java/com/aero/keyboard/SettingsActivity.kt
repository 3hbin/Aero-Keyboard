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
                    primary = androidx.compose.ui.graphics.Color(0xFF8AB4F8),
                    onPrimary = androidx.compose.ui.graphics.Color(0xFF062E6F),
                    surface = androidx.compose.ui.graphics.Color(0xFF1A1A1A),
                    onSurface = androidx.compose.ui.graphics.Color(0xFFE8EAED),
                    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF3C4043),
                    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFDADADA)
                )
            ) {
                var opacity by remember { mutableIntStateOf(KeyboardPreferences.opacity(this)) }
                var keyHeight by remember { mutableIntStateOf(KeyboardPreferences.keyHeightDp(this)) }
                var sound by remember { mutableStateOf(KeyboardPreferences.sound(this)) }
                var vibration by remember { mutableStateOf(KeyboardPreferences.vibration(this)) }
                var oneHanded by remember { mutableIntStateOf(KeyboardPreferences.oneHanded(this)) }
                var theme by remember { mutableStateOf(KeyboardPreferences.theme(this)) }
                var language by remember { mutableStateOf(KeyboardPreferences.language(this)) }
                var numberRow by remember { mutableStateOf(KeyboardPreferences.numberRow(this)) }
                var autoCapital by remember { mutableStateOf(KeyboardPreferences.autoCapital(this)) }
                var doubleSpace by remember { mutableStateOf(KeyboardPreferences.doubleSpacePeriod(this)) }
                var keyPreview by remember { mutableStateOf(KeyboardPreferences.keyPreview(this)) }
                var spaceSwipe by remember { mutableStateOf(KeyboardPreferences.spaceSwipeCursor(this)) }
                var incognito by remember { mutableStateOf(KeyboardPreferences.incognito(this)) }
                var hideToolbar by remember { mutableStateOf(KeyboardPreferences.hideToolbar(this)) }
                var keyBorder by remember { mutableStateOf(KeyboardPreferences.keyBorder(this)) }
                var accent by remember { mutableStateOf(KeyboardPreferences.accent(this)) }

                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Aero Keyboard", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        Text("Cài đặt • 10 tính năng mới", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        SettingCard {
                            Text("Chiều cao phím: ${keyHeight}dp", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = keyHeight.toFloat(),
                                onValueChange = {
                                    keyHeight = it.toInt()
                                    KeyboardPreferences.setKeyHeightDp(this@SettingsActivity, keyHeight)
                                },
                                valueRange = 50f..80f
                            )
                        }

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

                        SettingSwitch("Hàng số phía trên", numberRow) {
                            numberRow = it; KeyboardPreferences.setNumberRow(this@SettingsActivity, it)
                        }
                        SettingSwitch("Xem trước phím (popup)", keyPreview) {
                            keyPreview = it; KeyboardPreferences.setKeyPreview(this@SettingsActivity, it)
                        }
                        SettingSwitch("Tự viết hoa sau dấu câu", autoCapital) {
                            autoCapital = it; KeyboardPreferences.setAutoCapital(this@SettingsActivity, it)
                        }
                        SettingSwitch("Hai lần Space → chấm", doubleSpace) {
                            doubleSpace = it; KeyboardPreferences.setDoubleSpacePeriod(this@SettingsActivity, it)
                        }
                        SettingSwitch("Vuốt Space để di chuyển con trỏ", spaceSwipe) {
                            spaceSwipe = it; KeyboardPreferences.setSpaceSwipeCursor(this@SettingsActivity, it)
                        }
                        SettingSwitch("Chế độ ẩn danh (không lưu clipboard/emoji)", incognito) {
                            incognito = it; KeyboardPreferences.setIncognito(this@SettingsActivity, it)
                        }
                        SettingSwitch("Ẩn thanh công cụ", hideToolbar) {
                            hideToolbar = it; KeyboardPreferences.setHideToolbar(this@SettingsActivity, it)
                        }
                        SettingSwitch("Viền phím", keyBorder) {
                            keyBorder = it; KeyboardPreferences.setKeyBorder(this@SettingsActivity, it)
                        }
                        SettingSwitch("Âm thanh khi nhấn", sound) {
                            sound = it; KeyboardPreferences.setSound(this@SettingsActivity, it)
                        }
                        SettingSwitch("Rung khi nhấn", vibration) {
                            vibration = it; KeyboardPreferences.setVibration(this@SettingsActivity, it)
                        }

                        SettingCard {
                            Text("Chế độ một tay", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1 to "Trái", 0 to "Đầy đủ", 2 to "Phải").forEach { (v, label) ->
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

                        SettingCard {
                            Text("Giao diện", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("dark" to "Tối", "light" to "Sáng", "system" to "Auto").forEach { (v, label) ->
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

                        SettingCard {
                            Text("Màu accent", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("blue" to "Xanh", "green" to "Lá", "orange" to "Cam", "purple" to "Tím").forEach { (v, label) ->
                                    FilterChip(
                                        selected = accent == v,
                                        onClick = {
                                            accent = v
                                            KeyboardPreferences.setAccent(this@SettingsActivity, v)
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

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
                        }

                        Button(
                            onClick = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) { Text("Mở cài đặt bàn phím Android") }

                        OutlinedButton(
                            onClick = {
                                (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) { Text("Chọn Aero Keyboard") }

                        Text(
                            "v1.5.0 — 20 tính năng: popup, long-press dấu, giữ ⌫, double-space, auto-cap, vuốt space, âm, emoji gần đây, cụm từ, hàng số",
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
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
        Column(Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
