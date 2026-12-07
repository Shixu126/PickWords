package com.shixu.pickwords.model

import kotlinx.serialization.Serializable

@Serializable
enum class WordStatus {
    NEW,
    LEARNING,
    REVIEW,
    MASTERED
}

@Serializable
enum class AnswerMode {
    LEARN,
    REVIEW
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * App-owned palettes. Dynamic color stays available on Android 12+, while
 * these palettes provide deliberate Monet-inspired combinations for everyone.
 */
enum class ColorStyle(val label: String) {
    FOREST("拾词青"),
    MONET_WATER_LILIES("莫奈 · 睡莲"),
    MONET_IRIS("莫奈 · 鸢尾"),
    MONET_POPPY("莫奈 · 罂粟"),
    MONET_HAYSTACKS("莫奈 · 干草堆")
}

/**
 * User-visible settings persisted in DataStore. Defaults are intentionally
 * duplicated in SettingsRepository so a fresh install and a corrupted read
 * behave the same way.
 */
data class AppSettings(
    val dailyNewLimit: Int = 20,
    val dailyReviewLimit: Int = 20,
    val optionCount: Int = 4,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val colorStyle: ColorStyle = ColorStyle.FOREST,
    val currentBookId: Long? = null
)

data class DailyAggregate(
    val answered: Int = 0,
    val correct: Int = 0,
    val reviewed: Int = 0,
    val newLearned: Int = 0
) {
    val accuracy: Float
        get() = if (answered <= 0) 0f else correct.toFloat() / answered.toFloat()
}