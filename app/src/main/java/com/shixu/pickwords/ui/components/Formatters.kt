package com.shixu.pickwords.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus
import java.util.Locale

fun WordStatus.label(): String = when (this) {
    WordStatus.NEW -> "未学习"
    WordStatus.LEARNING -> "学习中"
    WordStatus.REVIEW -> "待复习"
    WordStatus.MASTERED -> "完全学会"
}

fun AnswerMode.label(): String = when (this) {
    AnswerMode.LEARN -> "学习"
    AnswerMode.REVIEW -> "复习"
}

fun formatPercent(value: Float): String =
    "${(value * 100f).toInt().coerceIn(0, 100)}%"

fun formatAccuracy(correct: Int, answered: Int): String =
    if (answered <= 0) "—" else formatPercent(correct.toFloat() / answered.toFloat())

fun splitTags(tags: String): List<String> =
    tags.split(',', '，', ';', '；', '|')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

@Composable
fun WordStatus.containerColor(): Color = when (this) {
    WordStatus.NEW -> MaterialTheme.colorScheme.surfaceContainerHigh
    WordStatus.LEARNING -> MaterialTheme.colorScheme.tertiaryContainer
    WordStatus.REVIEW -> MaterialTheme.colorScheme.secondaryContainer
    WordStatus.MASTERED -> MaterialTheme.colorScheme.primaryContainer
}

@Composable
fun WordStatus.contentColor(): Color = when (this) {
    WordStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
    WordStatus.LEARNING -> MaterialTheme.colorScheme.onTertiaryContainer
    WordStatus.REVIEW -> MaterialTheme.colorScheme.onSecondaryContainer
    WordStatus.MASTERED -> MaterialTheme.colorScheme.onPrimaryContainer
}

fun String.initialLetter(): String = trim().take(1).uppercase(Locale.ROOT)