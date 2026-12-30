package com.marginalreader.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class LineSpacingOption(val label: String, val multiplier: Float) {
    COMPACT("Compact", 0.88f),
    NORMAL("Normal", 1.0f),
    RELAXED("Relaxed", 1.18f),
}

/**
 * Persists reader typography settings (text scale and line spacing) in
 * SharedPreferences. Defaults match the v1.0.1 reading appearance identically.
 */
@Singleton
class ReadingPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _textScale = MutableStateFlow(readTextScale())
    val textScale: StateFlow<Float> = _textScale.asStateFlow()

    private val _lineSpacing = MutableStateFlow(readLineSpacing())
    val lineSpacing: StateFlow<LineSpacingOption> = _lineSpacing.asStateFlow()

    fun setTextScale(scale: Float) {
        val clamped = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        prefs.edit { putFloat(KEY_TEXT_SCALE, clamped) }
        _textScale.value = clamped
    }

    fun setLineSpacing(option: LineSpacingOption) {
        prefs.edit { putString(KEY_LINE_SPACING, option.name) }
        _lineSpacing.value = option
    }

    private fun readTextScale(): Float =
        prefs.getFloat(KEY_TEXT_SCALE, DEFAULT_SCALE).coerceIn(MIN_SCALE, MAX_SCALE)

    private fun readLineSpacing(): LineSpacingOption =
        prefs.getString(KEY_LINE_SPACING, null)
            ?.let { runCatching { LineSpacingOption.valueOf(it) }.getOrNull() }
            ?: LineSpacingOption.NORMAL

    companion object {
        const val MIN_SCALE = 0.85f
        const val MAX_SCALE = 1.50f
        const val DEFAULT_SCALE = 1.0f

        private const val KEY_TEXT_SCALE = "reader_text_scale"
        private const val KEY_LINE_SPACING = "reader_line_spacing"
    }
}
