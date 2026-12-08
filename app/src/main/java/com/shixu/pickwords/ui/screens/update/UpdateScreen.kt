package com.shixu.pickwords.ui.screens.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shixu.pickwords.data.update.ApkInstaller
import com.shixu.pickwords.data.update.UpdateCheckResult
import com.shixu.pickwords.data.update.UpdateDownloadState
import com.shixu.pickwords.data.update.UpdateRelease
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.ProjectLinkCard
import java.io.File

@Composable
fun UpdateScreen(viewModel: UpdateViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var lastInstallFile by remember { mutableStateOf<File?>(null) }
    var permissionMissing by remember { mutableStateOf(false) }

    val ready = state.download as? UpdateDownloadState.Ready
    LaunchedEffect(ready?.file) {
        val file = ready?.file ?: return@LaunchedEffect
        if (lastInstallFile == file) return@LaunchedEffect
        lastInstallFile = file
        if (!ApkInstaller.canInstall(context)) {
            permissionMissing = true
            ApkInstaller.openInstallSettings(context)
        } else {
            permissionMissing = !ApkInstaller.install(context, file)
        }
    }
    LaunchedEffect(state.download is UpdateDownloadState.Downloading) {
        if (state.download is UpdateDownloadState.Downloading) permissionMissing = false
    }

    fun installReady() {
        val file = (state.download as? UpdateDownloadState.Ready)?.file ?: return
        if (!ApkInstaller.canInstall(context)) {
            permissionMissing = true
            ApkInstaller.openInstallSettings(context)
        } else {
            permissionMissing = !ApkInstaller.install(context, file)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("更新", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                        Text("当前版本", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "拾词 " + state.currentVersion,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            "学习数据留在本机；更新检查只读取 GitHub 公开版本信息。",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("启动时自动检查更新", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "开启后每次启动通过 GitHub 检查一次；默认关闭。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.autoCheckEnabled,
                                onCheckedChange = viewModel::setAutoUpdateCheck
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = viewModel::checkNow,
                            enabled = !state.checking &&
                                state.download !is UpdateDownloadState.Downloading &&
                                state.download !is UpdateDownloadState.Verifying,
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large
                        ) {
                            if (state.checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("正在检查…")
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("检查更新")
                            }
                        }
                    }
                }
            }
            item {
                UpdateResultCard(
                    state = state,
                    permissionMissing = permissionMissing,
                    onDownload = viewModel::downloadAndInstall,
                    onCancelDownload = viewModel::clearDownload,
                    onInstall = { installReady() },
                    onOpenRelease = { release ->
                        release.apkUrl?.let(uriHandler::openUri) ?: uriHandler.openUri(release.releaseUrl)
                    }
                )
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("更新方式", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "下载的是签名 APK，拾词会校验包名、版本号和签名后再交给系统安装器。已有词书、学习记录和「我的」资料会保留。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "升级前建议在「设置 → 数据管理」导出一次完整备份。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                ProjectLinkCard(
                    description = "可在 GitHub 查看项目源码、更新记录和版本信息。"
                )
            }
            item {
                Text(
                    "更新检查不会上传学习数据；APK 只会从 GitHub Release 下载。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun UpdateResultCard(
    state: UpdateUiState,
    permissionMissing: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenRelease: (UpdateRelease) -> Unit
) {
    val result = state.result
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            when {
                state.checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("正在向 GitHub 查询最新版本…", style = MaterialTheme.typography.bodyMedium)
                }
                result == null -> Text(
                    "还没有检查结果。点击上方「检查更新」即可查询最新版本。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                result is UpdateCheckResult.UpToDate -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("已经是最新版本", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "当前版本 " + result.currentVersion,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                result is UpdateCheckResult.Failure -> Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        result.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                result is UpdateCheckResult.Available -> AvailableContent(
                    release = result.release,
                    download = state.download,
                    permissionMissing = permissionMissing,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onInstall = onInstall,
                    onOpenRelease = { onOpenRelease(result.release) }
                )
            }
        }
    }
}

@Composable
private fun AvailableContent(
    release: UpdateRelease,
    download: UpdateDownloadState,
    permissionMissing: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenRelease: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Rounded.SystemUpdate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text("发现新版本 " + release.versionName, style = MaterialTheme.typography.titleMedium)
            if (release.publishedAt.isNotBlank()) {
                Text(
                    "发布于 " + release.publishedAt.take(10).replace("-", "."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (release.notes.isNotBlank()) {
        Spacer(Modifier.height(12.dp))
        Text(
            release.notes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(16.dp))
    if (release.apkUrl.isNullOrBlank()) {
        OutlinedButton(onClick = onOpenRelease, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("前往 GitHub 下载")
        }
        return
    }
    when (download) {
        UpdateDownloadState.Idle -> Button(
            onClick = onDownload,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("下载并安装")
        }
        is UpdateDownloadState.Downloading -> {
            val total = download.total
            val fraction = if (total > 0) download.downloaded.toFloat() / total.toFloat() else null
            if (fraction != null) {
                LinearProgressIndicator(
                    progress = { fraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "下载中 " + formatBytes(download.downloaded) +
                    if (total > 0) " / " + formatBytes(total) else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onCancelDownload, modifier = Modifier.fillMaxWidth()) {
                Text("取消下载")
            }
        }
        UpdateDownloadState.Verifying -> Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(10.dp))
            Text("正在校验安装包签名…", style = MaterialTheme.typography.bodyMedium)
        }
        is UpdateDownloadState.Ready -> Column {
            Text(
                "安装包已下载并通过签名校验。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (permissionMissing) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "请先在系统设置中允许拾词安装未知应用，然后点击「安装更新」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onInstall,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("安装更新")
            }
        }
        is UpdateDownloadState.Failed -> Column {
            Text(
                download.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onDownload,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("重试下载")
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Spacer(Modifier.height(10.dp))
    OutlinedButton(onClick = onOpenRelease, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.OpenInNew, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("在 GitHub 查看发布页")
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return bytes.toString() + " B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    return String.format("%.1f MB", kb / 1024.0)
}