<p align="center">
  <img src="artwork/icon-transparent-preview.png" width="112" alt="拾词 PickWords 图标" />
</p>

<h1 align="center">拾词 PickWords</h1>

<p align="center"><strong>把遇见过的词，慢慢拾起来。</strong></p>

<p align="center">
  一款本地优先的 Android 单词学习应用。<br />
  没有账号，没有广告；学习数据只留在你的设备上，更新检查仅在开启时访问 GitHub。
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.0.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Compose Material 3" />
  <img src="https://img.shields.io/badge/Local--first-2E7D5B" alt="Local-first" />
  <img src="https://img.shields.io/badge/version-1.2.3-2E7D5B" alt="version 1.2.3" />
</p>

<p align="center">
  <a href="../../releases/latest"><strong>下载 APK</strong></a>
  ·
  <a href="#构建">从源码构建</a>
  ·
  <a href="#导入格式">导入词书</a>
</p>

> 拾词没有服务器。它把学习记录留在本机，也把数据的选择权留给你。

An offline-first Android vocabulary trainer built with Kotlin, Jetpack Compose, Material 3, Room and DataStore.

## 为什么是拾词

- **本地优先**：词书、答题记录、头像和备份默认全部留在本机，没有账号体系、云同步、广告或统计 SDK。只有开启自动检查更新或手动检查时，才通过 HTTPS 访问 GitHub 的公开版本信息；不会上传学习数据。
- **可控更新**：默认不联网检查；开启后可在应用内下载签名 APK，校验包名、版本和签名后交给系统安装器。
- **自己的数据**：完整备份可以导出到任意位置，也可以随时恢复。卸载前导出一次，数据就能带走。
- **清晰的节奏**：新词与复习额度分开计算，答错的词进入复习队列；不是无限刷词，而是每天只学该学的量。
- **真实统计**：趋势图、热力图、日历和总结图都来自 Room 中的实际答题记录，不使用演示数据。
- **克制的设计**：Material 3、动态取色、四套莫奈配色和响应式过渡，重点始终是单词本身。

## 功能

### 学习与复习

- 新词学习、旧词复习、错词本三条路径独立工作
- 每日新词 / 复习额度可分别设置
- 答错 10 分钟后再复习；连续答对后按 10 分钟、1 天、2 天、3 天递增
- 答题即时反馈，选对 / 选错有区分明显的媒体提示音与系统触感
- 左下角星星可把当前单词加入「我的重点词书」
- 答题页支持跳过，也可二次确认后把当前单词标记为「完全学会」
- 横竖屏切换保留当前题目与选项状态
- 选项数量支持 3–4 个

### 词书与导入

- 创建、重命名、编辑和删除词书
- 单词详情、学习时间线、手动加入复习、取消完全学会
- 支持 **CSV、JSON、TXT** 导入，导入前展示解析预览
- 点击「导入词书」后可在「添加词书」面板选择内置中考、高考、四级、六级、考研、托福、SAT 词书与现代英汉词典，默认不添加
- 兼容常见词典字段：`word` / `term`，`meaning_simple` / `meaning`，`pos` / `tags` 等
- 单本词书或全部词书导出
- 仓库内包含 2,820 词的中考词库回归样本

### 学情回顾

- 今日学习概览、连续学习天数、7 / 30 天趋势
- 12 周学习热力图、词书进度、错词 TOP 10
- 学习日历：每天的学习详情和单词列表
- 生成 **今天 / 近 7 天 / 近 30 天** 学习总结图；近30天使用真实学习日历，今天与近7天保留每日答题图
- 总结图右下角显示头像和昵称，可保存或分享

### 我的与个性化

- 「我的」页：圆形头像、昵称、设置、关于与「更新」入口
- 「我的重点词书」：跨词书查看、搜索和移出收藏
- 项目地址页可查看、复制或在浏览器打开 GitHub 项目位置
- 头像支持相册照片，或使用字母头像颜色
- 浅色 / 深色 / 跟随系统
- Android 12+ 动态取色
- 四套莫奈取色：**睡莲、鸢尾、罂粟、干草堆**
- 首次使用引导：功能介绍 → 头像昵称 → 用户协议；未同意协议不会进入应用

### 数据安全

- 完整 JSON 备份包含词书、单词、答题记录、重点词书、设置、昵称、头像和取色方案
- 恢复前校验数据版本和关联关系，避免把损坏备份写进数据库
- 清空学习记录、重置学习进度均有明确确认
- 使用 SAF 选择导入 / 导出位置，不申请存储权限
- 所有数据保存在应用私有目录中

## 技术栈

| 层次 | 实现 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose、Material 3、Navigation Compose |
| 状态 | ViewModel、StateFlow、Coroutines |
| 数据库 | Room 2.6.1（KSP、外键、索引、事务、Schema 导出） |
| 偏好设置 | DataStore Preferences |
| 序列化 | kotlinx.serialization |
| 文件 | Storage Access Framework、FileProvider |
| 依赖注入 | 手写 `AppContainer` |
| 构建 | AGP 8.7.3、Gradle 8.11.1、R8、资源压缩 |

```
Compose UI
    ↓
ViewModel + StateFlow
    ↓
Repository
    ↓
Room / DataStore / SAF
```

项目刻意保持轻量：没有 Hilt，没有网络库，没有广告或分析 SDK。

## 构建

### 环境

- JDK 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Python 3 + Pillow（仅在重新生成图标时需要）

### 配置 SDK

在项目根目录创建 `local.properties`：

```properties
sdk.dir=/path/to/Android/Sdk
```

### 测试并构建

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleRelease
```

Release 构建会启用 R8、资源压缩，并输出 arm64-v8a APK：

```
app/build/outputs/apk/release/app-release.apk
```

发布签名从本地的 `keystore.properties` 读取，格式见 `keystore.properties.example`。签名文件和密码不会提交到仓库。

### 重新生成图标

```bash
python3 scripts/generate_icons.py
```

图标源文件为 `artwork/pickwords-app-icon.webp`。脚本会生成各密度的启动图标和自适应图标前景。

## 导入格式

<details>
<summary><strong>CSV</strong></summary>

```csv
term,meaning,phonetic,tags
apple,苹果,/ˈæpəl/,水果
abandon,放弃；抛弃,/əˈbændən/,四级
```

支持 UTF-8、UTF-8 BOM、引号字段、引号内逗号和换行、双引号转义。字段可以省略，但单词与释义必填。

</details>

<details>
<summary><strong>JSON</strong></summary>

```json
[
  {
    "word": "apple",
    "meaning_simple": "苹果",
    "phonetic": "/ˈæpəl/",
    "pos": "水果"
  }
]
```

支持的常见字段别名：

- 单词：`term` / `word` / `english` / `en`
- 释义：`meaning` / `meaning_simple` / `translation` / `chinese`
- 音标：`phonetic` / `ipa` / `pronunciation`
- 标签：`tags` / `tag` / `pos`

</details>

<details>
<summary><strong>TXT</strong></summary>

```text
apple = 苹果
apple | 苹果
apple    苹果
apple	苹果
```

自动识别失败时，可以在导入界面手动选择分隔符。

</details>

## 测试

当前仓库包含 **54 个 JVM 单元测试**，覆盖：

- 复习排序、完全学会排除、连续答对与间隔计算
- 每日新词 / 复习额度
- CSV 引号与 BOM、TXT 自动识别、JSON 字段兼容
- 导入去重与计数（不重复计算行数和错误数）
- 2,820 词中考词库全量回归
- 完整备份序列化、校验与恢复
- 统计准确率、连续学习、日历数据
- 学习总结周期
- GitHub Release 解析、版本比较与 APK 资源选择
- 中考释义修复表完整性
- 首次引导完成条件

运行：

```bash
./gradlew :app:testDebugUnitTest
```

测试报告位于 `app/build/reports/tests/testDebugUnitTest/index.html`。

## 目录结构

```text
app/src/main/java/com/shixu/pickwords/
  data/          Room、设置、导入、备份、更新检查、Repository
  domain/        复习算法、每日额度、统计计算
  model/         数据模型与 UI 状态
  ui/            Compose 主题、组件、页面、ViewModel
  di/            手写依赖注入
app/src/test/     JVM 单元测试与词库样本
app/schemas/      Room Schema
artwork/          图标原图与预览
scripts/          图标生成脚本
```

## 当前版本

- **1.2.3**（versionCode 10）
- minSdk 26 / targetSdk 35 / compileSdk 35
- Release APK 仅包含 arm64-v8a
- 权限仅包含 INTERNET 与 REQUEST_INSTALL_PACKAGES，仅用于可选的 GitHub 更新检查和用户主动安装 APK；不申请存储、相机或振动权限
- APK 使用 v2 签名

[下载最新 APK](../../releases/latest)

## 反馈

如果发现问题，欢迎提交 Issue；如果拾词对你有帮助，也欢迎点一个 Star。

Copyright © 2026 SHIXU