# 拾词 PickWords 1.2.1 构建与验收信息

## 本次修复

版本：1.2.1（versionCode 8）

## 一、答题提示音

- 原因定位：原 SoundPool 使用 USAGE_ASSISTANCE_SONIFICATION 系统提示音通道，部分设备会将该通道静音；WAV 文件本身已验证为合法 PCM。
- 正确/错误音效改用 MediaPlayer 预加载，使用 USAGE_MEDIA + CONTENT_TYPE_MUSIC 媒体通道。
- 播放前停止/复位旧音频，保留一次性答题反馈 token，每题只响一次。
- MediaPlayer 创建失败时，回退到 SoundPool 媒体通道。
- 不申请音频或振动权限。
- 文件：AnswerSoundPlayer.kt、SessionScreen.kt。

## 二、学习总结图周期

- 仅近30天总结使用 12 周学习日历。
- 今天恢复「今天的小结」，近7天恢复「每日答题」柱状图。
- 未新增近3天周期（用户确认不需要）。
- 文件：SummaryImageViewModel.kt、SummaryImageGenerator.kt。

## 三、学习总结图视觉重设计

- 去掉大面积高饱和主色块，改为柔和背景与 surface 卡片，主色用于大数字、正确率环和细节。
- 头部使用应用图标、品牌文字、LEARNING SUMMARY 与日期。
- 主数据卡改为大数字 + 正确率环；指标区改为一张三列卡片，统一基线与分隔线。
- 内容区按周期显示学习日历或原图表；页脚保留品牌语与右下角头像昵称。
- 大数字与指标值自动缩放，避免溢出、偏移和裁切。
- 颜色全部取自当前主题 palette，兼容浅色/深色/Monet。
- 文件：SummaryImageGenerator.kt。
- 本地预览坐标检查：/tmp/summary-mock-baseline.png（开发阶段参考，不打包）。

## 四、内置词书入口

- 点击「导入词书」后，面板标题为「添加词书」。
- 初始页顶部直接显示「内置词书」区域，列出 8 本内置词书、分类、词数与添加按钮。
- 支持加载中、添加中、已添加、失败重试；默认不自动添加。
- 移除词书页原有的独立「内置词书」快捷入口和独立 Sheet。
- 文件：ImportSheet.kt、BooksScreen.kt、BuiltinBooksSheet.kt、BuiltinBooksViewModel.kt。

## 五、连续学习卡片宽度

- StreakCard 的 Surface 增加 fillMaxWidth，与「学习总结图」卡片等宽。
- 文件：StatsScreen.kt。

## 六、底部导航

- 移除标签页的 saveState/restoreState。
- 点击标签清除该标签内部层级，直接回到对应首页。
- 点击当前标签也重建该标签首页，不恢复上次内容。
- 保留页面内部返回与预测性返回。
- 文件：PickWordsApp.kt。

## 自动检查

- 单元测试：50 个，0 失败，0 错误，0 跳过
- 编译：BUILD SUCCESSFUL
- 包名 / versionCode 8 / versionName 1.2.1 / SDK 35 / arm64-v8a 正确
- 权限：无 INTERNET、存储、相机或振动权限
- APK Signature Scheme v2：Verifies
- APK 内置词书 assets 9 个文件、两段答题 WAV 均已打包
- Room schema 版本 3

## 正式产物

- 文件：app-release.apk
- 大小：4,353,064 bytes（约 4.15 MiB）
- SHA-256：dd8ec19e6ee8532abbe4b59e9a8c16c62545c6087acdb23f79a8fedf3709d2fd
- 签名证书：CN=SHIXU, OU=PickWords, O=SHIXU, L=Shanghai, C=CN
- 证书 SHA-256：7f81c4bdc1f1ccd6d63705614b6f0e66fcf2c19aaa200925393c6b6c2d3cecaf

## 验收说明

- 代码、资源、构建、自动测试和签名均已验证。
- 当前手机操控/ADB 未启用，无法自动实机试听音效或截取最终总结图；设备端听感、点击流程和视觉最终确认需用户装机完成。
- 旧版 1.2.0 及之前 APK 已作废。

下载位置：/sdcard/Download/DSH-Go/PickWords-v1.2.1-arm64.apk
