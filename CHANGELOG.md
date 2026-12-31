# Changelog

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 风格，版本号使用
[Semantic Versioning](https://semver.org/lang/zh-CN/)。

## [1.1.2] - 2027-01-01

### Added

- 在 `signing/` 中加入项目统一的 Release 签名身份：
  `vipcrack-release.jks`、`keystore.properties` 与签名说明。默认证书为
  RSA 4096 / SHA256withRSA，alias `vipcrack`，有效期 10000 天。
- 新增 `.github/workflows/release.yml`：推送 `v*` tag 时校验 tag 与 Gradle
  版本一致，运行单元测试、Lint 与 Release 构建，验证签名证书指纹，
  上传 `VIPCrack-vX.Y.Z.apk` 与 `SHA256SUMS.txt` 并自动创建 GitHub Release。

### Changed

- `release` 构建类型由 Android SDK debug keystore 切换为项目内统一发布密钥；
  本地 `assembleRelease` 与 GitHub Actions 发布构建使用同一签名身份。
  Gradle 默认读取 `signing/keystore.properties`，并支持用
  `VIPCRACK_STORE_FILE`、`VIPCRACK_STORE_PASSWORD`、`VIPCRACK_KEY_ALIAS`、
  `VIPCRACK_KEY_PASSWORD` 环境变量覆盖。
- README、贡献指南与签名说明补充本地签名验证、tag 发布流程与签名迁移说明。
- 版本升至 `1.1.2`（versionCode `10`）。

### Notes

- 由于签名身份从 debug keystore 切换为项目发布密钥，已安装 1.1.1 及更早
  debug 签名版本的用户需要先卸载旧版，再安装 1.1.2 及以上版本；之后使用项目
  发布密钥签名的 APK 可以直接覆盖升级。

## [1.1.1] - 2026-12-31

### Fixed

- 修复云挂卡页面积分已显示为 `999999`、激活徽章却仍为红色“未激活”的问题。
  原生 Hook 在原有 `AppState.field_df` 积分重写之外，学习并同步重写
  `AppState.field_e3`（激活状态颜色条件，设为非 0）与 `AppState.field_eb`
  （激活徽章文案，响应式 String 改为“已激活”）。
- 同步重写 `AppState.field_db` 为 `36500`，使首页激活卡片走已激活天数分支，
  不再继续显示“免费激活账号”；加载与重置路径均生效。
- 覆盖首页用户状态快照、`getUserCredit`、`user_status_code` / `user_status_text`
  用户信息加载以及 `resetUserCreditsStatusLabel` 重置路径，确保刷新后仍保持激活显示；
  翻译资源中的只读/共享字符串保持不动。
- 同步更新应用内模块说明、Java 入口注释与 README 的云挂卡能力描述，
  版本升至 `1.1.1`（versionCode `9`）。

### Notes

- 该修复仅统一本地积分与激活徽章的显示状态，不改变服务端账号状态、真实权益、
  兑换码验证或远程兑换请求。

## [1.1.0] - 2026-12-31

### Added

- 应用信息页新增“桌面图标”卡片，可一键隐藏或恢复桌面图标。
- 新增 `LauncherIconController`、`RestoreIconReceiver` 与通知小图标：隐藏时仅禁用
  `LauncherActivity` 启动器别名，并通过持续通知保留打开应用与恢复图标的入口；
  Android 13 及以上按需申请 `POST_NOTIFICATIONS` 权限。

### Changed

- 升级到 libxposed API 102：`module.prop` 的 `minApiVersion` 与 `targetApiVersion`
  更新为 `102`，编译与测试依赖更新为 `io.github.libxposed:api:102.0.0`。
- NewHook 适配器明确只破解 `com.Lwely.vip` 管理器本身：移除 `com.njh.biubiu`
  作用域、类加载器监听，以及仅用于嵌入宿主的模块基类 Hook 与入口旁路。
- `ScopePolicy`、`scope.list`、入口分发与元数据测试同步收敛为四个包名：云挂卡、
  AppShare、NewHook 管理器与 OPPO 健康。biubiu 加速器是 NewHook 的宿主，
  与 VIPCrack 无关。
- README、应用内说明文案、贡献指南更新 API 102、四项目标范围、桌面图标开关及
  无 biubiu 作用域的说明。

### Fixed

- 纠正入口与 `ScopePolicy` 注释中把 `staticScope=true` 描述为管理器只读锁的说法：
  静态声明固定候选包名，官方管理器仍可逐项取消勾选。

### Notes

- 单元测试仍为 15 项，作用域测试改为验证 API 102、四个目标包名，并断言
  `com.njh.biubiu` 不在运行时白名单中。

## [1.0.6] - 2026-12-31

### Fixed

- 纠正静态作用域说明：`staticScope=true` 会固定管理器候选列表并默认勾选，
  但官方 LSPosed 2.2.3 管理器仍允许逐项取消勾选，不能把模块元数据描述为
  管理器只读锁；同步修正模块信息页与 README、SECURITY、CONTRIBUTING 的措辞。
- 模块入口与 `ScopePolicy` 仍对目标包名做二次校验，确保任何清单外进程
  都不会进入 Hook 分发。

## [1.0.5] - 2026-12-31

### Changed

- 迁移到 libxposed API 101 现代模块格式：入口 `VIPCrackEntry` 改为继承
  `XposedModule`，通过 `onPackageReady()` 分发适配器，并由 `core/compat`
  兼容层把现有 Hook 回调转换为 libxposed 拦截链。
- 启用真正的静态作用域：`META-INF/xposed/module.prop` 设置
  `staticScope=true`、`minApiVersion=101`、`targetApiVersion=101`，
  `scope.list` 固定为五个目标包名，LSPosed 管理器中不可增减。
- 新增 `ScopePolicy` 与入口二次包名校验，保证运行时白名单与
  `scope.list` 一致。
- 构建依赖改为 `compileOnly io.github.libxposed:api:101.0.1`，移除旧版
  `api-82.jar`、`assets/xposed_init`、Manifest 中的 legacy `xposed*`
  元数据及 `arrays.xml`。

### Added

- 新增静态作用域元数据、现代入口与运行时白名单一致性测试，单元测试总数
  增加到 15 项。

### Documentation

- 同步更新 README、贡献指南、安全策略与 PR 模板，说明现代模块格式、
  静态固定作用域与新的扩展流程。

## [1.0.4] - 2026-12-31

### Changed

- 精简 README：移除内置适配器概览句，并删除所有与作用域相关的描述、列表和操作提示；
  项目介绍与新增适配器指南改为聚焦入口包名匹配与分发逻辑。

## [1.0.3] - 2026-12-31

### Changed

- 统一重写并规范项目文档：完善贡献指南、安全策略、Issue 与 PR 模板以及
  `local.properties.example` 配置示例，统一中文术语和项目自身表述，并补充文档维护规范。
- 将 GitHub 仓库 About 描述更新为中文项目定位说明。

## [1.0.2] - 2026-12-31

### Changed

- 重写 README：聚焦模块架构、内置适配器、作用域、构建流程与使用方式，并明确当前
  适配器清单可随项目演进持续扩展。
- 新增“新增适配器”扩展指南，说明新增目标应用时的适配器实现、作用域注册、入口分发、
  原生代码约束、测试与版本发布要求。
- 统一 1.0.0 变更记录中的命名说明，使版本历史聚焦模块自身设计。

## [1.0.1] - 2026-12-31

### Changed

- 应用图标更换为紫底皇冠解锁锁图标：使用新的自适应图标前景 / 背景与 monochrome 主题层，
  并移除旧盾牌矢量前景。
- 明确版本管理规则：每次更新都必须按 SemVer 升级 `versionName`、将 `versionCode`
  严格加 1，并同步更新 README 当前版本与 CHANGELOG。

## [1.0.0] - 2026-12-31

### Added

- 新增统一 LSPosed 模块 **VIPCrack**（包名 `com.fuck.vipcrack`，入口
  `com.fuck.vipcrack.VIPCrackEntry`）。
- 工程、应用标签、入口类与日志 tag 统一命名为 `VIPCrack`，使用独立包名
  `com.fuck.vipcrack`。
- 合并 **云挂卡** 本地积分显示 Hook：入口模块负责加载 `libyunguakacrack.so`，
  原生层校验 `libapp.so + 0x65a84c` 并安装 arm64 内联 trampoline。
- 合并 **AppShare** 本地会员模块：MMKV 状态、会员描述、序列化用户、广告冷却、
  体检雷达、归档概览与推送权益（适配 6.0.1.beta.1 / 426）。
- 合并 **NewHook** 授权与会员卡模块：兼容 3.1.8 / 3.1.2，支持管理器进程与
  `com.njh.biubiu` 宿主中嵌入模块的类加载器捕获。
- 合并 **OPPO 健康** 付费表盘模块：付费状态改写、可选设备型号伪装、H5 设备信息与
  商店请求头配置（适配 6.13.2）。
- 作用域严格限制为五个包名，`res/values/arrays.xml` 与入口分发逻辑保持一致。
- 新增纯原生 Android 信息页、自适应图标、Gradle 构建脚本、GitHub Actions CI、
  Issue / PR 模板及完整构建文档。
- 新增 13 项 JUnit 单元测试，覆盖反射工具、AppShare 强制状态与字节重写、NewHook
  授权查询映射、OPPO 健康布尔配置解析；CI 在构建 APK 前运行单元测试。
- 补充备份排除规则与初版自适应矢量图标 monochrome 层，消除对应 lint 警告。

### Notes

- 所有能力均为客户端本地状态重写，不提供服务端权益。
- Release 产物默认使用本地 debug keystore 签名，仅用于安装测试；正式分发前请
  配置自己的签名密钥。
