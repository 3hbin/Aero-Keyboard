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
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat

class AeroInputMethodService : InputMethodService() {

    private enum class Mode { LETTERS, NUMBERS, SYMBOLS }
    private enum class Panel { NONE, EMOJI, CLIPBOARD, MORE, PHRASES }

    private var shiftLocked = false
    private var shiftOnce = false
    private var mode = Mode.LETTERS
    private var panel = Panel.NONE
    private var emojiCategoryIndex = 0
    private var language = "en"
    private var lastSpaceTime = 0L
    private var undoBuffer: String? = null
    private var emojiSearchQuery = ""

    private val handler = Handler(Looper.getMainLooper())
    private var deleteRepeating = false
    private var previewPopup: PopupWindow? = null

    private var bgColor = 0xFF1A1A1A.toInt()
    private var keyBg = 0xFF2C2C2C.toInt()
    private var keyBgSpecial = 0xFF3C3C3C.toInt()
    private var keyBgAccent = 0xFF3A3A3A.toInt()
    private var textPrimary = 0xFFFFFFFF.toInt()
    private var textSecondary = 0xFFDADADA.toInt()
    private var enterColor = 0xFF8AB4F8.toInt()
    private val toolbarBg = 0xFF202020.toInt()

    // Long-press accent maps (feature: long-press dấu)
    private val longPressMap = mapOf(
        "a" to listOf("à", "á", "ả", "ã", "ạ", "ă", "ằ", "ắ", "ẳ", "ẵ", "ặ", "â", "ầ", "ấ", "ẩ", "ẫ", "ậ"),
        "A" to listOf("À", "Á", "Ả", "Ã", "Ạ", "Ă", "Ằ", "Ắ", "Ẳ", "Ẵ", "Ặ", "Â", "Ầ", "Ấ", "Ẩ", "Ẫ", "Ậ"),
        "e" to listOf("è", "é", "ẻ", "ẽ", "ẹ", "ê", "ề", "ế", "ể", "ễ", "ệ"),
        "E" to listOf("È", "É", "Ẻ", "Ẽ", "Ẹ", "Ê", "Ề", "Ế", "Ể", "Ễ", "Ệ"),
        "o" to listOf("ò", "ó", "ỏ", "õ", "ọ", "ô", "ồ", "ố", "ổ", "ỗ", "ộ", "ơ", "ờ", "ớ", "ở", "ỡ", "ợ"),
        "O" to listOf("Ò", "Ó", "Ỏ", "Õ", "Ọ", "Ô", "Ồ", "Ố", "Ổ", "Ỗ", "Ộ", "Ơ", "Ờ", "Ớ", "Ở", "Ỡ", "Ợ"),
        "u" to listOf("ù", "ú", "ủ", "ũ", "ụ", "ư", "ừ", "ứ", "ử", "ữ", "ự"),
        "U" to listOf("Ù", "Ú", "Ủ", "Ũ", "Ụ", "Ư", "Ừ", "Ứ", "Ử", "Ữ", "Ự"),
        "i" to listOf("ì", "í", "ỉ", "ĩ", "ị"),
        "I" to listOf("Ì", "Í", "Ỉ", "Ĩ", "Ị"),
        "y" to listOf("ỳ", "ý", "ỷ", "ỹ", "ỵ"),
        "Y" to listOf("Ỳ", "Ý", "Ỷ", "Ỹ", "Ỵ"),
        "d" to listOf("đ"),
        "D" to listOf("Đ"),
        "." to listOf("…", "•", "·"),
        "," to listOf("、", "，"),
        "?" to listOf("¿"),
        "!" to listOf("¡"),
        "-" to listOf("—", "–", "_"),
        "'" to listOf("'", "'", "‚", "‘", "’"),
        "\"" to listOf("\"", "“", "”", "«", "»")
    )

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
        // Auto-capital at start of field
        if (KeyboardPreferences.autoCapital(this)) {
            val caps = info?.inputType?.and(EditorInfo.TYPE_MASK_CLASS) == EditorInfo.TYPE_CLASS_TEXT
            if (caps) shiftOnce = true
        }
        captureClipboard()
        setInputView(buildRoot())
    }

    override fun onDestroy() {
        dismissPreview()
        stopDeleteRepeat()
        super.onDestroy()
    }

    private fun loadTheme() {
        var theme = KeyboardPreferences.theme(this)
        if (theme == "system") {
            val night = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            theme = if (night) "dark" else "light"
        }
        when (theme) {
            "light" -> {
                bgColor = 0xFFDCE1E9.toInt()
                keyBg = 0xFFFFFFFF.toInt()
                keyBgSpecial = 0xFFC8CDD5.toInt()
                keyBgAccent = 0xFFE8EAED.toInt()
                textPrimary = 0xFF202124.toInt()
                textSecondary = 0xFF3C4043.toInt()
            }
            else -> {
                bgColor = 0xFF1A1A1A.toInt()
                keyBg = 0xFF2C2C2C.toInt()
                keyBgSpecial = 0xFF3C3C3C.toInt()
                keyBgAccent = 0xFF3A3A3A.toInt()
                textPrimary = 0xFFFFFFFF.toInt()
                textSecondary = 0xFFDADADA.toInt()
            }
        }
        enterColor = when (KeyboardPreferences.accent(this)) {
            "green" -> 0xFF81C995.toInt()
            "orange" -> 0xFFFDD663.toInt()
            "purple" -> 0xFFD7AEFB.toInt()
            else -> 0xFF8AB4F8.toInt() // blue
        }
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    private fun keyHeight(): Int = dp(KeyboardPreferences.keyHeightDp(this).toFloat())
    private fun hM() = dp(3f)
    private fun vM() = dp(5f)

    private fun rebuild() {
        dismissPreview()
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

    private fun playClick() {
        if (!KeyboardPreferences.sound(this)) return
        try {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.playSoundEffect(AudioManager.FX_KEY_CLICK, 0.6f)
        } catch (_: Exception) { }
    }

    private fun haptic() {
        // applied on views
    }

    private fun feedback(view: View) {
        if (KeyboardPreferences.vibration(this)) {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        }
        playClick()
    }

    // ── Key preview popup ─────────────────────────────────
    private fun showPreview(anchor: View, label: String) {
        if (!KeyboardPreferences.keyPreview(this) || label.isBlank()) return
        dismissPreview()
        val tv = TextView(this).apply {
            text = label
            setTextColor(textPrimary)
            textSize = 28f
            gravity = Gravity.CENTER
            setPadding(dp(16f), dp(10f), dp(16f), dp(10f))
            background = GradientDrawable().apply {
                setColor(keyBgSpecial)
                cornerRadius = dp(10f).toFloat()
                setStroke(dp(1f), 0x33FFFFFF)
            }
        }
        previewPopup = PopupWindow(tv, dp(56f), dp(56f), false).apply {
            elevation = 12f
            isOutsideTouchable = true
        }
        try {
            previewPopup?.showAsDropDown(anchor, (anchor.width - dp(56f)) / 2, -anchor.height - dp(56f))
        } catch (_: Exception) { }
    }

    private fun dismissPreview() {
        try { previewPopup?.dismiss() } catch (_: Exception) { }
        previewPopup = null
    }

    // ── Hold-delete ───────────────────────────────────────
    private val deleteRunnable = object : Runnable {
        override fun run() {
            if (!deleteRepeating) return
            currentInputConnection?.deleteSurroundingText(1, 0)
            handler.postDelayed(this, 40)
        }
    }

    private fun startDeleteRepeat() {
        deleteRepeating = true
        handler.postDelayed(deleteRunnable, 350)
    }

    private fun stopDeleteRepeat() {
        deleteRepeating = false
        handler.removeCallbacks(deleteRunnable)
    }

    // ── Long-press accent picker ──────────────────────────
    private fun showLongPressPicker(anchor: View, base: String) {
        val options = longPressMap[base] ?: return
        dismissPreview()
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
            background = GradientDrawable().apply {
                setColor(keyBgSpecial)
                cornerRadius = dp(12f).toFloat()
            }
        }
        val popup = PopupWindow(row, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, true)
        options.forEach { opt ->
            val b = TextView(this).apply {
                text = opt
                setTextColor(textPrimary)
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
                setOnClickListener {
                    currentInputConnection?.commitText(opt, 1)
                    afterCommitLetter()
                    popup.dismiss()
                }
            }
            row.addView(b)
        }
        try {
            popup.showAsDropDown(anchor, 0, -anchor.height - dp(52f))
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

        val oneHand = KeyboardPreferences.oneHanded(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4f), dp(4f), dp(4f), dp(8f))
        }

        if (!KeyboardPreferences.hideToolbar(this)) {
            content.addView(buildToolbar())
        }

        when (panel) {
            Panel.EMOJI -> content.addView(buildEmojiPanel())
            Panel.CLIPBOARD -> content.addView(buildClipboardPanel())
            Panel.MORE -> content.addView(buildMorePanel())
            Panel.PHRASES -> content.addView(buildPhrasesPanel())
            Panel.NONE -> {
                when (mode) {
                    Mode.LETTERS -> {
                        if (KeyboardPreferences.numberRow(this)) addTopNumberRow(content)
                        addLetterRows(content)
                    }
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
            if (oneHand == 1) {
                row.addView(content, paramsContent)
                row.addView(spacer, paramsSpacer)
            } else {
                row.addView(spacer, paramsSpacer)
                row.addView(content, paramsContent)
            }
            outer.addView(row)
        }
        return outer
    }

    private fun buildToolbar(): LinearLayout {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6f), dp(4f), dp(6f), dp(6f))
            background = GradientDrawable().apply {
                setColor(toolbarBg)
                cornerRadius = dp(14f).toFloat()
            }
        }

        fun iconBtn(resId: Int, contentDesc: String, onClick: () -> Unit): ImageButton {
            return ImageButton(this).apply {
                setImageResource(resId)
                contentDescription = contentDesc
                background = GradientDrawable().apply {
                    setColor(0x00000000)
                    cornerRadius = dp(20f).toFloat()
                }
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
                imageTintList = android.content.res.ColorStateList.valueOf(textSecondary)
                setOnClickListener {
                    feedback(this)
                    onClick()
                }
            }
        }

        bar.addView(iconBtn(R.drawable.ic_emoji, "Emoji") {
            panel = if (panel == Panel.EMOJI) Panel.NONE else Panel.EMOJI
            rebuild()
        }, LinearLayout.LayoutParams(0, dp(40f), 1f))

        bar.addView(iconBtn(R.drawable.ic_clipboard, "Clipboard") {
            captureClipboard()
            panel = if (panel == Panel.CLIPBOARD) Panel.NONE else Panel.CLIPBOARD
            rebuild()
        }, LinearLayout.LayoutParams(0, dp(40f), 1f))

        // Phrases (feature 9)
        bar.addView(iconBtn(R.drawable.ic_text_edit, "Phrases") {
            panel = if (panel == Panel.PHRASES) Panel.NONE else Panel.PHRASES
            rebuild()
        }, LinearLayout.LayoutParams(0, dp(40f), 1f))

        bar.addView(iconBtn(R.drawable.ic_mic, "Mic") {
            startVoiceInput()
        }, LinearLayout.LayoutParams(0, dp(40f), 1f))

        bar.addView(iconBtn(R.drawable.ic_translate, "Translate") {
            openTranslate()
        }, LinearLayout.LayoutParams(0, dp(40f), 1f))

        bar.addView(iconBtn(R.drawable.ic_settings, "More") {
            panel = if (panel == Panel.MORE) Panel.NONE else Panel.MORE
            rebuild()
        }, LinearLayout.LayoutParams(0, dp(40f), 1f))

        val langChip = TextView(this).apply {
            text = if (language == "vi") "VI" else "EN"
            setTextColor(textPrimary)
            textSize = 13f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            background = GradientDrawable().apply {
                setColor(keyBgSpecial)
                cornerRadius = dp(16f).toFloat()
            }
            setPadding(dp(10f), dp(6f), dp(10f), dp(6f))
            setOnClickListener {
                language = if (language == "vi") "en" else "vi"
                KeyboardPreferences.setLanguage(this@AeroInputMethodService, language)
                Toast.makeText(
                    this@AeroInputMethodService,
                    if (language == "vi") "Tiếng Việt (Telex)" else "English",
                    Toast.LENGTH_SHORT
                ).show()
                rebuild()
            }
        }
        bar.addView(langChip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34f)).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = dp(4f)
            marginEnd = dp(2f)
        })

        return bar
    }

    // ── Phrases panel ─────────────────────────────────────
    private fun buildPhrasesPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(TextView(this).apply {
            text = "Cụm từ nhanh"
            setTextColor(textPrimary)
            textSize = 14f
            setPadding(dp(8f), dp(6f), dp(8f), dp(4f))
        })
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180f))
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        KeyboardPreferences.phrases(this).forEach { phrase ->
            val row = TextView(this).apply {
                text = phrase
                setTextColor(textPrimary)
                textSize = 15f
                setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
                background = GradientDrawable().apply {
                    setColor(keyBg)
                    cornerRadius = dp(10f).toFloat()
                }
                setOnClickListener {
                    feedback(this)
                    currentInputConnection?.commitText(phrase, 1)
                    panel = Panel.NONE
                    rebuild()
                }
            }
            list.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(dp(6f), dp(4f), dp(6f), dp(4f)) })
        }
        scroll.addView(list)
        wrap.addView(scroll)
        wrap.addView(actionBarButton("Đóng") {
            panel = Panel.NONE
            rebuild()
        })
        return wrap
    }

    private fun buildEmojiPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // Filter chips (tìm theo nhóm)
        val searchScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(6f), dp(4f), dp(6f), dp(4f))
        }
        val filters = listOf("" to "Tất cả", "Mặt" to "Mặt", "Người" to "Người", "Động" to "Động vật", "Đồ ăn" to "Đồ ăn", "Du lịch" to "Du lịch")
        filters.forEach { (q, label) ->
            val selected = emojiSearchQuery == q || (q.isEmpty() && emojiSearchQuery.isEmpty())
            searchRow.addView(TextView(this).apply {
                text = label
                setTextColor(if (selected) textPrimary else textSecondary)
                textSize = 12f
                setPadding(dp(12f), dp(8f), dp(12f), dp(8f))
                background = GradientDrawable().apply {
                    setColor(if (selected) keyBgAccent else keyBg)
                    cornerRadius = dp(14f).toFloat()
                }
                setOnClickListener {
                    emojiSearchQuery = q
                    if (q.isNotEmpty()) {
                        val idx = EmojiData.categories.indexOfFirst { it.name.contains(q, ignoreCase = true) }
                        if (idx >= 0) emojiCategoryIndex = idx
                    }
                    rebuild()
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(3f), 0, dp(3f), 0)
            })
        }
        searchScroll.addView(searchRow)
        wrap.addView(searchScroll)

        // Recent emoji row
        val recent = KeyboardPreferences.recentEmojis(this)
        if (recent.isNotEmpty()) {
            wrap.addView(TextView(this).apply {
                text = "Gần đây"
                setTextColor(textSecondary)
                textSize = 12f
                setPadding(dp(8f), dp(4f), dp(8f), dp(2f))
            })
            val recentRow = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
            val recentLine = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            recent.forEach { e ->
                recentLine.addView(TextView(this).apply {
                    text = e
                    textSize = 22f
                    setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
                    setOnClickListener {
                        feedback(this)
                        currentInputConnection?.commitText(e, 1)
                        KeyboardPreferences.addRecentEmoji(this@AeroInputMethodService, e)
                    }
                })
            }
            recentRow.addView(recentLine)
            wrap.addView(recentRow)
        }

        val tabsScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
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

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180f))
        }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val emojis = if (emojiSearchQuery.isNotBlank()) {
            EmojiData.allEmojis().filter {
                // simple: filter by index cycling keywords is limited; show all matching recent category labels
                true
            }.let { all ->
                // Map ASCII query to categories by keyword
                val q = emojiSearchQuery.lowercase()
                val cat = EmojiData.categories.filter {
                    it.name.lowercase().contains(q) || it.icon.contains(q)
                }
                if (cat.isNotEmpty()) cat.flatMap { it.emojis }
                else EmojiData.categories[emojiCategoryIndex].emojis
            }
        } else {
            EmojiData.categories[emojiCategoryIndex].emojis
        }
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
                    feedback(this)
                    currentInputConnection?.commitText(e, 1)
                    KeyboardPreferences.addRecentEmoji(this@AeroInputMethodService, e)
                }
            }
            row?.addView(cell, LinearLayout.LayoutParams(0, dp(42f), 1f))
        }
        scroll.addView(grid)
        wrap.addView(scroll)
        wrap.addView(actionBarButton("Đóng emoji") {
            panel = Panel.NONE
            rebuild()
        })
        return wrap
    }

    private fun buildClipboardPanel(): LinearLayout {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(TextView(this).apply {
            text = "Bảng ghi nhớ"
            setTextColor(textPrimary)
            textSize = 14f
            setPadding(dp(8f), dp(6f), dp(8f), dp(4f))
        })
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180f))
        }
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val items = KeyboardPreferences.clipboardHistory(this)
        if (items.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Chưa có nội dung."
                setTextColor(textSecondary)
                setPadding(dp(12f), dp(16f), dp(12f), dp(16f))
            })
        } else {
            items.forEach { item ->
                val row = TextView(this).apply {
                    text = if (item.length > 80) item.take(80) + "…" else item
                    setTextColor(textPrimary)
                    textSize = 13f
                    maxLines = 2
                    setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
                    background = GradientDrawable().apply {
                        setColor(keyBg)
                        cornerRadius = dp(8f).toFloat()
                    }
                    setOnClickListener {
                        feedback(this)
                        currentInputConnection?.commitText(item, 1)
                        panel = Panel.NONE
                        rebuild()
                    }
                }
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

    private fun buildMorePanel(): LinearLayout {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6f), dp(6f), dp(6f), dp(6f))
        }
        wrap.addView(TextView(this).apply {
            text = "Chỉnh sửa & chế độ"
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
            "All" to { currentInputConnection?.performContextMenuAction(android.R.id.selectAll) },
            "Cut" to {
                currentInputConnection?.performContextMenuAction(android.R.id.cut)
                captureClipboard()
            },
            "Copy" to {
                currentInputConnection?.performContextMenuAction(android.R.id.copy)
                captureClipboard()
            },
            "Paste" to { currentInputConnection?.performContextMenuAction(android.R.id.paste) }
        ))
        row(listOf(
            "Undo" to { undoLast() },
            "Del từ" to { deleteWord() },
            "56dp" to {
                KeyboardPreferences.setKeyHeightDp(this@AeroInputMethodService, 56)
                panel = Panel.NONE; rebuild()
            },
            "68dp" to {
                KeyboardPreferences.setKeyHeightDp(this@AeroInputMethodService, 68)
                panel = Panel.NONE; rebuild()
            }
        ))

        row(listOf(
            "←" to { sendDpad(android.view.KeyEvent.KEYCODE_DPAD_LEFT) },
            "→" to { sendDpad(android.view.KeyEvent.KEYCODE_DPAD_RIGHT) },
            "↑" to { sendDpad(android.view.KeyEvent.KEYCODE_DPAD_UP) },
            "↓" to { sendDpad(android.view.KeyEvent.KEYCODE_DPAD_DOWN) }
        ))

        wrap.addView(TextView(this).apply {
            text = "Một tay"
            setTextColor(textSecondary)
            textSize = 12f
            setPadding(0, dp(8f), 0, dp(4f))
        })
        row(listOf(
            "Trái" to {
                KeyboardPreferences.setOneHanded(this@AeroInputMethodService, 1)
                panel = Panel.NONE; rebuild()
            },
            "Đầy đủ" to {
                KeyboardPreferences.setOneHanded(this@AeroInputMethodService, 0)
                panel = Panel.NONE; rebuild()
            },
            "Phải" to {
                KeyboardPreferences.setOneHanded(this@AeroInputMethodService, 2)
                panel = Panel.NONE; rebuild()
            }
        ))

        wrap.addView(TextView(this).apply {
            text = "Giao diện"
            setTextColor(textSecondary)
            textSize = 12f
            setPadding(0, dp(8f), 0, dp(4f))
        })
        row(listOf(
            "Tối" to {
                KeyboardPreferences.setTheme(this@AeroInputMethodService, "dark")
                loadTheme(); panel = Panel.NONE; rebuild()
            },
            "Sáng" to {
                KeyboardPreferences.setTheme(this@AeroInputMethodService, "light")
                loadTheme(); panel = Panel.NONE; rebuild()
            },
            "Auto" to {
                KeyboardPreferences.setTheme(this@AeroInputMethodService, "system")
                loadTheme(); panel = Panel.NONE; rebuild()
            }
        ))
        wrap.addView(TextView(this).apply {
            text = "Màu accent"
            setTextColor(textSecondary)
            textSize = 12f
            setPadding(0, dp(8f), 0, dp(4f))
        })
        row(listOf(
            "Xanh" to {
                KeyboardPreferences.setAccent(this@AeroInputMethodService, "blue")
                loadTheme(); panel = Panel.NONE; rebuild()
            },
            "Lá" to {
                KeyboardPreferences.setAccent(this@AeroInputMethodService, "green")
                loadTheme(); panel = Panel.NONE; rebuild()
            },
            "Cam" to {
                KeyboardPreferences.setAccent(this@AeroInputMethodService, "orange")
                loadTheme(); panel = Panel.NONE; rebuild()
            },
            "Tím" to {
                KeyboardPreferences.setAccent(this@AeroInputMethodService, "purple")
                loadTheme(); panel = Panel.NONE; rebuild()
            }
        ))
        wrap.addView(TextView(this).apply {
            text = "Nhanh"
            setTextColor(textSecondary)
            textSize = 12f
            setPadding(0, dp(8f), 0, dp(4f))
        })
        row(listOf(
            if (KeyboardPreferences.hideToolbar(this@AeroInputMethodService)) "Hiện bar" to {
                KeyboardPreferences.setHideToolbar(this@AeroInputMethodService, false)
                panel = Panel.NONE; rebuild()
            } else "Ẩn bar" to {
                KeyboardPreferences.setHideToolbar(this@AeroInputMethodService, true)
                panel = Panel.NONE; rebuild()
            },
            if (KeyboardPreferences.incognito(this@AeroInputMethodService)) "Incog tắt" to {
                KeyboardPreferences.setIncognito(this@AeroInputMethodService, false)
                panel = Panel.NONE; rebuild()
            } else "Incog bật" to {
                KeyboardPreferences.setIncognito(this@AeroInputMethodService, true)
                panel = Panel.NONE; rebuild()
            },
            if (KeyboardPreferences.keyBorder(this@AeroInputMethodService)) "Bỏ viền" to {
                KeyboardPreferences.setKeyBorder(this@AeroInputMethodService, false)
                panel = Panel.NONE; rebuild()
            } else "Viền phím" to {
                KeyboardPreferences.setKeyBorder(this@AeroInputMethodService, true)
                panel = Panel.NONE; rebuild()
            }
        ))

        wrap.addView(actionBarButton("Đóng") {
            panel = Panel.NONE
            rebuild()
        })
        return wrap
    }

    private fun sendDpad(code: Int) {
        currentInputConnection?.sendKeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, code)
        )
        currentInputConnection?.sendKeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, code)
        )
    }

    private fun actionBarButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            background = makeKeyBackground(keyBgSpecial)
            setOnClickListener { feedback(this); action() }
        }
    }

    private fun addTopNumberRow(root: LinearLayout) {
        val line = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }
        val h = (keyHeight() * 0.88f).toInt().coerceAtLeast(dp(48f))
        "1234567890".forEach { ch ->
            line.addView(
                key(ch.toString()) { currentInputConnection?.commitText(ch.toString(), 1) },
                LinearLayout.LayoutParams(0, h, 1f).apply {
                    setMargins(hM(), vM(), hM(), vM())
                }
            )
        }
        root.addView(line)
    }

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
                    letterKey(label),
                    LinearLayout.LayoutParams(0, keyHeight(), 1f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            if (index == 2) {
                line.addView(
                    deleteKey(),
                    LinearLayout.LayoutParams(0, keyHeight(), 1.35f).apply {
                        setMargins(hM(), vM(), hM(), vM())
                    }
                )
            }
            root.addView(line)
        }
    }

    private fun afterCommitLetter() {
        if (shiftOnce && !shiftLocked) {
            shiftOnce = false
            rebuild()
        }
    }

    private fun commitWithUndo(text: String) {
        val ic = currentInputConnection ?: return
        undoBuffer = text
        ic.commitText(text, 1)
    }

    private fun undoLast() {
        val ic = currentInputConnection ?: return
        val buf = undoBuffer
        if (buf != null && buf.isNotEmpty()) {
            ic.deleteSurroundingText(buf.length, 0)
            undoBuffer = null
        } else {
            // fallback: delete one char
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun deleteWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        // skip trailing spaces
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val del = before.length - (i + 1)
        if (del > 0) ic.deleteSurroundingText(del, 0)
    }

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
        val mapped = telexCombine(before[0], tone)
        if (mapped != null) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(mapped.toString(), 1)
        } else {
            ic.commitText(label, 1)
        }
    }

    private fun telexCombine(base: Char, tone: String): Char? {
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
                    deleteKey(),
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
                    deleteKey(),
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

        // Space with swipe-to-move-cursor + double-space period
        bottom.addView(
            spaceKey(),
            LinearLayout.LayoutParams(0, keyHeight(), 4.2f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )

        bottom.addView(
            key(".") {
                currentInputConnection?.commitText(".", 1)
                if (KeyboardPreferences.autoCapital(this@AeroInputMethodService)) {
                    shiftOnce = true
                    rebuild()
                }
            },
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
                if (KeyboardPreferences.autoCapital(this@AeroInputMethodService)) {
                    shiftOnce = true
                    rebuild()
                }
            },
            LinearLayout.LayoutParams(0, keyHeight(), 1.3f).apply {
                setMargins(hM(), vM(), hM(), vM())
            }
        )
        return bottom
    }

    private fun spaceKey(): Button {
        val spaceLabel = if (language == "vi") "Tiếng Việt" else "English"
        return Button(this).apply {
            text = spaceLabel
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            minHeight = keyHeight()
            minimumHeight = keyHeight()
            background = makeKeyBackground(keyBgAccent)
            stateListAnimator = null
            elevation = 0f

            var downX = 0f
            var moved = false
            var longLang = false
            val longRun = Runnable {
                longLang = true
                language = if (language == "vi") "en" else "vi"
                KeyboardPreferences.setLanguage(this@AeroInputMethodService, language)
                Toast.makeText(
                    this@AeroInputMethodService,
                    if (language == "vi") "Tiếng Việt" else "English",
                    Toast.LENGTH_SHORT
                ).show()
                rebuild()
            }
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = e.rawX
                        moved = false
                        longLang = false
                        handler.postDelayed(longRun, 450)
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (KeyboardPreferences.spaceSwipeCursor(this@AeroInputMethodService)) {
                            val dx = e.rawX - downX
                            if (kotlin.math.abs(dx) > dp(18f)) {
                                moved = true
                                handler.removeCallbacks(longRun)
                                if (dx > 0) sendDpad(android.view.KeyEvent.KEYCODE_DPAD_RIGHT)
                                else sendDpad(android.view.KeyEvent.KEYCODE_DPAD_LEFT)
                                downX = e.rawX
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        handler.removeCallbacks(longRun)
                        if (!moved && !longLang && e.action == MotionEvent.ACTION_UP) {
                            feedback(v)
                            onSpaceTap()
                        }
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun onSpaceTap() {
        val now = System.currentTimeMillis()
        val ic = currentInputConnection ?: return
        if (KeyboardPreferences.doubleSpacePeriod(this) && now - lastSpaceTime < 350) {
            // replace previous space with ". "
            ic.deleteSurroundingText(1, 0)
            ic.commitText(". ", 1)
            lastSpaceTime = 0
            if (KeyboardPreferences.autoCapital(this)) {
                shiftOnce = true
                rebuild()
            }
        } else {
            ic.commitText(" ", 1)
            lastSpaceTime = now
        }
    }

    private fun letterKey(label: String): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTextColor(textPrimary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            minHeight = keyHeight()
            minimumHeight = keyHeight()
            includeFontPadding = false
            background = makeKeyBackground(keyBg)
            stateListAnimator = null
            elevation = 0f
            isLongClickable = true

            var longTriggered = false
            val longRun = Runnable {
                if (longPressMap.containsKey(label)) {
                    longTriggered = true
                    dismissPreview()
                    showLongPressPicker(this, label)
                }
            }
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        longTriggered = false
                        showPreview(v, label)
                        handler.postDelayed(longRun, 400)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        handler.removeCallbacks(longRun)
                        dismissPreview()
                        if (!longTriggered && e.action == MotionEvent.ACTION_UP) {
                            feedback(v)
                            commitChar(label)
                            afterCommitLetter()
                        }
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun deleteKey(): Button {
        return Button(this).apply {
            text = "⌫"
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            minHeight = keyHeight()
            minimumHeight = keyHeight()
            background = makeKeyBackground(keyBgSpecial)
            stateListAnimator = null
            elevation = 0f
            var wordDelete = false
            val wordRun = Runnable {
                wordDelete = true
                stopDeleteRepeat()
                deleteWord()
            }
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        feedback(v)
                        wordDelete = false
                        currentInputConnection?.deleteSurroundingText(1, 0)
                        startDeleteRepeat()
                        // giữ lâu hơn một chút → xóa cả từ
                        handler.postDelayed(wordRun, 600)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        handler.removeCallbacks(wordRun)
                        stopDeleteRepeat()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun key(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTextColor(textPrimary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            minHeight = keyHeight()
            minimumHeight = keyHeight()
            includeFontPadding = false
            background = makeKeyBackground(keyBg)
            stateListAnimator = null
            elevation = 0f
            setOnTouchListener { v, e ->
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        showPreview(v, label)
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        dismissPreview()
                        feedback(v)
                        action()
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        dismissPreview()
                        true
                    }
                    else -> false
                }
            }
        }
    }

    private fun specialKey(label: String, bg: Int, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(if (bg == enterColor) Color.WHITE else textSecondary)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(2f), dp(2f), dp(2f), dp(2f))
            minHeight = keyHeight()
            minimumHeight = keyHeight()
            includeFontPadding = false
            background = makeKeyBackground(bg)
            stateListAnimator = null
            elevation = 0f
            setOnClickListener {
                feedback(this)
                action()
            }
        }
    }

    private fun makeKeyBackground(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(8f).toFloat()
            if (KeyboardPreferences.keyBorder(this@AeroInputMethodService)) {
                setStroke(dp(1f), 0x44FFFFFF)
            }
        }
    }

    private fun startVoiceInput() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(this, "Cần cấp quyền Micro trong Cài đặt ứng dụng", Toast.LENGTH_LONG).show()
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
            startActivity(intent)
            Toast.makeText(this, "Sau khi nhận dạng, chạm icon clipboard để dán", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Thiết bị không hỗ trợ nhận dạng giọng nói", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openTranslate() {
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
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(this, "Không mở được Google Dịch", Toast.LENGTH_SHORT).show()
        }
    }
}
