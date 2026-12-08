package com.shixu.pickwords.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shixu.pickwords.BuildConfig
import com.shixu.pickwords.ui.components.AppTopBar
import com.shixu.pickwords.ui.components.BrandMark
import com.shixu.pickwords.ui.components.ProjectLinkCard
import com.shixu.pickwords.ui.components.SectionTitle
import com.shixu.pickwords.ui.components.TagPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        AppTopBar("关于拾词", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BrandMark(size = 76.dp)
                    Spacer(Modifier.height(16.dp))
                    Text("拾词", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "PickWords",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("软件简介", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "拾词是一款本地优先的 Android 单词学习应用。它把词书、新词学习、错词复习、学习日历和数据备份都留在你的设备上，不需要账号。只有开启自动检查或手动检查更新时，应用才会访问 GitHub。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.padding(7.dp).size(16.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "本地优先 · 学习数据不出设备",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            item {
                SectionTitle("更新日志")
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        ChangelogEntry(
                            version = "1.2.2",
                            date = "2026.12.08",
                            current = true,
                            changes = listOf(
                                "修复中考词书 56 条释义为「无」，并自动修复已导入数据",
                                "答题音效改为低延迟播放，提高音量，修复错误音偶发不响",
                                "正确答题后新增「完全学会」按钮，提示不再遮挡底部操作",
                                "更新页支持 GitHub 在线检查、应用内下载与签名校验安装",
                                "新增启动时自动检查更新开关，默认关闭",
                                "更新隐私与权限说明"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.2.1",
                            date = "2026.12.07",
                            current = false,
                            changes = listOf(
                                "修复答题提示音无声问题，正确与错误音效更稳定",
                                "学习总结图仅近30天使用学习日历，今天与近7天保留原图表",
                                "重新优化学习总结图的排版、字号与配色",
                                "内置词书移入「导入词书」后的添加词书面板",
                                "连续学习/历史最长卡片与学习总结图按钮等宽",
                                "点击底部标签始终回到对应页面首页"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.2.0",
                            date = "2026.12.07",
                            current = false,
                            changes = listOf(
                                "答题新增正确与错误提示音，和触感反馈同步触发",
                                "新增「我的重点词书」：答题页星星收藏，词书页查看",
                                "新增内置词书：中考、高考、四级、六级、考研、托福、SAT 与现代英汉词典",
                                "内置词书默认不添加，可在词书页手动选择",
                                "统一首页、关于页和学习总结图的应用图标",
                                "学习总结图使用学习日历，替换每日答题柱状图并优化排版",
                                "修复头像相机图标被圆形遮罩裁切的问题",
                                "移除设置页重复的「关于」入口，更新日志移到 GitHub 地址上方"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.1.3",
                            date = "2026.12.06",
                            current = false,
                            changes = listOf(
                                "「我的」新增「更新」入口，可查看当前版本与项目位置",
                                "「关于」新增 GitHub 项目地址，支持打开或复制链接"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.1.2",
                            date = "2026.12.06",
                            current = false,
                            changes = listOf(
                                "更新应用图标，采用全新的拾词标识",
                                "答题新增震动反馈：选对时轻快确认，选错时明确提示"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.1.1",
                            date = "2026.12.06",
                            current = false,
                            changes = listOf(
                                "页面导航改为 Material 3 水平滑动，移除普通返回淡化",
                                "启用 Android 13+ 预测性返回，保留其自身系统动画"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.1.0",
                            date = "2026.12.06",
                            current = false,
                            changes = listOf(
                                "首次使用增加功能介绍、圆形头像和昵称设置",
                                "新增用户协议，必须同意后才能进入应用",
                                "新增「我的」页面，可设置圆形头像和昵称",
                                "新增莫奈取色：睡莲、鸢尾、罂粟、干草堆",
                                "统计页支持生成今天 / 近 7 天 / 近 30 天学习总结图，可保存与分享",
                                "设置页改为设置首页 + 二级菜单",
                                "学习答题页可以直接把当前单词标记为完全学会",
                                "完整备份包含昵称与头像"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.0.1",
                            date = "2026.12.06",
                            current = false,
                            changes = listOf(
                                "修复导入预览行数重复计算",
                                "兼容 word、meaning_simple、pos 等常见词典 JSON 字段",
                                "附件 2820 词中考词库全量导入回归通过"
                            )
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        ChangelogEntry(
                            version = "1.0.0",
                            date = "2026.12.06",
                            current = false,
                            changes = listOf(
                                "拾词首个正式版本",
                                "离线学习、复习、错词本、学习日历与真实统计",
                                "CSV / JSON / TXT 导入与完整备份恢复",
                                "Material 3 浅色 / 深色 / 动态取色"
                            )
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
                        Text("技术架构", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "UI → ViewModel → Repository → Room / DataStore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Kotlin",
                                "Jetpack Compose",
                                "Material 3",
                                "Navigation Compose",
                                "Room",
                                "DataStore",
                                "Kotlin Serialization",
                                "SAF",
                                "StateFlow"
                            ).forEach { TagPill(it) }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "复习算法、导入解析和统计均在本机完成，统计结果来自 Room 中的真实答题记录。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("拾词 PickWords", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Copyright © SHIXU",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "以安静的方式，记住更多词。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            item {
                SectionTitle("项目地址")
            }
            item {
                ProjectLinkCard()
            }
        }
    }
}

@Composable
private fun ChangelogEntry(
    version: String,
    date: String,
    current: Boolean,
    changes: List<String>
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = if (current) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (current) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            ) {
                Text(
                    if (current) "当前 · v$version" else "v$version",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                date,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        changes.forEach { change ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    "·",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    change,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}