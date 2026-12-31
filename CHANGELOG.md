# 更新日志

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循
[Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)。

编写规则：每条只写结果，不写过程、不重复免责声明；每版必须有完整的
`## [X.Y.Z] - YYYY-MM-DD` 小节，推送 `vX.Y.Z` tag 时 CI 会原样截取该小节作为
GitHub Release 说明。

## [1.2.4] - 2027-01-01

### Changed

- 应用整体配色改为直接取系统动态色（Material You，Android 12+ 由系统壁纸取色，低版本回退 SaltUI 默认配色）：主色、文字、页面底色、描边与高亮上的文字色均随系统配色变化，信息框渐变同步跟随系统主色。
- 经典底栏改为不透明样式并与参考色值一致：亮色底色 `#F8F8F8`、暗色底色 `#222222`，顶部 1dp 分隔线亮色 `#FAFAFA`、暗色 `#3C3C3C`，未选中项亮色 `#C2C2C2`、暗色 `#838488`；选中项使用系统主色，含底部导航栏安全区整条同色。

### Fixed

- 消除亮色主题下经典底栏内的横向分界线。

## [1.2.3] - 2027-01-01

### Changed

- 主页与设置页顶部增加额外留白，不再紧贴状态栏。
- 作者改为 `Leon`（设置页项目信息、README、LICENSE）。

### Fixed

- 经典底栏去除玻璃自带的 1px 边缘高亮线，仅保留 SaltUI `GlassEffect.Blur` 模糊与柔和投影；内容滚动时可从底栏下方模糊透出。

## [1.2.2] - 2027-01-01

### Fixed

- 经典底栏不再使用半透明底色，改为 SaltUI `GlassEffect.Blur` 玻璃模糊 + 投影，视觉与 Salt Player 经典底栏一致。

## [1.2.1] - 2027-01-01

### Added

- 主页顶部新增多彩信息框 `InfoBanner`（模块名、版本、LSPosed 本地模块、已适配数量；`InfoBannerColors` 亮 / 暗两套配色，渐变底 + 光斑漂移 + 斜向微光 + 状态点呼吸，系统关闭动画时静态显示；唯一自绘例外文件）。
- 设置页新增「更新」分组：`ItemButton` 检查并更新，匿名请求 GitHub 最新 Release，`YesNoDialog` 展示版本与更新日志，应用内下载并调起系统安装器（`FileProvider` + `REQUEST_INSTALL_PACKAGES`，未授权时跳转授权页后重试）。
- 设置页「外观」新增底栏样式：悬浮（`FloatingBottomBar`）/ 经典（SaltUI 原生 `BottomBar` + `BottomBarItem`），偏好持久化、即时生效。

### Changed

- 主页与设置页移除左上标题栏，内容直接从状态栏安全区下方开始；主页移除「模块概览」卡片。
- 适配软件版本统一为「适配版本 X.Y.Z」，版本号直接取自各适配器唯一版本常量；云挂卡补充 `TARGET_VERSION_NAME = "1.1.14"`。

### Removed

- 清理旧版本适配代码：NewHook 移除 `3.1.2` 及旧闸门 / 旧界面候选类名；OPPO 健康移除 `6.13.2` 及旧类名候选 `x1.d`、`store.p0`。

## [1.2.0] - 2027-01-01

### Added

- 使用 SaltUI 3.1.0（Compose）从零重写模块界面：`BasicScreen` + `ItemOuterLargeTitle` 主页、`ScreenCard` 适配软件卡片、`FloatingBottomBar` 双 Tab（主页 / 设置）、`ItemCheck` 外观三选一、`ItemSwitcher` 隐藏桌面图标、`ItemLabelValueContainer` 项目信息。
- 外观支持跟随系统 / 亮色 / 暗色三档，偏好保存在本模块 `SharedPreferences`；系统栏透明、图标明暗随主题切换，`configChanges` 覆盖 uiMode 等避免重建。
- `ui/AdaptedApps.kt` 作为主页适配软件与破解功能的唯一数据源；`ui/UiIcons.kt` 集中定义底栏图标。

### Changed

- 工具链升级：Kotlin 2.4.20、Compose Multiplatform 1.13.0、compileSdk 37.1（minor 1）、Java/Kotlin 编译目标 21；新增唯一 UI 依赖 `io.github.moriafly:salt-ui:3.1.0`（含 activity-compose 与 Compose 运行时）。
- CI 安装 `platforms;android-37.1` 与 `build-tools;37.0.0`。

### Removed

- 删除旧 View 版 `ui/MainActivity.java` 及旧 `strings.xml` / `colors.xml` / `themes.xml` 中的全部 UI 文案与配色，仅保留最小启动资源。

## [1.1.13] - 2027-01-01

### Fixed

- 云挂卡：不再使用写死的 Dart String class id，改为从应用自身字符串样本学习并校验长度与文本内容后再改写激活徽章，修复改写错误对象导致的 Dart 堆损坏（`Invalid cid: 0 ... Corrupt heap`）与启动闪退。

### Changed

- 隐藏桌面图标后不再发布常驻恢复通知，移除 `POST_NOTIFICATIONS` 权限、`RestoreIconReceiver` 与通知图标；恢复入口改为 LSPosed / 系统设置中的打开入口与本页按钮。

## [1.1.12] - 2027-01-01

### Fixed

- 隐藏桌面图标后，LSPosed 等通过 `getLaunchIntentForPackage` 打开模块的入口失效；新增始终启用的 `ModuleInfoActivity`（`ACTION_MAIN` + `CATEGORY_INFO`）别名，桌面不显示图标但外部入口保持可用。

## [1.1.11] - 2027-01-01

### Fixed

- OPPO 健康 6.14.4：适配重命名后的商店请求头构建方法（`l71.a.p(boolean,boolean)`）与 H5 设备信息转换类（`store.n0`），修复设备型号 / 请求头伪装失效。

## [1.1.10] - 2027-01-01

### Changed

- 清理冗余代码：移除未使用的兼容字段与常量，合并 `HookLog` 的重复日志逻辑，去除 LSPosed 日志中重复的 `VIPCrack` 前缀，合并 OPPO 健康配置路径构造。
- 精简 README 与开发指南中的重复说明，发布命令示例改为通用版本占位 `vX.Y.Z`。

## [1.1.9] - 2027-01-01

### Security

- 轮换发布签名密钥：旧密钥已进入公开仓库历史，新密钥仅存于 GitHub Secrets 与本机，发布工作流校验新指纹 `68:90:A6:…:47:87`。1.1.8 及更早的已装设备需卸载后安装 1.1.9+。

### Changed

- Android CI 改为构建并上传 Debug APK（`VIPCrack-ci-debug`），不再产出易与正式包混淆的 debug 签名 `release` 产物。

## [1.1.8] - 2027-01-01

### Fixed

- OPPO 健康：单个错误类型的配置值不再中断其余配置项。
- OPPO 健康：自动创建默认请求头配置时同时检查设备保护存储路径，不再遮挡该路径下的用户配置。
- OPPO 健康：H5 设备配置路径按目标应用实际的 dataDir / deviceProtectedDataDir 解析，兼容非主用户。
- 信息页：权限申请期间 Activity 重建后保留“隐藏桌面图标”的待处理状态。

## [1.1.7] - 2027-01-01

### Added

- 新增 `core.TargetVersion`：各适配器安装前比对目标应用版本，与适配基准不符时记录 `target version mismatch` 告警并继续安装。
- 云挂卡原生层在找到 `libapp.so` 时输出其 ELF build-id，便于判断目标构建是否变化。

### Changed

- AppShare、NewHook、OPPO 健康在类顶部声明 `TARGET_VERSION_*` 适配基准；YunGuaKa 记录实际应用版本作为诊断信息。

## [1.1.6] - 2027-01-01

### Changed

- 目标包名常量收敛到 `core.TargetPackages`，`ScopePolicy` 不再依赖 `module` 包。
- 发布工作流新增 `versionCode` 必须大于上一 tag 的校验；README 补充“发版前真机检查”。

## [1.1.5] - 2027-01-01

### Changed

- 发布密钥 `vipcrack-release.jks` 与 `keystore.properties` 移出仓库并加入 `.gitignore`；发布工作流改从 GitHub Secrets 注入签名（`VIPCRACK_KEYSTORE_B64`、`VIPCRACK_STORE_PASSWORD`、`VIPCRACK_KEY_PASSWORD`），本机保留密钥文件即可保持同一签名。
- 本机或 CI 缺少密钥时 `release` 构建回退 debug 签名，仅用于编译检查。

## [1.1.4] - 2027-01-01

### Changed

- 精简文档：移除 Issue、PR 与贡献流程相关说明，删除 Issue / PR 模板。

## [1.1.3] - 2027-01-01

### Fixed

- AppShare：MMKV 布尔包装方法对试用标记误返回 `true`，改为按策略返回 `false`。
- AppShare：体检雷达、归档概览与推送权益先改写状态再记录诊断日志，日志异常不再跳过改写。
- OPPO 健康：跳过空配置文件与无效行；单个错误配置项不再中断其余配置。
- 桌面图标：先发布恢复通知再禁用启动器别名，禁用失败时回滚通知。

### Changed

- 信息页版本号改读 `BuildConfig.VERSION_NAME`。
- 发布工作流从 `CHANGELOG.md` 提取当前版本小节，完整写入 GitHub Release 说明。
- CI 合并 lint 与构建为单个任务；文档全面精简。

### Removed

- 移除未使用的兼容层方法 `XposedBridge.hookAllMethods` 与 `LoadPackageParam.isFirstApplication`。

## [1.1.2] - 2027-01-01

### Added

- 统一 Release 签名（`signing/`，RSA 4096，alias `vipcrack`），本地与 CI 共用。
- `release.yml`：推送 `v*` tag 时校验版本、测试、lint、构建、校验签名指纹并发布 GitHub Release。

### Changed

- Release 构建由 debug 签名切换为项目发布密钥；旧版设备需先卸载再安装 1.1.2+。

## [1.1.1] - 2026-12-31

### Fixed

- 云挂卡：激活徽章与首页卡片同步显示已激活，改写状态颜色、徽章文案“已激活”与激活天数 36500，覆盖加载与重置路径。

## [1.1.0] - 2026-12-31

### Added

- 信息页新增桌面图标隐藏 / 恢复；隐藏后以持续通知保留恢复入口。

### Changed

- 升级到 libxposed API 102。
- NewHook 适配器仅作用于 `com.Lwely.vip` 管理器，移除 `com.njh.biubiu` 作用域及相关 Hook。
- 静态作用域收敛为 4 个包名。

## [1.0.6] - 2026-12-31

### Fixed

- 更正静态作用域说明：管理器仍可逐项取消勾选，不是只读锁。

## [1.0.5] - 2026-12-31

### Added

- 静态作用域元数据与运行时白名单一致性测试，单元测试共 15 项。

### Changed

- 迁移到 libxposed API 101 现代模块格式：`XposedModule` 入口、`core/compat` 兼容层、`staticScope=true` 与 `ScopePolicy` 二次校验。
- 移除 `api-82.jar`、`assets/xposed_init`、legacy 元数据与 `arrays.xml`。

## [1.0.4] - 2026-12-31

### Changed

- 精简 README。

## [1.0.3] - 2026-12-31

### Changed

- 统一重写项目文档与 GitHub 模板，补充 `local.properties.example`。

## [1.0.2] - 2026-12-31

### Changed

- 重写 README，新增“新增适配器”指南。

## [1.0.1] - 2026-12-31

### Changed

- 更换应用图标；明确版本管理规则。

## [1.0.0] - 2026-12-31

### Added

- 初始版本：合并云挂卡、AppShare、NewHook、OPPO 健康四个适配器。
- 纯原生信息页、自适应图标、Gradle 构建脚本、GitHub Actions CI、Issue / PR 模板与文档。
- 13 项 JUnit 单元测试，覆盖反射工具、AppShare 状态策略、NewHook 授权映射与 OPPO 健康配置解析。
