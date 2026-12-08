package com.shixu.pickwords.ui.screens.session

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.EmptyReason
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.EmptyState
import com.shixu.pickwords.ui.components.LoadingState
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.components.formatPercent
import com.shixu.pickwords.di.AppContainer

@Composable
fun SessionRoute(
    container: AppContainer,
    mode: AnswerMode,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBooks: () -> Unit,
    onBottomActionHeightChange: (Int) -> Unit
) {
    val viewModel: SessionViewModel = appViewModel(key = mode.name) {
        SessionViewModel(it, mode)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    val context = LocalContext.current
    val hapticView = LocalView.current
    val soundPlayer = remember(context) { AnswerSoundPlayer(context) }
    var lastFeedbackToken by rememberSaveable { mutableStateOf<String?>(null) }

    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.release() }
    }

    LaunchedEffect(state.feedback, state.index, state.currentWord?.id) {
        val feedback = state.feedback ?: return@LaunchedEffect
        val wordId = state.currentWord?.id ?: return@LaunchedEffect
        val token = "${wordId}:${state.index}:${feedback.isCorrect}"
        if (lastFeedbackToken == token) return@LaunchedEffect
        lastFeedbackToken = token
        val haptic = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (feedback.isCorrect) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.REJECT
        } else {
            if (feedback.isCorrect) HapticFeedbackConstants.KEYBOARD_TAP
            else HapticFeedbackConstants.LONG_PRESS
        }
        hapticView.performHapticFeedback(haptic)
        soundPlayer.play(feedback.isCorrect)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SessionEvent.Message) snackbar.showSnackbar(event.text)
        }
    }
    SessionScreen(
        state = state,
        onBack = onBack,
        onSelect = viewModel::answer,
        onSkip = viewModel::skip,
        onNext = viewModel::next,
        onMarkMastered = viewModel::markCurrentMastered,
        onToggleFavorite = viewModel::toggleCurrentFavorite,
        onRetry = viewModel::loadSession,
        onOpenSettings = onOpenSettings,
        onOpenBooks = onOpenBooks,
        onBottomActionHeightChange = onBottomActionHeightChange
    )
}

@Composable
private fun SessionScreen(
    state: SessionUiState,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onMarkMastered: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBooks: () -> Unit,
    onBottomActionHeightChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        SessionHeader(state = state, onBack = onBack)
        when {
            state.loading -> LoadingState(
                message = if (state.mode == AnswerMode.LEARN) "正在准备新词…" else "正在整理待复习的词…",
                modifier = Modifier.weight(1f)
            )
            state.error != null && state.currentWord == null ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    EmptyState(
                        icon = Icons.Rounded.ErrorOutline,
                        title = "本轮无法开始",
                        description = state.error,
                        actionLabel = "重试",
                        onAction = onRetry
                    )
                    TextButton(onClick = onBack) { Text("返回学习主页") }
                }
            state.emptyReason != null -> EmptySession(
                state = state,
                onBack = onBack,
                onOpenSettings = onOpenSettings,
                onOpenBooks = onOpenBooks,
                retry = onRetry
            )
            state.completed -> CompletedSession(state = state, onBack = onBack)
            else -> ActiveQuestion(
                state = state,
                onSelect = onSelect,
                onSkip = onSkip,
                onNext = onNext,
                onMarkMastered = onMarkMastered,
                onToggleFavorite = onToggleFavorite,
                onBack = onBack,
                onBottomActionHeightChange = onBottomActionHeightChange
            )
        }
    }
}

@Composable
private fun SessionHeader(state: SessionUiState, onBack: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "退出学习")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    state.modeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.dailyLimit > 0) {
                    val prefix = if (state.mode == AnswerMode.LEARN) "今日新词" else "今日复习"
                    Text(
                        "$prefix ${state.dailyUsed} / ${state.dailyLimit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Text(
                if (state.total > 0) "${state.index + 1} / ${state.total}" else "",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(58.dp),
                textAlign = TextAlign.End
            )
        }
        if (state.total > 0) {
            val animatedProgress by animateFloatAsState(
                targetValue = state.progress,
                label = "sessionProgress"
            )
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {}
            )
        }
    }
}

@Composable
private fun ActiveQuestion(
    state: SessionUiState,
    onSelect: (String) -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onMarkMastered: () -> Unit,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit,
    onBottomActionHeightChange: (Int) -> Unit
) {
    val word = state.currentWord ?: return
    var showMasterConfirm by rememberSaveable { mutableStateOf(false) }
    val locked = state.submitting || state.markingMastered ||
        state.feedback != null || state.preparingOptions
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (state.isConsolidation) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Text(
                            "巩固复习",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else if (state.mode == AnswerMode.REVIEW && word.errorCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ) {
                        Text(
                            "历史错误 ${word.errorCount} 次",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = word.term,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onBackground,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Medium,
                fontSize = when {
                    word.term.length <= 8 -> 60.sp
                    word.term.length <= 12 -> 52.sp
                    word.term.length <= 18 -> 42.sp
                    word.term.length <= 26 -> 34.sp
                    else -> 28.sp
                },
                lineHeight = when {
                    word.term.length <= 8 -> 68.sp
                    word.term.length <= 12 -> 60.sp
                    word.term.length <= 18 -> 50.sp
                    else -> 38.sp
                },
                textAlign = TextAlign.Center
            )
            if (word.phonetic.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    word.phonetic,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                "请选择正确的中文释义",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            if (state.preparingOptions) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                }
            } else {
                state.options.forEachIndexed { index, option ->
                    OptionRow(
                        letter = ('A' + index).toString(),
                        text = option,
                        state = state,
                        enabled = !locked,
                        onClick = { onSelect(option) }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
            state.error?.let {
                InlineError(it)
                Spacer(Modifier.height(10.dp))
            }
            AnimatedVisibility(visible = state.feedback != null) {
                state.feedback?.let { FeedbackPanel(it) }
            }
            Spacer(Modifier.height(20.dp))
        }
        SessionBottomAction(
            state = state,
            onToggleFavorite = onToggleFavorite,
            onSkip = onSkip,
            onNext = onNext,
            onMarkRequested = { showMasterConfirm = true },
            onHeightChanged = onBottomActionHeightChange
        )
    }

    if (showMasterConfirm) {
        AlertDialog(
            onDismissRequest = { showMasterConfirm = false },
            title = { Text("标记为完全学会？") },
            text = {
                Text(
                    if (state.feedback != null) {
                        "「${word.term}」将退出学习与复习，并从本轮移除；本次答题记录会保留。之后可以在单词详情中取消完全学会。"
                    } else {
                        "「${word.term}」将退出学习与复习，立即从本轮移除，不会生成答题记录。之后可以在单词详情中取消完全学会。"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showMasterConfirm = false
                        onMarkMastered()
                    },
                    enabled = !state.markingMastered && !state.submitting
                ) { Text("标记为完全学会") }
            },
            dismissButton = {
                TextButton(onClick = { showMasterConfirm = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun OptionRow(
    letter: String,
    text: String,
    state: SessionUiState,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val feedback = state.feedback
    val selected = state.selectedOption == text
    val isCorrectAnswer = feedback != null && text == feedback.correctMeaning
    val isWrongSelection = feedback != null && selected && !feedback.isCorrect
    val container by animateColorAsState(
        targetValue = when {
            isCorrectAnswer -> MaterialTheme.colorScheme.primaryContainer
            isWrongSelection -> MaterialTheme.colorScheme.errorContainer
            selected -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "optionBackground"
    )
    val borderColor = when {
        isCorrectAnswer -> MaterialTheme.colorScheme.primary
        isWrongSelection -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }
    val contentColor = when {
        isCorrectAnswer -> MaterialTheme.colorScheme.onPrimaryContainer
        isWrongSelection -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(enabled = enabled, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isCorrectAnswer) MaterialTheme.colorScheme.primary
                else if (isWrongSelection) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = if (isCorrectAnswer) MaterialTheme.colorScheme.onPrimary
                else if (isWrongSelection) MaterialTheme.colorScheme.onError
                else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Box(
                    modifier = Modifier.size(30.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(letter, style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            if (feedback != null) {
                when {
                    isCorrectAnswer -> Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "正确答案",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    isWrongSelection -> Icon(
                        Icons.Rounded.Close,
                        contentDescription = "你的错误选择",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackPanel(feedback: SessionFeedback) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (feedback.isCorrect) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.errorContainer,
        contentColor = if (feedback.isCorrect) MaterialTheme.colorScheme.onPrimaryContainer
        else MaterialTheme.colorScheme.onErrorContainer
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (feedback.isCorrect) Icons.Rounded.CheckCircle
                else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    if (feedback.isCorrect) "回答正确" else "回答错误",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "正确答案：${feedback.correctMeaning}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (feedback.isCorrect) {
                        if (feedback.newStatus == com.shixu.pickwords.model.WordStatus.LEARNING) {
                            "这个词已进入学习巩固阶段。"
                        } else {
                            "已记录这次回答，学习状态已更新。"
                        }
                    } else {
                        "已加入复习，并累计错误 ${feedback.errorCount} 次。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = (if (feedback.isCorrect) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onErrorContainer).copy(alpha = 0.78f)
                )
            }
        }
    }
}

@Composable
private fun SessionBottomAction(
    state: SessionUiState,
    onToggleFavorite: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    onMarkRequested: () -> Unit,
    onHeightChanged: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.onSizeChanged { onHeightChanged(it.height) },
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            if (state.feedback == null) {
                Text(
                    "点左侧星星收藏重点词；跳过不计入正确率",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FavoriteStarButton(
                        isFavorite = state.isFavorite,
                        busy = state.favoriteBusy,
                        enabled = state.currentWord != null && !state.markingMastered,
                        onClick = onToggleFavorite
                    )
                    OutlinedButton(
                        onClick = onMarkRequested,
                        enabled = !state.submitting && !state.markingMastered &&
                            !state.preparingOptions && state.currentWord != null,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("完全学会", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSkip,
                        enabled = !state.submitting && !state.markingMastered &&
                            !state.preparingOptions && state.currentWord != null,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 11.dp)
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("跳过", maxLines = 1)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FavoriteStarButton(
                        isFavorite = state.isFavorite,
                        busy = state.favoriteBusy,
                        enabled = state.currentWord != null && !state.markingMastered,
                        onClick = onToggleFavorite
                    )
                    if (state.feedback?.isCorrect == true) {
                        MasteredStarButton(
                            busy = state.markingMastered,
                            enabled = state.currentWord != null && !state.submitting &&
                                !state.preparingOptions,
                            onClick = onMarkRequested
                        )
                    }
                    Button(
                        onClick = onNext,
                        enabled = !state.submitting,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        Text(if (state.isLastQuestion) "查看本轮结果" else "下一题")
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteredStarButton(
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled && !busy, onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    Icons.Rounded.School,
                    contentDescription = "完全学会",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FavoriteStarButton(
    isFavorite: Boolean,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled && !busy, onClick = onClick),
        shape = CircleShape,
        color = if (isFavorite) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (isFavorite) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(19.dp),
                    strokeWidth = 2.dp,
                    color = if (isFavorite) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (isFavorite) "移出我的重点词书" else "加入我的重点词书",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun InlineError(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
private fun EmptySession(
    state: SessionUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBooks: () -> Unit,
    retry: () -> Unit
) {
    val (title, description, actionLabel, action) = when (state.emptyReason) {
        EmptyReason.NO_BOOK -> Quad(
            "还没有选择词书",
            "请先在词书页创建或导入一本词书，再开始学习。",
            "前往词书页",
            onOpenBooks
        )
        EmptyReason.NEW_LIMIT_REACHED -> Quad(
            "今日新词已完成",
            "每天的新词上限已经达到。你可以继续复习旧词，或在设置中调整每日新词上限。",
            "调整学习目标",
            onOpenSettings
        )
        EmptyReason.REVIEW_LIMIT_REACHED -> Quad(
            "今日复习已完成",
            "今天已经完成设定的复习量。可以明天再来，或在设置中调整每日复习上限。",
            "调整学习目标",
            onOpenSettings
        )
        EmptyReason.NO_WORDS -> Quad(
            if (state.mode == AnswerMode.LEARN) "这本词书暂时没有新词" else "当前没有待复习的词",
            if (state.mode == AnswerMode.LEARN) {
                "所有单词都已开始学习，或已标记为完全学会。可以先复习旧词，或导入更多单词。"
            } else {
                "继续保持。答错过的单词会在这里等待再次复习。"
            },
            "返回学习主页",
            onBack
        )
        EmptyReason.LOAD_FAILED, null -> Quad(
            "未能开始学习",
            state.error ?: "请稍后重试。",
            "重试",
            retry
        )
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyState(
            icon = Icons.Rounded.SkipNext,
            title = title,
            description = description,
            actionLabel = actionLabel,
            onAction = action
        )
        if (actionLabel != "返回学习主页") {
            TextButton(onClick = onBack) { Text("返回学习主页") }
        }
        if (state.bookName.isNotBlank()) {
            Text(
                "当前词书：${state.bookName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class Quad(val title: String, val description: String, val label: String, val action: () -> Unit)

@Composable
private fun CompletedSession(state: SessionUiState, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(44.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.padding(20.dp).size(38.dp)
            )
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (state.mode == AnswerMode.LEARN) "本轮学习完成" else "本轮复习完成",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "每一次认真作答，都会留下痕迹。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(28.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SummaryMetric("答对", "${state.correctCount}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    SummaryMetric("答错", "${state.wrongCount}", MaterialTheme.colorScheme.error, Modifier.weight(1f))
                    SummaryMetric("跳过", "${state.skippedCount}", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
                    SummaryMetric("正确率", formatPercent(state.accuracy), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        val processed = state.answeredCount + state.skippedCount + state.masteredCount
        if (processed > 0) {
            Text(
                "本轮共处理 $processed 个单词",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (state.masteredCount > 0) {
            Text(
                "其中 ${state.masteredCount} 个单词被标记为完全学会",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            Text("返回学习主页")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}