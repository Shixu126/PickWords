# 拾词 PickWords 1.2.3 构建与验收信息

## 版本

- versionCode：10
- versionName：1.2.3
- minSdk 26 / targetSdk 35 / compileSdk 35
- Release APK：arm64-v8a
- 签名：APK Signature Scheme v2
- 证书：CN=SHIXU, OU=PickWords, O=SHIXU, L=Shanghai, C=CN
- 证书 SHA-256：7f81c4bdc1f1ccd6d63705614b6f0e66fcf2c19aaa200925393c6b6c2d3cecaf

## 本次修改

### 1. 清理冗余离线文案

- 删除学习页两处“PickWords · 离线词汇”。
- 删除词书页标题下的“所有单词与学习记录都留在本机”。
- 删除学习总结图页脚中的“学习数据留在本机”。
- PageHeading 支持无副标题，不留下空白行。

### 2. 关于页品牌落款移到我的页面

- 从关于页移除“拾词 PickWords / Copyright © SHIXU / 以安静的方式，记住更多词。”整个组件。
- 将该组件放到「我的」页面最底部。
- 删除「我的」原来那句“拾词 PickWords · 版本 x.x.x · Copyright © SHIXU”。

### 3. 答错提示音

- 答错音原来的 196 / 146.8Hz 低频在手机扬声器上很容易听不到。
- 改为 440Hz → 349.23Hz 的下降音，并加入 1760Hz 短促起音和更高次谐波。
- WAV 峰值 0.95，RMS 明显高于旧版；仍通过 SoundPool 媒体通道播放。
- SoundPool 播放流创建失败时立即回退到 MediaPlayer。
- 答对提示音保持不变的有效结构，仅统一加入少量三次谐波。

### 4. 首页开始学习 / 开始复习

- 两块大卡片改为两张 118dp 高的紧凑卡片。
- 保持 primaryContainer / secondaryContainer 原配色。
- 位置移到「错词本 / 学习日历」下面。
- 整张卡片可点击，开始学习和开始复习在首屏直接可见，不需要滚动。
- 删除首页重复渲染的 TodayOverview。

### 5. 在线更新

- 1.2.3 会作为新的 GitHub Release 发布，1.2.2 的在线更新可发现并下载安装。
- 原有自动检查开关和手动检查逻辑不变。

## 自动检查

- JVM 单元测试：54 个，0 失败，0 跳过。
- R8 release 构建成功。
- APK 权限：INTERNET、REQUEST_INSTALL_PACKAGES。
- 不包含存储、相机、振动权限。
- 中考词典释义中“无”的数量：0。
- v2 签名验证通过。

## 正式产物

- 文件：app-release.apk
- 大小：4,388,100 bytes（约 4.18 MiB）
- SHA-256：57cb49507c29af6ed6499e0de5ee4292197ffea9cfe5eb33200873db38d4397a
- GitHub Release：https://github.com/Shixu126/PickWords/releases/tag/v1.2.3

## 验收说明

- 代码、资源、构建、自动测试、权限和签名均已验证。
- 答错音已改为手机扬声器更容易重放的中高频提示，并保留播放回退；实际听感仍需装机确认。
- 首页首屏布局和品牌落款位置已按代码顺序确认，最终视觉效果需装机查看。
