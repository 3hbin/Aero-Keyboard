package com.aero.keyboard

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout

class AeroInputMethodService : InputMethodService() {
    override fun onCreateInputView(): View = buildKeyboard()

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        setInputView(buildKeyboard())
    }

    private fun buildKeyboard(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(5, 8, 5, 8)
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = 22f
                alpha = (KeyboardPreferences.opacity(this@AeroInputMethodService) * 2.55f).toInt().coerceIn(0, 255)
            }
        }
        listOf("qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫").forEach { chars ->
            val line = LinearLayout(this).apply { gravity = Gravity.CENTER }
            chars.forEach { ch ->
                val label = ch.toString()
                line.addView(key(label) {
                    when (ch) {
                        '⌫' -> currentInputConnection?.deleteSurroundingText(1, 0)
                        '⇧' -> Unit
                        else -> currentInputConnection?.commitText(label, 1)
                    }
                }, LinearLayout.LayoutParams(0, 48, 1f).apply { setMargins(2, 3, 2, 3) })
            }
            root.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER }
        bottom.addView(key("?123") {}, LinearLayout.LayoutParams(0, 48, 1.2f))
        bottom.addView(key(",") { currentInputConnection?.commitText(",", 1) }, LinearLayout.LayoutParams(0, 48, .7f))
        bottom.addView(key("English") { currentInputConnection?.commitText(" ", 1) }, LinearLayout.LayoutParams(0, 48, 4f))
        bottom.addView(key(".") { currentInputConnection?.commitText(".", 1) }, LinearLayout.LayoutParams(0, 48, .7f))
        bottom.addView(key("↵") {
            currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER))
            currentInputConnection?.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER))
        }, LinearLayout.LayoutParams(0, 48, 1.2f))
        root.addView(bottom)
        return root
    }

    private fun key(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply { setColor(0x66444B5A); cornerRadius = 12f }
        setOnClickListener {
            if (KeyboardPreferences.vibration(this@AeroInputMethodService))
                performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            action()
        }
    }
}
