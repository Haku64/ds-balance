# DS Balance

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

一个开源的 Android 小工具，用来查询 DeepSeek 账户余额：把 API Key 加密保存在本机，直连官方接口，展示余额概览和每次查询的余额变化曲线，支持多 Key 切换。

> **非官方声明**：DS Balance 是第三方开源项目，与 DeepSeek 官方及其关联公司没有任何关联、合作或背书关系。“DeepSeek” 名称及相关商标归其权利人所有，本应用不使用官方 Logo。详见 [NOTICE](NOTICE) 与应用内“非官方声明”。

## 下载

前往 [Releases](https://github.com/Haku64/ds-balance/releases/latest) 下载已签名的 Release APK（如 `DSBalance-v1.1.1.apk`，约 2.1 MB，Android 8.0+）及第三方声明附件；也可以按下方“构建与测试”从源码自行构建。

> 首次从 Debug 版切换到 Release 版需要先卸载 Debug 版（签名不同），卸载会清除本机保存的 Key 与历史记录，重新添加即可。

## 功能

- **余额概览**：可用状态、总余额、赠金余额、充值余额、币种、更新时间
- **余额趋势**：每次查询成功记录一条快照，折线图支持 `7天 / 30天 / 全部`、币种切换、区间变化量、最高/最低、点选查看某一时点
- **多 Key 管理**：先验证再保存、切换、重命名、删除（级联删除该 Key 的全部历史快照）
- **刷新**：进入 App 自动刷新（60 秒内不重复请求）+ 下拉刷新 + 顶部刷新按钮
- **本地优先**：断网时仍可查看上次余额与历史曲线，并提示错误原因
- **检查更新**：设置 → 关于 → 检查更新（手动）；启动时每日最多静默检查一次，发现新版本弹窗展示更新说明并可跳转下载，支持“忽略此版本”与关闭自动检查
- **流畅转场**：子页面使用 Material 3 Shared Axis X（前进/返回反向滑移 + 淡入淡出，无缩放）；底部标签切换复刻 LibChecker 的 90ms 离场 + 160ms 入场、20dp 方向性淡出/淡入动画
- **应用图标**：自适应图标（品牌蓝渐变 + 圆角柱状条 + 趋势线），Android 13+ 提供 `monochrome` 单色层，开启“主题图标”的启动器会按系统主题色着色
- **安全**：API Key 使用 Android Keystore 的 AES-256-GCM 加密后存入 Room，密文与记录 id 通过 AAD 绑定；界面脱敏、日志不输出 Key、关闭系统备份
- **开源合规**：应用内“设置 → 关于 → 开源许可”可离线查看全部第三方组件及许可证；根目录提供 `LICENSE`、`NOTICE`、`THIRD-PARTY-NOTICES.md`

## 截图

截图使用演示数据。

| 余额首页 | 余额趋势 | Key 管理 |
| --- | --- | --- |
| ![首页](docs/screenshots/home.png) | ![趋势](docs/screenshots/trend.png) | ![Key 管理](docs/screenshots/keys.png) |

| 添加 Key | 设置 | 开源许可 |
| --- | --- | --- |
| ![添加 Key](docs/screenshots/add_key.png) | ![设置](docs/screenshots/settings.png) | ![开源许可](docs/screenshots/licenses.png) |

## 技术栈

| 类别 | 选型 |
| --- | --- |
| 语言 / 构建 | Kotlin 2.5、AGP 9.5、Gradle 9.9（AGP 内置 Kotlin）、KSP |
| UI | Jetpack Compose（BOM 2026.12.00）、Material 3、动态取色（Android 12+）与深色模式、Navigation Compose |
| 状态 | ViewModel + StateFlow + 单向数据流，`AppContainer` 手动依赖注入 |
| 存储 | Room 2.8（`api_keys`、`balance_snapshots`）、Preferences DataStore（当前选中的 Key）、Android Keystore |
| 网络 | Retrofit 3.0 + OkHttp 5.5 + kotlinx.serialization 1.13 |
| 图表 | 自绘 Compose Canvas 折线图（渐变填充、坐标刻度、点击选点，不引入第三方图表库） |
| 开源许可 | AboutLibraries 15.3（插件自动收集依赖，`aboutlibraries-compose-m3` 渲染许可页） |

最低支持 Android 8.0（minSdk 26），compileSdk / targetSdk 为 Android 17（API 37）。

## 数据来源

应用只请求一个官方接口：

```http
GET https://api.deepseek.com/user/balance
Authorization: Bearer <你的 API Key>
```

返回字段：`is_available`、`balance_infos[].currency / total_balance / granted_balance / topped_up_balance`。

- 余额接口**不提供用量明细**，因此应用不展示“用量”；“更新时间”是最近一次成功查询的本机时间。
- 余额趋势只记录**每次查询时点**的余额，不是实时曲线；短时间内连续相同的余额会在图表上合并为一个点，但每次成功查询仍会写入一条快照。
- API Key 在 [platform.deepseek.com](https://platform.deepseek.com/api_keys) 创建，需要账户有可用余额/额度才能通过验证。

## 构建与测试

环境要求：JDK 21、Android SDK（`platforms;android-37.2`、`build-tools;37.0.0`、`platform-tools`）。

```bash
# Debug APK
./gradlew :app:assembleDebug

# 单元测试（解析、加密存储流程、快照合并、区间过滤、格式化等）
./gradlew :app:testDebugUnitTest

# 真机仪器测试（Android Keystore 加解密往返、AAD 绑定、随机 IV）
./gradlew :app:connectedDebugAndroidTest

# Release APK（R8 + 资源收缩；存在 keystore.properties 时自动签名，否则输出 unsigned）
./gradlew :app:assembleRelease
```

APK 输出位置：`app/build/outputs/apk/debug/app-debug.apk`、`app/build/outputs/apk/release/app-release.apk`（未配置签名时为 `app-release-unsigned.apk`）。

### 发布签名

签名文件与密码**不入库**。在仓库根目录创建 `keystore.properties`（已在 `.gitignore` 中）：

```properties
storeFile=/absolute/path/to/ds-balance-release.jks
storePassword=your-store-password
keyAlias=dsbalance
keyPassword=your-key-password
```

```bash
keytool -genkeypair -v -keystore ds-balance-release.jks -storetype PKCS12 \
  -alias dsbalance -keyalg RSA -keysize 4096 -validity 10000
./gradlew :app:assembleRelease
```

请离线备份 keystore 和密码；丢失后将无法用同一签名更新已安装的应用。

### 更新第三方声明

依赖变更后需要重新生成 `THIRD-PARTY-NOTICES.md`（CI 会校验该文件是否最新）：

```bash
./gradlew :app:exportLibraryDefinitionsRelease -PaboutLibraries.outputFile=aboutlibraries/aboutlibraries.json
python3 tools/generate_notices.py
```

## 项目结构

```
app/src/main/java/io/github/haku64/dsbalance/
├─ DSBalanceApp.kt / AppContainer.kt      # Application 与手动依赖容器
├─ MainActivity.kt
├─ data/
│  ├─ local/                              # Room 实体/DAO/数据库、Keystore 加解密、DataStore
│  ├─ remote/                             # DeepSeek API 与 DTO
│  └─ repository/BalanceRepository.kt     # 多 Key、验证、刷新、快照、错误映射
├─ domain/model/                          # 领域模型、快照推导与图表数据合并
└─ ui/
   ├─ DSBalanceRoot.kt                    # 导航与底部栏
   ├─ home/                               # 余额首页、余额卡、趋势卡、Canvas 折线图
   ├─ keys/                               # Key 管理、添加 Key
   ├─ settings/                           # 设置、隐私说明、非官方声明、开源许可
   ├─ update/                             # 检查更新 ViewModel 与弹窗
   ├─ components/                         # 通用组件
   ├─ format/                             # 金额与时间格式化
   └─ theme/                              # Material 3 主题
```

## 隐私与安全

- 不收集、不上传任何个人数据；不集成统计、广告或第三方 SDK；无需注册登录。
- API Key 仅保存在本机应用私有存储，使用 Android Keystore 中不可导出的 AES-256-GCM 密钥加密，AAD 绑定 Key 记录 id；界面只显示后四位。
- 仅申请 `INTERNET` 权限；`usesCleartextTraffic=false`，仅通过 HTTPS 直连 `api.deepseek.com`。
- 检查更新时仅请求 GitHub 公开 API（`api.github.com`）获取本项目的 Release 信息，不携带 API Key、账号或设备标识。
- `allowBackup=false` 且排除云备份/设备迁移，Key 密文不会被带出本机。
- Debug 构建仅记录请求方法与状态码，`Authorization` 头被脱敏；Release 关闭网络日志。
- 提醒：API Key 是账户级凭证，设备被 root 或植入恶意软件时本地方案无法完全防护，请妥善保管。

## 已知限制

- 没有后台定时刷新、低余额通知和桌面小组件，曲线密度取决于你打开 App 刷新的频率。
- 不展示用量/消费明细（官方余额接口不提供）。
- 仅支持 Android；iOS 未在计划内。

## 开源许可与声明

- 项目代码：[Apache License 2.0](LICENSE)
- 版权：Copyright 2026 Haku64
- 第三方组件：见 [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md)（117 个组件，其中 116 个 Apache-2.0、1 个 BSD-3-Clause），应用内“设置 → 关于 → 开源许可”可离线查看完整列表与许可证全文
- 归属与非官方声明：见 [NOTICE](NOTICE)
- 本项目与 DeepSeek 官方无关联，未获其赞助或背书；API 使用受 DeepSeek 服务条款约束
