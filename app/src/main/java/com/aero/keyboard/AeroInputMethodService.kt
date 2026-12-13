package com.aero.keyboard

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat

class AeroInputMethodService : InputMethodService() {

    private enum class Mode { LETTERS, NUMBERS, SYMBOLS }
    private enum class Panel { NONE, EMOJI, CLIPBOARD, MORE }

    private var shiftLocked = false
    private var shiftOnce = false
    private var mode = Mode.LETTERS
    private var panel = Panel.NONE
    private var emojiCategoryIndex = 0
    private var language = "en"

    // Themes
    private var bgColor = 0xFF1C1B1F.toInt()
    private var keyBg = 0xFF2B2930.toInt()
    private var keyBgSpecial = 0xFF3B3841.toInt()
    private var keyBgAccent = 0xFF4A4458.toInt()
    private var textPrimary = 0xFFE6E1E5.toInt()
    private var textSecondary = 0xFFCAC4D0.toInt()
    private val enterColor = 0xFF6750A4.toInt()
    private val toolbarBg = 0xFF252329.toInt()

    override fun onCreateInputView(): View {
        loadTheme()
        language = KeyboardPreferences.language(this)
        return buildRoot()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        shiftOnce = false
        shiftLocked = false
        mode = Mode.LETTERS
        panel = Panel.NONE
        loadTheme()
        language = KeyboardPreferences.language(this)
        // Capture clipboard if new
        captureClipboard()
        setInputView(buildRoot())
    }

    private fun loadTheme() {
        when (KeyboardPreferences.theme(this)) {
            "light" -> {
                bgColor = 0xFFF2F0F4.toInt()
                keyBg = 0xFFFFFFFF.toInt()
                keyBgSpecial = 0xFFE7E0EC.toInt()
                keyBgAccent = 0xFFD0BCFF.toInt()
                textPrimary = 0xFF1C1B1F.toInt()
                textSecondary = 0xFF49454F.toInt()
            }
            else -> {
                bgColor = 0xFF1C1B1F.toInt()
                keyBg = 0xFF2B2930.toInt()
                keyBgSpecial = 0xFF3B3841.toInt()
                keyBgAccent = 0xFF4A4458.toInt()
                textPrimary = 0xFFE6E1E5.toInt()
                textSecondary = 0xFFCAC4D0.toInt()
            }
        }
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    private fun keyHeight(): Int = dp(KeyboardPreferences.keyHeightDp(this).toFloat())
    private fun hM() = dp(2f)
    private fun vM() = dp(4f)

    private fun rebuild() {
        setInputView(buildRoot())
    }

    private fun captureClipboard() {
        try {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = cm.primaryClip ?: return
            if (clip.itemCount > 0) {
                val t = clip.getItemAt(0).coerceToText(this)?.toString()?.trim()
                if (!t.isNullOrBlank()) KeyboardPreferences.addClipboard(this, t)
            }
        } catch (_: Exception) { }
    }

    private fun buildRoot(): LinearLayout {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(bgColor)
                alpha = (KeyboardPreferences.opacity(this@AeroInputMethodService) * 2.55f)
                    .toInt().coerceIn(0, 255)
                cornerRadii = floatArrayOf(
                    dp(16f).toFloat(), dp(16f).toFloat(),
                    dp(16f).toFloat(), dp(16f).toFloat(),
                    0f, 0f, 0f, 0f
                )
            }
        }

        // One-handed: wrap content with side spacers
        val oneHand = KeyboardPreferences.oneHanded(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(3f), dp(6f), dp(3f), dp(6f))
        }

        content.addView(buildToolbar())

        when (panel) {
            Panel.EMOJI -> content.addView(buildEmojiPanel())
            Panel.CLIPBOARD -> content.addView(buildClipboardPanel())
            Panel.MORE -> content.addView(buildMorePanel())
            Panel.NONE -> {
                when (mode) {
                    Mode.LETTERS -> addLetterRows(content)
                    Mode.NUMBERS -> addNumberRows(content)
                    Mode.SYMBOLS -> addSymbolRows(content)
                }
                content.addView(buildBottomRow())
            }
        }

        if (oneHand == 0) {
            outer.addView(content)
        } else {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val spacer = View(this)
            val paramsContent = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.72f)
            val paramsSpacer = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.28f)
            if (oneHand == 1) { // left
                row.addView(content, paramsContent)
                row.addView(spacer, paramsSpacer)
            } else { // right
                row.addView(spacer, paramsSpacer)
                row.addView(content, paramsContent)
            }
            outer.addView(row)
        }
        return outer
    }

    // ── Toolbar ──────────────────────────────────────────
    private fun buildToolbar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4f), dp(2f), dp(4f), dp(6f))
            background = GradientDrawable().apply {
                setColor(toolbarBg)
                cornerRadius = dp(10f).toFloat()
            }
        }

        fun tool(label: String, onClick: () -> Unit) = TextView(this).apply {
            text = label
            setTextColor(textPrimary)
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
            setOnClickListener {
                haptic()
                onClick()
            }
        }

        bar.addView(tool("😊") {
            panel = if (panel == Panel.EMOJI) Panel.NONE else Panel.EMOJI
            rebuild()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        bar.addView(tool("📋") {
            captureClipboard()
            panel = if (panel == Panel.CLIPBOARD) Panel.NONE else Panel.CLIPBOARD
            rebuild()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        bar.addView(tool("🎤") {
            startVoiceInput()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        bar.addView(tool("🌐") {
            openTranslate()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        bar.addView(tool("Aa") {
            // Text edit helpers panel via more
            panel = if (panel == Panel.MORE) Panel.NONE else Panel.MORE
            rebuild()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        bar.addView(tool(if (language == "vi") "VI" else "EN") {
            language = if (language == "vi") "en" else "vi"
            KeyboardPreferences.setLanguage(this@AeroInputMethodService, language)
            Toast.makeText(
                this@AeroInputMethodService,
                if (language == "vi") "Tiếng Việt (Telex cơ bản)" else "English",
                Toast.LENGTH_SHORT
            ).show()
            rebuild()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        return bar
    }

    // ── Emoji panel ──────────────────────────────────────
    private fun buildEmojiPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Category tabs
        val tabsScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(2f), dp(4f), dp(2f), dp(4f))
        }
        EmojiData.categories.forEachIndexed { i, cat ->
            val tv = TextView(this).apply {
                text = cat.icon
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
                background = if (i == emojiCategoryIndex) {
                    GradientDrawable().apply {
                        setColor(keyBgAccent)
                        cornerRadius = dp(10f).toFloat()
                    }
                } else null
                setOnClickListener {
                    emojiCategoryIndex = i
                    rebuild()
                }
            }
            tabs.addView(tv)
        }
        tabsScroll.addView(tabs)
        wrap.addView(tabsScroll)

        // Grid of emojis
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(200f)
            )
        }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val emojis = EmojiData.categories[emojiCategoryIndex].emojis
        var row: LinearLayout? = null
        emojis.forEachIndexed { idx, e ->
            if (idx % 8 == 0) {
                row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                }
                grid.addView(row)
            }
            val cell = TextView(this).apply {
                text = e
                textSize = 22f
                gravity = Gravity.CENTER
                setPadding(dp(6f), dp(8f), dp(6f), dp(8f))
                setOnClickListener {
                    haptic()
                    currentInputConnection?.commitText(e, 1)
                }
            }
            row?.addView(
                cell,
                LinearLayout.LayoutParams(0, dp(42f), 1f)
            )
        }
        scroll.addView(grid)
        wrap.addView(scroll)

        // Close
        wrap.addView(actionBarButton("Đóng emoji") {
            panel = Panel.NONE
            rebuild()
        })
        return wrap
    }

    // ── Clipboard panel ──────────────────────────────────
    private fun buildClipboardPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(this).apply {
            text = "Bảng ghi nhớ (clipboard)"
            setTextColor(textPrimary)
            textSize = 14f
            setPadding(dp(8f), dp(6f), dp(8f), dp(4f))
        }
        wrap.addView(title)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(180f)
            )
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val items = KeyboardPreferences.clipboardHistory(this)
        if (items.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Chưa có nội dung. Sao chép văn bản ở app khác rồi mở lại."
                setTextColor(textSecondary)
                setPadding(dp(12f), dp(16f), dp(12f), dp(16f))
            })
        } else {
            items.forEach { item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(dp(8f), dp(8f), dp(8f), dp(8f))
                    background = GradientDrawable().apply {
                        setColor(keyBg)
                        cornerRadius = dp(8f).toFloat()
                    }
                    setOnClickListener {
                        haptic()
                        currentInputConnection?.commitText(item, 1)
                        panel = Panel.NONE
                        rebuild()
                    }
                }
                row.addView(TextView(this).apply {
                    text = if (item.length > 80) item.take(80) + "…" else item
                    setTextColor(textPrimary)
                    textSize = 13f
                    maxLines = 2
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                list.addView(row, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(dp(4f), dp(3f), dp(4f), dp(3f)) })
            }
        }
        scroll.addView(list)
        wrap.addView(scroll)

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(actionBarButton("Xóa hết") {
            KeyboardPreferences.clearClipboard(this@AeroInputMethodService)
            rebuild()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        actions.addView(actionBarButton("Đóng") {
            panel = Panel.NONE
            rebuild()
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        wrap.addView(actions)
        return wrap
    }

    // ── More / text edit / one-hand ──────────────────────
    private fun buildMorePanel(): LinearLayout {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
        }
        wrap.addView(TextView(this).apply {
            text = "Chỉnh sửa văn bản & chế độ"
            setTextColor(textPrimary)
            textSize = 14f
            setPadding(0, 0, 0, dp(8f))
        })

        fun row(labels: List<Pair<String, () -> Unit>>) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            labels.forEach { (label, act) ->
                r.addView(
                    specialKey(label, keyBgSpecial) { act() },
                    LinearLayout.LayoutParams(0, keyHeight(), 1f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            wrap.addView(r)
        }

        row(listOf(
            "Select all" to {
                currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
            },
            "Cut" to {
                currentInputConnection?.performContextMenuAction(android.R.id.cut)
                captureClipboard()
            },
            "Copy" to {
                currentInputConnection?.performContextMenuAction(android.R.id.copy)
                captureClipboard()
            },
            "Paste" to {
                currentInputConnection?.performContextMenuAction(android.R.id.paste)
            }
        ))

        row(listOf(
            "← từ" to {
                currentInputConnection?.deleteSurroundingText(1, 0) // simple; word delete hard without IC
            },
            "Undo" to {
                // best-effort
                currentInputConnection?.performContextMenuAction(android.R.id.undo)
            },
            "←" to {
                currentInputConnection?.sendKeyEvent(
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
                )
                currentInputConnection?.sendKeyEvent(
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_LEFT)
                )
            },
            "→" to {
                currentInputConnection?.sendKeyEvent(
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                )
                currentInputConnection?.sendKeyEvent(
                    android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                )
            }
        ))

        // One-handed
        wrap.addView(TextView(this).apply {
            text = "Chế độ một tay"
            setTextColor(textSecondary)
            textSize = 12f
            setPadding(0, dp(8f), 0, dp(4f))
        })
        row(listOf(
            "Trái" to {
                KeyboardPreferences.setOneHanded(this@AeroInputMethodService, 1)
                panel = Panel.NONE
                rebuild()
            },
            "Đầy đủ" to {
                KeyboardPreferences.setOneHanded(this@AeroInputMethodService, 0)
                panel = Panel.NONE
                rebuild()
            },
            "Phải" to {
                KeyboardPreferences.setOneHanded(this@AeroInputMethodService, 2)
                panel = Panel.NONE
                rebuild()
            }
        ))

        // Theme quick
        wrap.addView(TextView(this).apply {
            text = "Giao diện"
            setTextColor(textSecondary)
            textSize = 12f
            setPadding(0, dp(8f), 0, dp(4f))
        })
        row(listOf(
            "Tối" to {
                KeyboardPreferences.setTheme(this@AeroInputMethodService, "dark")
                loadTheme()
                panel = Panel.NONE
                rebuild()
            },
            "Sáng" to {
                KeyboardPreferences.setTheme(this@AeroInputMethodService, "light")
                loadTheme()
                panel = Panel.NONE
                rebuild()
            }
        ))

        wrap.addView(actionBarButton("Đóng") {
            panel = Panel.NONE
            rebuild()
        })
        return wrap
    }

    private fun actionBarButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            background = makeKeyBackground(keyBgSpecial)
            setOnClickListener { haptic(); action() }
        }
    }

    // ── Letter / number / symbol rows ────────────────────
    private fun addLetterRows(root: LinearLayout) {
        val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        rows.forEachIndexed { index, chars ->
            val line = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                orientation = LinearLayout.HORIZONTAL
            }
            if (index == 2) {
                val shiftLabel = if (shiftLocked) "⇪" else "⇧"
                line.addView(
                    specialKey(shiftLabel, keyBgSpecial) {
                        when {
                            shiftLocked -> { shiftLocked = false; shiftOnce = false }
                            shiftOnce -> { shiftLocked = true; shiftOnce = false }
                            else -> shiftOnce = true
                        }
                        rebuild()
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1.35f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            chars.forEach { ch ->
                val base = ch.toString()
                val label = if (shiftOnce || shiftLocked) base.uppercase() else base
                line.addView(
                    key(label) {
                        commitChar(label)
                        if (shiftOnce && !shiftLocked) {
                            shiftOnce = false
                            rebuild()
                        }
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            if (index == 2) {
                line.addView(
                    specialKey("⌫", keyBgSpecial) {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1.35f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            root.addView(line)
        }
    }

    /** Basic Vietnamese Telex: type tone mark after letter (s f r x j) */
    private fun commitChar(label: String) {
        val ic = currentInputConnection ?: return
        if (language != "vi" || label.length != 1) {
            ic.commitText(label, 1)
            return
        }
        val tone = label.lowercase()
        val before = ic.getTextBeforeCursor(1, 0)?.toString()
        if (before.isNullOrEmpty()) {
            ic.commitText(label, 1)
            return
        }
        val base = before[0]
        val mapped = telexCombine(base, tone)
        if (mapped != null) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(mapped.toString(), 1)
        } else {
            ic.commitText(label, 1)
        }
    }

    private fun telexCombine(base: Char, tone: String): Char? {
        // Minimal Telex: a + s = á, a + f = à, a + r = ả, a + x = ã, a + j = ạ
        // also aa=â, aw=ă, ee=ê, oo=ô, ow=ơ, uw=ư, dd=đ
        val pairs = mapOf(
            'a' to mapOf("s" to 'á', "f" to 'à', "r" to 'ả', "x" to 'ã', "j" to 'ạ', "a" to 'â', "w" to 'ă'),
            'A' to mapOf("s" to 'Á', "f" to 'À', "r" to 'Ả', "x" to 'Ã', "j" to 'Ạ', "a" to 'Â', "w" to 'Ă'),
            'ă' to mapOf("s" to 'ắ', "f" to 'ằ', "r" to 'ẳ', "x" to 'ẵ', "j" to 'ặ'),
            'â' to mapOf("s" to 'ấ', "f" to 'ầ', "r" to 'ẩ', "x" to 'ẫ', "j" to 'ậ'),
            'e' to mapOf("s" to 'é', "f" to 'è', "r" to 'ẻ', "x" to 'ẽ', "j" to 'ẹ', "e" to 'ê'),
            'E' to mapOf("s" to 'É', "f" to 'È', "r" to 'Ẻ', "x" to 'Ẽ', "j" to 'Ẹ', "e" to 'Ê'),
            'ê' to mapOf("s" to 'ế', "f" to 'ề', "r" to 'ể', "x" to 'ễ', "j" to 'ệ'),
            'o' to mapOf("s" to 'ó', "f" to 'ò', "r" to 'ỏ', "x" to 'õ', "j" to 'ọ', "o" to 'ô', "w" to 'ơ'),
            'O' to mapOf("s" to 'Ó', "f" to 'Ò', "r" to 'Ỏ', "x" to 'Õ', "j" to 'Ọ', "o" to 'Ô', "w" to 'Ơ'),
            'ô' to mapOf("s" to 'ố', "f" to 'ồ', "r" to 'ổ', "x" to 'ỗ', "j" to 'ộ'),
            'ơ' to mapOf("s" to 'ớ', "f" to 'ờ', "r" to 'ở', "x" to 'ỡ', "j" to 'ợ'),
            'u' to mapOf("s" to 'ú', "f" to 'ù', "r" to 'ủ', "x" to 'ũ', "j" to 'ụ', "w" to 'ư'),
            'U' to mapOf("s" to 'Ú', "f" to 'Ù', "r" to 'Ủ', "x" to 'Ũ', "j" to 'Ụ', "w" to 'Ư'),
            'ư' to mapOf("s" to 'ứ', "f" to 'ừ', "r" to 'ử', "x" to 'ữ', "j" to 'ự'),
            'i' to mapOf("s" to 'í', "f" to 'ì', "r" to 'ỉ', "x" to 'ĩ', "j" to 'ị'),
            'I' to mapOf("s" to 'Í', "f" to 'Ì', "r" to 'Ỉ', "x" to 'Ĩ', "j" to 'Ị'),
            'y' to mapOf("s" to 'ý', "f" to 'ỳ', "r" to 'ỷ', "x" to 'ỹ', "j" to 'ỵ'),
            'Y' to mapOf("s" to 'Ý', "f" to 'Ỳ', "r" to 'Ỷ', "x" to 'Ỹ', "j" to 'Ỵ'),
            'd' to mapOf("d" to 'đ'),
            'D' to mapOf("d" to 'Đ')
        )
        return pairs[base]?.get(tone)
    }

    private fun addNumberRows(root: LinearLayout) {
        val r0 = "1234567890"
        val r1 = "-/:;()$&@\""
        val r2 = ".,?!'"
        listOf(r0, r1, r2).forEachIndexed { index, chars ->
            val line = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                orientation = LinearLayout.HORIZONTAL
            }
            if (index == 2) {
                line.addView(
                    specialKey("#+=", keyBgSpecial) {
                        mode = Mode.SYMBOLS
                        rebuild()
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1.4f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            chars.forEach { ch ->
                line.addView(
                    key(ch.toString()) { currentInputConnection?.commitText(ch.toString(), 1) },
                    LinearLayout.LayoutParams(0, keyHeight(), 1f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            if (index == 2) {
                line.addView(
                    specialKey("⌫", keyBgSpecial) {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1.4f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            root.addView(line)
        }
    }

    private fun addSymbolRows(root: LinearLayout) {
        val r0 = "[]{}#%^*+="
        val r1 = "_\\|~<>€£¥•"
        val r2 = ".,?!'"
        listOf(r0, r1, r2).forEachIndexed { index, chars ->
            val line = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                orientation = LinearLayout.HORIZONTAL
            }
            if (index == 2) {
                line.addView(
                    specialKey("123", keyBgSpecial) {
                        mode = Mode.NUMBERS
                        rebuild()
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1.4f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            chars.forEach { ch ->
                line.addView(
                    key(ch.toString()) { currentInputConnection?.commitText(ch.toString(), 1) },
                    LinearLayout.LayoutParams(0, keyHeight(), 1f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            if (index == 2) {
                line.addView(
                    specialKey("⌫", keyBgSpecial) {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    },
                    LinearLayout.LayoutParams(0, keyHeight(), 1.4f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            root.addView(line)
        }
    }

    private fun buildBottomRow(): LinearLayout {
        val bottom = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }
        val modeLabel = if (mode == Mode.LETTERS) "?123" else "ABC"
        bottom.addView(
            specialKey(modeLabel, keyBgSpecial) {
                mode = if (mode == Mode.LETTERS) Mode.NUMBERS else Mode.LETTERS
                shiftOnce = false
                shiftLocked = false
                rebuild()
            },
            LinearLayout.LayoutParams(0, keyHeight(), 1.3f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )
        bottom.addView(
            key(",") { currentInputConnection?.commitText(",", 1) },
            LinearLayout.LayoutParams(0, keyHeight(), 0.85f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )
        val spaceLabel = if (language == "vi") "Tiếng Việt" else "English"
        bottom.addView(
            specialKey(spaceLabel, keyBgAccent) {
                currentInputConnection?.commitText(" ", 1)
            },
            LinearLayout.LayoutParams(0, keyHeight(), 4.2f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )
        bottom.addView(
            key(".") { currentInputConnection?.commitText(".", 1) },
            LinearLayout.LayoutParams(0, keyHeight(), 0.85f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )
        bottom.addView(
            specialKey("↵", enterColor) {
                val ic = currentInputConnection ?: return@specialKey
                val actionId = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                if (actionId != null &&
                    actionId != EditorInfo.IME_ACTION_NONE &&
                    actionId != EditorInfo.IME_ACTION_UNSPECIFIED
                ) {
                    ic.performEditorAction(actionId)
                } else {
                    ic.sendKeyEvent(
                        android.view.KeyEvent(
                            android.view.KeyEvent.ACTION_DOWN,
                            android.view.KeyEvent.KEYCODE_ENTER
                        )
                    )
                    ic.sendKeyEvent(
                        android.view.KeyEvent(
                            android.view.KeyEvent.ACTION_UP,
                            android.view.KeyEvent.KEYCODE_ENTER
                        )
                    )
                }
            },
            LinearLayout.LayoutParams(0, keyHeight(), 1.3f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )
        return bottom
    }

    // ── Voice & Translate ────────────────────────────────
    private fun startVoiceInput() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(
                this,
                "Cần cấp quyền Micro trong Cài đặt ứng dụng",
                Toast.LENGTH_LONG
            ).show()
            // Open app settings
            try {
                val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = Uri.parse("package:$packageName")
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (_: Exception) { }
            return
        }
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    if (language == "vi") "vi-VN" else "en-US"
                )
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Nói gì đó…")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            // IME cannot easily get activity result; open recognizer and user pastes, or use
            // continuous recognition later. For now launch system UI.
            startActivity(intent)
            Toast.makeText(this, "Sau khi nhận dạng, chạm 📋 để dán", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Thiết bị không hỗ trợ nhận dạng giọng nói", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openTranslate() {
        // Open Google Translate with current selection / last text if possible
        try {
            val text = currentInputConnection?.getSelectedText(0)?.toString()
                ?: currentInputConnection?.getTextBeforeCursor(200, 0)?.toString()
                ?: ""
            val uri = if (text.isNotBlank()) {
                Uri.parse(
                    "https://translate.google.com/?sl=auto&tl=${if (language == "vi") "en" else "vi"}&text=" +
                        Uri.encode(text.take(500)) + "&op=translate"
                )
            } else {
                Uri.parse("https://translate.google.com")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Không mở được Google Dịch", Toast.LENGTH_SHORT).show()
        }
    }

    private fun haptic() {
        if (KeyboardPreferences.vibration(this)) {
            // performed on view
        }
    }

    private fun key(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(textPrimary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, 0, 0, 0)
            minHeight = 0
            minimumHeight = 0
            background = makeKeyBackground(keyBg)
            stateListAnimator = null
            elevation = 0f
            setOnClickListener {
                if (KeyboardPreferences.vibration(this@AeroInputMethodService)) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                }
                action()
            }
        }
    }

    private fun specialKey(label: String, bg: Int, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTextColor(if (bg == enterColor) Color.WHITE else textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(0, 0, 0, 0)
            minHeight = 0
            minimumHeight = 0
            background = makeKeyBackground(bg)
            stateListAnimator = null
            elevation = 0f
            setOnClickListener {
                if (KeyboardPreferences.vibration(this@AeroInputMethodService)) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                }
                action()
            }
        }
    }

    private fun makeKeyBackground(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(12f).toFloat()
        }
    }
}
