# 拾词 PickWords 1.2.2 构建与验收信息

## 版本

- versionCode：9
- versionName：1.2.2
- minSdk 26 / targetSdk 35 / compileSdk 35
- Release APK：arm64-v8a
- 签名：APK Signature Scheme v2
- 证书：CN=SHIXU, OU=PickWords, O=SHIXU, L=Shanghai, C=CN
- 证书 SHA-256：7f81c4bdc1f1ccd6d63705614b6f0e66fcf2c19aaa200925393c6b6c2d3cecaf

## 本次修复

### 1. 中考词书释义

- 中考 TSV 中共有 56 条释义完全等于“无”，全部为词组。
- 已人工校对全部 56 条中文释义，修正 TSV。
- scripts/build_builtin_books.py 增加同一份覆盖表，重新生成时强制套用并断言没有“无”。
- Room 升级到 version 4，新增 MIGRATION_3_4，对已导入中考词书的用户自动执行 UPDATE words 修复，不丢失学习进度。
- 新增 scripts/zhongkao_meaning_fixes.json 与 ZhongkaoMeaningFixes.kt 作为修复表。

### 2. 答题音效

- 正确音 WAV 峰值从 0.55 提升到 0.96；错误音从 0.38 提升到 0.90。
- 主播放器改为预加载 SoundPool，媒体通道，音量 1.0，双流并发，消除 MediaPlayer 启动延迟。
- 两段音频分别跟踪加载状态；未加载完成时暂存播放请求；SoundPool 创建/加载失败时回退到 MediaPlayer。
- 继续使用一次性答题反馈 token，每题只响一次。

### 3. 正确答题后的完全学会

- 正确答题反馈行新增 50dp“完全学会”按钮，和收藏按钮同尺寸，位于“下一题”左侧。
- SessionViewModel 允许在正确反馈后执行 markCurrentMastered；错误反馈仍禁用。
- 确认文案区分未答题和已答题：已答题时说明本次记录保留，仅移除本轮学习。

### 4. 提示不再遮挡按钮

- SessionBottomAction 上报实际高度。
- 根 Scaffold 在答题页给 SnackbarHost 增加“底栏高度 + 12dp”的偏移。
- 完全学会、收藏和其他答题页提示都显示在底部操作区上方。

### 5. GitHub 在线更新

- “我的 → 更新”新增“启动时自动检查更新”开关，默认关闭。
- 手动“检查更新”调用 GitHub Releases API：
  https://api.github.com/repos/Shixu126/PickWords/releases/latest
- 开启后每次启动检查；发现新版本用 Snackbar 提示，可进入更新页。
- 更新页显示最新版本、发布日期、更新说明和下载状态。
- 用户点击“下载并安装”后：
  - 通过 HTTPS 下载到应用私有 cache/updates。
  - 显示下载进度，支持取消和重试。
  - 校验包名、versionCode 和签名证书。
  - 校验通过后用 FileProvider 调起系统安装器。
  - 未授权安装未知应用时打开系统设置引导。
- 自动检查只发现版本，不自动下载；下载和安装由用户主动触发。
- 不申请存储权限，不上传学习数据，应用内不保存 GitHub token。

### 权限

- android.permission.INTERNET：仅用于可选的 GitHub 更新检查与 APK 下载。
- android.permission.REQUEST_INSTALL_PACKAGES：仅用于用户主动安装更新 APK。
- 不包含存储、相机、振动权限。

## 自动检查

- JVM 单元测试：54 个，0 失败，0 跳过。
- R8 release 构建成功。
- APK 内已包含中考词书资源、更新逻辑和两段答题 WAV。
- zhongkao.tsv 中释义为“无”的记录：0。
- Room schema 4 与 MIGRATION_3_4 已生成。
- APK v2 签名验证通过。
- 权限检查通过，仅 INTERNET + REQUEST_INSTALL_PACKAGES。

## 正式产物

- 文件：app-release.apk
- 大小：4,386,336 bytes（约 4.18 MiB）
- SHA-256：b4d3aa69bb6b107545064ae6d0099f557892dac15de76a3c9d17a6e55241be58
- GitHub Release：https://github.com/Shixu126/PickWords/releases/tag/v1.2.2

## 验收说明

- 代码、资源、数据库迁移、Gradle 构建、自动测试、权限和签名均已验证。
- 当前手机操控/ADB 未启用，无法自动实机试听音效、点按完整安装流程或截图；设备端最终听感、界面层叠和系统安装器流程需用户安装后确认。
- 更新功能需要 GitHub Release v1.2.2 及后续版本；当前应用版本为 1.2.2，检查 v1.2.2 会显示已是最新。
