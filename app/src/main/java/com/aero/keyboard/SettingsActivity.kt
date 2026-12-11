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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var opacity by remember { mutableIntStateOf(KeyboardPreferences.opacity(this)) }
                var sound by remember { mutableStateOf(KeyboardPreferences.sound(this)) }
                var vibration by remember { mutableStateOf(KeyboardPreferences.vibration(this)) }
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Text("Aero Keyboard", style = MaterialTheme.typography.headlineMedium)
                        Text("Cài đặt bàn phím", style = MaterialTheme.typography.titleMedium)
                        Card {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Độ trong suốt nền: $opacity%")
                                Slider(value = opacity.toFloat(), onValueChange = {
                                    opacity = it.toInt()
                                    KeyboardPreferences.setOpacity(this@SettingsActivity, opacity)
                                }, valueRange = 0f..100f)
                                Text("Mặc định 70%. Giá trị thấp hơn làm nền trong hơn.")
                            }
                        }
                        SettingSwitch("Âm thanh khi nhấn phím", sound) {
                            sound = it; KeyboardPreferences.setSound(this@SettingsActivity, it)
                        }
                        SettingSwitch("Rung khi nhấn phím", vibration) {
                            vibration = it; KeyboardPreferences.setVibration(this@SettingsActivity, it)
                        }
                        Button(onClick = { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                            modifier = Modifier.fillMaxWidth()) { Text("Mở cài đặt bàn phím Android") }
                        OutlinedButton(onClick = {
                            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
                        }, modifier = Modifier.fillMaxWidth()) { Text("Chọn Aero Keyboard") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Card {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, Modifier.weight(1f).padding(top = 10.dp))
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}
