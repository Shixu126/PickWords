package com.shixu.pickwords.ui.screens.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shixu.pickwords.BuildConfig
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.ProjectLinkCard

@Composable
fun UpdateScreen(onBack: () -> Unit) {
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
                            "拾词 ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            "versionCode ${BuildConfig.VERSION_CODE}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "拾词完全离线，不会在后台联网检查更新。新版本会发布在 GitHub，请按需查看和下载。",
                            style = MaterialTheme.typography.bodyMedium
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
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("更新方式", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "在 GitHub 获取新版 APK 后覆盖安装即可，已有的词书、学习记录和「我的」资料会保留。",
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
                Text(
                    "当前版本以本页显示为准；新版本信息以 GitHub 项目页为准。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }
    }
}