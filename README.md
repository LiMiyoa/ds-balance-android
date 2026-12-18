# DS 余额 · DeepSeek API 账户安卓看板

一个可独立安装的 Android 应用：在手机上快速查看 DeepSeek 开放平台 API 账户的余额，并一键打开官方用量与账单页面。

[![Android CI](https://github.com/LiMiyoa/ds-balance-android/actions/workflows/android.yml/badge.svg)](https://github.com/LiMiyoa/ds-balance-android/actions/workflows/android.yml)

<p align="center">
  <img src="docs/screenshots/dashboard-light.png" width="30%" alt="余额总览：浅色主题" />
  <img src="docs/screenshots/dashboard-dark.png" width="30%" alt="余额总览：深色主题" />
  <img src="docs/screenshots/onboarding.png" width="30%" alt="首次配置与 API Key 输入" />
</p>
<p align="center"><sub>界面截图使用示例数据，不代表任何真实账户。</sub></p>

## 下载安装

- 前往 [GitHub Releases](https://github.com/LiMiyoa/ds-balance-android/releases/latest) 下载最新 APK：`DSBalance-1.0.0.apk`。
- 系统要求：**Android 8.0（API 26）及以上**。
- 在手机上打开下载的 APK，按系统提示允许浏览器安装未知来源应用即可安装。

> 本应用是非官方个人项目，与 DeepSeek 官方无隶属关系。

## 能做什么

- **官方余额查询**：直接调用 DeepSeek 公开余额接口，显示总余额、充值余额、赠金余额以及账户是否可正常调用。
- **多币种支持**：账户同时返回 CNY 和 USD 时，可切换查看。
- **官方用量入口**：点「查看用量与账单」跳到 `platform.deepseek.com/usage`；用量与消费明细以官方页面为准。
- **本机余额变化图**：每次成功刷新后在本机记录一条余额快照，最多保留 120 次，并以折线图展示。它只是本机的余额变化记录，**不是官方用量或账单**。
- **深浅色主题**、下拉刷新、缓存余额、离线/错误提示、无效 Key 引导。
- **凭据管理**：支持更换、移除 API Key，以及清除本机余额记录。

## 使用步骤

1. 在 [DeepSeek 开放平台](https://platform.deepseek.com/api_keys) 登录并创建一个 API Key。
2. 打开 DS 余额，粘贴 API Key，点「验证并保存」。应用会先请求官方余额接口，验证通过后才会保存到本机。
3. 进入余额总览后，下拉或点「立即刷新」更新余额。点「查看用量与账单」会打开系统浏览器并进入 DeepSeek 官方用量页（若已登录开放平台，即可查看详细用量并导出账单）。

**注意**：这里需要的是 `sk-` 开头的 API Key，不是开放平台的网页登录令牌，也不是网页/App 对话的登录密码。不要把 API Key 发给任何人或提交到 Git。

## 数据来源与边界

| 数据 | 来源 | 说明 |
| --- | --- | --- |
| 当前余额 | `GET https://api.deepseek.com/user/balance` | 官方公开 API，使用 `Authorization: Bearer <API Key>`；参见[官方文档](https://api-docs.deepseek.com/zh-cn/api/get-user-balance/) |
| 详细用量、消费、账单 | [官方用量信息页](https://platform.deepseek.com/usage) | 通过系统浏览器登录查看；应用不抓取页面，也不保存网页登录令牌 |
| 余额变化图 | 应用本机缓存 | 仅记录你在这台设备上刷新时看到的余额；不能代表两次刷新之间的全部消费，也不是官方账单 |

DeepSeek 的公开 API 文档目前只有余额查询，没有公开的账户用量查询接口。因此本应用不会用非公开接口获取用量，也不要求你粘贴网页 `userToken`。如果之后官方提供公开用量接口，可以在现有架构上扩展。

## 隐私与安全设计

- API Key 使用 **AES-256-GCM** 加密，密钥由 **Android Keystore** 生成和保管；密文保存在应用私有目录（`SharedPreferences`）。
- API Key 只通过 HTTPS 直接发送给 `api.deepseek.com`；应用没有第三方服务器、广告 SDK 或统计 SDK。
- 已禁用 HTTP 明文流量；网络安全配置只信任系统 CA。
- 已关闭 Android 系统备份（包括云备份与设备间迁移），避免密文被恢复到其他设备。
- 输入框中的 API Key 不写入 `rememberSaveable` 或系统状态包；OkHttp 客户端没有请求日志拦截器。
- 卸载应用或点「移除 API Key」会清除本机保存的 Key、余额缓存和变化记录。
- 权限只有 `android.permission.INTERNET`。

应用私有存储并不等于系统级保险箱：已 root 的设备或设备被解锁后仍可能被读取，请为手机设置锁屏，并为 API Key 设置额度/权限限制。

## 截图

| 首次配置 | 设置与隐私说明 | 无效 Key 引导 |
| --- | --- | --- |
| ![首次配置](docs/screenshots/onboarding.png) | ![设置](docs/screenshots/settings.png) | ![无效 Key](docs/screenshots/invalid-key.png) |

截图由 Robolectric 在 JVM 中渲染，使用示例数据；不同 Android 版本的字体、状态栏与渲染细节可能略有差异。

## 从源码构建

环境要求：JDK 17、Android SDK Platform 35、Build-Tools 35.0.0。仓库自带 Gradle Wrapper（Gradle 8.9）。

```powershell
# 在仓库根目录，Windows
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest lintDebug assembleDebug
```

如果 SDK 不在默认位置，在根目录创建不提交的 `local.properties`：

```properties
sdk.dir=/path/to/Android/Sdk
```

或设置环境变量 `ANDROID_HOME`。调试 APK 输出在 `app/build/outputs/apk/debug/app-debug.apk`。

### 发布签名

`app/build.gradle.kts` 会在根目录存在 `keystore.properties` 时，为 Release 构建启用签名和 R8 压缩：

```properties
storeFile=../.dsbalance-signing/dsbalance-release.jks
storePassword=******
keyAlias=dsbalance
keyPassword=******
```

`keystore.properties` 和所有 `*.jks` 已被 `.gitignore` 忽略。签名文件与密码请单独备份，不要提交到仓库；丢失签名后，后续 APK 无法覆盖升级已安装版本。

```bash
./gradlew assembleRelease
# 输出：app/build/outputs/apk/release/app-release.apk
```

## 测试与质量检查

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease
```

- **21 个数据/网络单元测试**：余额 JSON 解析、金额格式化、历史记录上限、MockWebServer 下的请求头/HTTP 错误/异常响应。
- **10 个 Compose 界面/启动测试**：在 Robolectric + 原生图形模式下验证真实 Activity 启动、首次配置、输入校验、错误展示、余额与币种切换、用量入口、设置、移除 Key 与清除记录的确认流程。
- 合计 **31 个测试**；GitHub Actions 在每次 push / pull request 时运行测试、Lint 并上传调试 APK。

## 技术栈

- Kotlin 2.0.21 · Jetpack Compose（Material 3）· Android Gradle Plugin 8.7.3 · Gradle 8.9
- OkHttp 4.12 · kotlinx.serialization 1.7.3
- Android Keystore（AES-256-GCM）· AndroidX Lifecycle / ViewModel
- Robolectric 4.14.1 · MockWebServer · JUnit
- `minSdk 26`，`targetSdk / compileSdk 35`

## 项目结构

```text
app/src/main/java/com/lmy/dsbalance/
├── MainActivity.kt
├── AppLinks.kt                 # 官方链接常量
├── data/
│   ├── BalanceModels.kt        # API 响应、快照与 JSON 配置
│   ├── BalanceFormat.kt        # BigDecimal 金额格式化与币种排序
│   ├── BalanceHistory.kt       # 本机余额历史（最多 120 条）
│   ├── BalanceStore.kt         # 缓存与历史持久化
│   ├── CredentialStore.kt      # Android Keystore 加密凭据
│   └── DeepSeekApi.kt          # 官方余额接口客户端
└── ui/
    ├── AppViewModel.kt         # 状态机、刷新、保存/移除凭据
    ├── AppUiState.kt
    ├── DSBalanceApp.kt
    ├── theme/
    ├── components/             # 余额主卡、趋势图、通用卡片
    └── screens/                # Setup / Dashboard / Settings
```

## 已知限制

- 账户级详细用量依赖官方网页，应用内只能一键跳转，无法自动同步到本机。这是官方公开 API 的边界，而不是界面遗漏。
- 余额变化图只包含在本应用内成功刷新的记录；在 DSH、网页或其他设备上发生的 API 消费不会实时写入该图。
- 本项目没有收集遥测；若官方余额接口字段或错误码变化，需要更新应用。

## License

[MIT](LICENSE) © 2026 LiMiyoa
