package com.shixu.pickwords.ui.screens.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.BuildConfig
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.ColorStyle
import com.shixu.pickwords.model.ThemeMode
import com.shixu.pickwords.ui.appViewModel
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.LocalAppSnackbar
import com.shixu.pickwords.ui.theme.colorSchemeFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsHomeRoute(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenLearning: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenData: () -> Unit
) {
    val viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SettingsEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("设置", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "把拾词调整成适合你的节奏。",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
            item { SettingsSectionTitle("偏好") }
            item {
                SettingsGroup {
                    SettingsNavRow(
                        icon = Icons.Rounded.School,
                        title = "学习设置",
                        subtitle = "每日新词、复习上限与答题选项",
                        onClick = onOpenLearning
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        icon = Icons.Rounded.ColorLens,
                        title = "外观与取色",
                        subtitle = "主题模式、动态取色与莫奈配色",
                        onClick = onOpenAppearance
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        icon = Icons.Rounded.Storage,
                        title = "数据管理",
                        subtitle = "完整备份、恢复与学习数据清理",
                        onClick = onOpenData
                    )
                }
            }
            item {
                Text(
                    "学习设置：${settings.dailyNewLimit} 个新词 / ${settings.dailyReviewLimit} 个复习 · ${settings.optionCount} 个选项",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun LearningSettingsRoute(
    container: AppContainer,
    onBack: () -> Unit
) {
    val viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var limitKind by remember { mutableStateOf<LimitKind?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("学习设置", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "每日新词与复习额度相互独立。修改后会立即生效。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp)
                )
            }
            item { SettingsSectionTitle("每日目标") }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Rounded.School,
                        title = "每日新词上限",
                        subtitle = "只统计当天首次学习的新词",
                        value = "${settings.dailyNewLimit} 个",
                        onClick = { limitKind = LimitKind.NEW }
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Refresh,
                        title = "每日复习上限",
                        subtitle = "只统计实际提交的复习答案，跳过不计入",
                        value = "${settings.dailyReviewLimit} 个",
                        onClick = { limitKind = LimitKind.REVIEW }
                    )
                }
            }
            item { SettingsSectionTitle("答题练习") }
            item {
                SettingsGroup {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(21.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text("答题选项数量", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "选项不足时减少数量，不使用虚构释义补足",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4).forEach { count ->
                                FilterChip(
                                    selected = settings.optionCount == count,
                                    onClick = { viewModel.setOptionCount(count) },
                                    label = { Text("$count 个选项") }
                                )
                            }
                        }
                    }
                }
            }
            item {
                Text(
                    "设为 0 可以暂停对应的学习安排；完全学会的单词不占用任何额度。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    }

    limitKind?.let { kind ->
        val initial = if (kind == LimitKind.NEW) settings.dailyNewLimit else settings.dailyReviewLimit
        LimitDialog(
            title = if (kind == LimitKind.NEW) "每日新词上限" else "每日复习上限",
            initial = initial,
            onDismiss = { limitKind = null },
            onConfirm = { value ->
                if (kind == LimitKind.NEW) viewModel.setDailyNewLimit(value)
                else viewModel.setDailyReviewLimit(value)
                limitKind = null
            }
        )
    }
}

@Composable
fun AppearanceSettingsRoute(
    container: AppContainer,
    onBack: () -> Unit
) {
    val viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it) }
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val darkPreview = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("外观与取色", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SettingsSectionTitle("主题") }
            item {
                SettingsGroup {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text("主题模式", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "支持浅色、深色和跟随系统",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        ThemeModeChips(settings.themeMode, viewModel::setThemeMode)
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                                onClick = { viewModel.setDynamicColor(!settings.dynamicColor) }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("动态取色", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    "从系统壁纸提取颜色，优先于莫奈配色"
                                } else {
                                    "需要 Android 12 及以上版本"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.dynamicColor,
                            onCheckedChange = viewModel::setDynamicColor,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        )
                    }
                }
            }
            item { SettingsSectionTitle("莫奈取色") }
            item {
                Text(
                    "从莫奈的画作里借几组颜色。选择任一搭配会关闭动态取色，让配色立即生效。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            item {
                SettingsGroup {
                    ColorStyle.entries.forEachIndexed { index, style ->
                        PaletteRow(
                            style = style,
                            selected = settings.colorStyle == style,
                            dark = darkPreview,
                            onClick = {
                                viewModel.setColorStyle(style)
                                if (settings.dynamicColor) viewModel.setDynamicColor(false)
                            }
                        )
                        if (index != ColorStyle.entries.lastIndex) SettingsDivider()
                    }
                }
            }
            item {
                Text(
                    "当前状态：${if (settings.dynamicColor) "动态取色" else settings.colorStyle.label} · ${if (darkPreview) "深色" else "浅色"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    }
}

@Composable
fun DataSettingsRoute(
    container: AppContainer,
    onBack: () -> Unit
) {
    val viewModel: SettingsViewModel = appViewModel { SettingsViewModel(it) }
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val snackbar = LocalAppSnackbar.current
    var showRestoreConfirm by rememberSaveable { mutableStateOf(false) }
    var showClearConfirm by rememberSaveable { mutableStateOf(false) }
    var showResetConfirm by rememberSaveable { mutableStateOf(false) }

    val backupCreator = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportBackup(uri) }
    val backupPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.restoreBackup(uri) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is SettingsEvent.Message) snackbar.showSnackbar(event.text)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("数据管理", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "拾词不上传任何学习数据。建议定期导出一份完整备份，包含词书、单词、答题记录、学习设置、昵称与头像。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(4.dp)
                )
            }
            if (busy) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "正在处理数据，请稍候…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { SettingsSectionTitle("备份与恢复") }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Rounded.FileDownload,
                        title = "导出完整备份",
                        subtitle = "JSON 格式，包含个人资料与全部学习数据",
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                            backupCreator.launch("拾词-完整备份-$stamp.json")
                        },
                        enabled = !busy
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.FileUpload,
                        title = "导入完整备份",
                        subtitle = "先校验格式与数据版本，失败不覆盖原数据",
                        onClick = { showRestoreConfirm = true },
                        enabled = !busy
                    )
                }
            }
            item { SettingsSectionTitle("清理") }
            item {
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "清空学习记录",
                        subtitle = "删除答题历史与统计，保留单词状态",
                        onClick = { showClearConfirm = true },
                        enabled = !busy,
                        destructive = true
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Refresh,
                        title = "重置学习进度",
                        subtitle = "所有单词恢复为未学习，并清除全部历史",
                        onClick = { showResetConfirm = true },
                        enabled = !busy,
                        destructive = true
                    )
                }
            }
        }
    }

    if (showRestoreConfirm) {
        SettingsConfirmDialog(
            title = "恢复完整备份？",
            message = "恢复会替换当前的全部词书、单词、答题记录、学习设置和个人资料。只有校验通过的备份才会写入；恢复失败不会覆盖原有数据。",
            confirmLabel = "选择备份文件",
            destructive = false,
            onConfirm = {
                showRestoreConfirm = false
                backupPicker.launch(arrayOf("*/*"))
            },
            onDismiss = { showRestoreConfirm = false }
        )
    }
    if (showClearConfirm) {
        SettingsConfirmDialog(
            title = "清空学习记录？",
            message = "将删除全部答题历史与每日统计，但保留词书、单词、昵称、头像和当前学习状态（包括已学会标记）。此操作无法撤销。",
            confirmLabel = "清空记录",
            onConfirm = {
                showClearConfirm = false
                viewModel.clearLearningRecords()
            },
            onDismiss = { showClearConfirm = false }
        )
    }
    if (showResetConfirm) {
        SettingsConfirmDialog(
            title = "重置学习进度？",
            message = "所有单词将恢复为未学习，错误次数、复习次数、复习时间和全部答题历史都会被清除。词书、单词、昵称与头像保留。此操作无法撤销。",
            confirmLabel = "重置进度",
            onConfirm = {
                showResetConfirm = false
                viewModel.resetLearningProgress()
            },
            onDismiss = { showResetConfirm = false }
        )
    }
}

private enum class LimitKind { NEW, REVIEW }

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 10.dp, bottom = 2.dp)
    )
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 52.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(9.dp).size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)?,
    enabled: Boolean = true,
    destructive: Boolean = false
) {
    val contentColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled && onClick != null, onClick = { onClick?.invoke() })
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(21.dp),
            tint = if (!enabled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            else if (destructive) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = contentColor)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeModeChips(current: ThemeMode, onTheme: (ThemeMode) -> Unit) {
    val options = listOf(
        ThemeMode.SYSTEM to "跟随系统",
        ThemeMode.LIGHT to "浅色",
        ThemeMode.DARK to "深色"
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (mode, label) ->
            FilterChip(
                selected = current == mode,
                onClick = { onTheme(mode) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun PaletteRow(
    style: ColorStyle,
    selected: Boolean,
    dark: Boolean,
    onClick: () -> Unit
) {
    val scheme = remember(style, dark) { colorSchemeFor(style, dark) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach { color ->
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = color
                ) {}
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(style.label, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                styleDescription(style),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "当前配色",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun styleDescription(style: ColorStyle): String = when (style) {
    ColorStyle.FOREST -> "深绿、陶土与纸感的拾词默认色"
    ColorStyle.MONET_WATER_LILIES -> "睡莲池的蓝绿与紫色光影"
    ColorStyle.MONET_IRIS -> "鸢尾花的紫灰与雾蓝"
    ColorStyle.MONET_POPPY -> "罂粟花的暖红与草木绿"
    ColorStyle.MONET_HAYSTACKS -> "干草堆的金黄与橄榄色"
}

@Composable
private fun LimitDialog(
    title: String,
    initial: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initial.toString()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    "每天最多学习/复习多少个单词。设置为 0 可以暂停当天的对应安排。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { value ->
                        if (value.length <= 3 && value.all { it.isDigit() }) {
                            text = value
                            error = null
                        }
                    },
                    label = { Text("数量（0–500）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = error != null
                )
                error?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val value = text.toIntOrNull()
                    if (value == null || value !in 0..500) {
                        error = "请输入 0 到 500 之间的整数"
                    } else {
                        onConfirm(value)
                    }
                }
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun SettingsConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    confirmLabel,
                    color = if (destructive) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}