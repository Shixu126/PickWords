# 拾词 PickWords 1.1.3 构建与验收信息

## 本版更新

- 「我的」页新增「更新」入口，可查看当前版本与 GitHub 项目位置。
- 新增「更新」页面，展示当前版本、项目地址和更新方式。
- GitHub 项目地址支持在浏览器中打开，也可一键复制。
- 「关于」页新增「项目地址」卡片，展示同一个 GitHub 项目位置。
- 重新整理 1.1.2 更新日志，改成面向用户的版本说明。
- 版本更新为 1.1.3（versionCode 6）。

项目地址：

```
https://github.com/Shixu126/PickWords
```

## 更新日志文案

1.1.3：

- 「我的」新增「更新」入口，可查看当前版本与项目位置
- 「关于」新增 GitHub 项目地址，支持打开或复制链接

1.1.2（已在应用内重写，不再写成开发过程记录）：

- 更新应用图标，采用全新的拾词标识
- 答题新增震动反馈：选对时轻快确认，选错时明确提示

## 更新页说明

- 拾词没有 INTERNET 权限，不会自动联网检查或下载更新。
- 「在浏览器中打开」通过系统外部浏览器访问项目地址，不改变应用自身的离线权限。
- 无法打开浏览器时，可复制地址手动访问。
- 更新页只展示版本与项目位置，不伪造“已检查更新”等结果。

## 正式产物

- 文件：`app-release.apk`
- 包名：`com.shixu.pickwords`
- 版本：1.1.3（versionCode 6）
- 大小：1,882,813 bytes（约 1.80 MiB）
- SHA-256：`b2c9f347709415c0f7e282a394a4153fbca615730c88b48bc1aa1b357845df18`
- minSdk：26（Android 8.0）
- targetSdk / compileSdk：35
- 原生 ABI：仅 `arm64-v8a`
- 正式构建：R8、资源压缩、签名
- 签名：APK Signature Scheme v2 验证通过
- 签名证书：`CN=SHIXU, OU=PickWords, O=SHIXU, L=Shanghai, C=CN`
- 证书 SHA-256：`7f81c4bdc1f1ccd6d63705614b6f0e66fcf2c19aaa200925393c6b6c2d3cecaf`

## 自动检查

- 单元测试：49 个，0 失败，0 错误，0 跳过
- `aapt2`：包名、versionCode 6、versionName 1.1.3、SDK 35、仅 arm64-v8a
- 权限：无 INTERNET、存储、相机或振动权限
- `apksigner verify`：Verifies
- APK 的 DEX 中已确认包含项目地址 `https://github.com/Shixu126/PickWords`
- 图标资源、预测性返回、首次使用协议和震动反馈保持 1.1.2 状态

## 构建命令

```bash
python3 scripts/generate_icons.py
bash ./gradlew :app:testDebugUnitTest :app:assembleRelease
```

校验：

```bash
bash scripts/verify-release.sh app-release.apk
```

## 安装

下载版：

```
/sdcard/Download/DSH-Go/PickWords-v1.1.3-arm64.apk
```

```bash
adb install -r app-release.apk
```

旧版 1.1.2 / 1.1.1 / 1.1.0 / 1.0.1 APK 已作废。当前手机操控 / Shizuku / 自连 ADB 通道未启用，未能在设备上实际点击“更新”页的浏览器跳转；APK 已完成实际构建，并通过版本、URL、权限、签名和测试检查。