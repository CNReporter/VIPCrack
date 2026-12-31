# VIPCrack

[![Version](https://img.shields.io/badge/version-1.2.4-4B32C3.svg)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-8.1%2B-3DDC84.svg)](https://developer.android.com/about/versions/oreo)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

基于 LSPosed 与 libxposed API 102 的 Android 本地模块，以统一入口和独立适配器管理多个目标应用的客户端本地状态改写。主界面使用 SaltUI 3.1.0（Compose）实现，包含「主页」与「设置」两个底栏 Tab。

> 所有能力均为客户端本地状态重写，不提供服务端权益，不修改远程接口，也不绕过服务端校验。

## 项目信息

| 项目 | 值 |
| --- | --- |
| 包名 / 入口 | `com.fuck.vipcrack` / `com.fuck.vipcrack.VIPCrackEntry` |
| 当前版本 | 1.2.4（versionCode 26） |
| 系统 / ABI | Android 8.1+（API 27–35），仅 `arm64-v8a` |
| 框架 | libxposed API 102，现代模块格式，`staticScope=true` |
| 许可证 | [MIT](LICENSE) |

## 适配器

| 适配器 | 目标包名 | 实现 | 适配基准 | 能力 |
| --- | --- | --- | --- | --- |
| 云挂卡 | `com.boktime.steamx` | Java + arm64 原生 | `1.1.14` | 本地积分 `999999`、激活天数 `36500`、绿色“已激活”徽章 |
| AppShare | `info.muge.appshare` | 纯 Java | `6.0.1.beta.1`（426） | MMKV 会员 / 试用 / 永久标记、会员描述、用户序列化、广告冷却、体检雷达、归档概览、推送权益 |
| NewHook | `com.Lwely.vip` | 纯 Java | `3.1.8` | 仅管理器自身的授权状态与会员卡文案 |
| OPPO 健康 | `com.heytap.health` | 纯 Java | `6.14.4` | 表盘付费状态改为 `pay=2`；可选设备型号与请求头伪装 |

作用域固定为上述 4 个包名：`META-INF/xposed/scope.list` 静态声明候选列表，`ScopePolicy` 在运行时二次校验，清单外进程（包括 `com.njh.biubiu`）不会进入 Hook 分发。`staticScope=true` 不是只读锁，官方 LSPosed 管理器仍可逐项取消勾选；如需增减目标，必须同时修改 `scope.list`、`ScopePolicy`、入口分发与测试后重新构建。

## 工作原理

1. LSPosed 按 `META-INF/xposed/java_init.list` 加载唯一入口 `VIPCrackEntry`（继承 `XposedModule`）。
2. `onPackageReady()` 经 `ScopePolicy.supports()` 校验包名后分发到对应适配器，适配器各自隔离异常并经 `HookLog` 记录日志。
3. `core/compat` 把 `XC_MethodHook` 风格回调转换为 libxposed API 102 拦截链；`HookLog` 同时写入 Logcat 与 LSPosed 日志（tag `VIPCrack`）。每个适配器在 `install` 开头经 `TargetVersion.check` 比对目标版本，与适配基准不符时只记录 `target version mismatch` 告警，仍继续安装 Hook。
4. 云挂卡额外加载 `libyunguakacrack.so`：`dl_iterate_phdr` 等待 `libapp.so` 映射，输出其 ELF build-id，校验入口指令字后安装 arm64 内联 trampoline，按响应对象改写 `AppState` 的积分、激活天数、状态颜色与徽章文案。

## 界面

界面全部使用 SaltUI 3.1.0 原生组件，配色通过 `SaltDynamicColors` 直接取系统动态色（Material You，Android 12+；低版本回退 SaltUI 默认配色），代码位于 `app/src/main/java/com/fuck/vipcrack/ui/`：

- **主页**（`HomeScreen.kt`）：无独立标题栏。顶部为多彩信息框 `InfoBanner.kt`（模块名、运行时版本号、`LSPosed 本地模块` 与已适配数量；主色取 `SaltTheme.colors.highlight`，配色集中在 `InfoBannerColors`，信息框是唯一自绘例外文件），下方按 `AdaptedApps.kt` 展示 4 个适配软件卡片（软件名、包名、`适配版本 X.Y.Z` 与「已破解功能」）。
- **设置**（`SettingsScreen.kt`）：无独立标题栏。「外观」卡片包含跟随系统 / 亮色 / 暗色以及悬浮 / 经典底栏选择（偏好存本模块 `SharedPreferences`，跟随系统时实时响应系统深浅色）；「功能」卡片用 `ItemSwitcher` 控制隐藏桌面图标；「更新」卡片提供 `ItemButton` 检查并更新（匿名请求 GitHub 最新 Release，`YesNoDialog` 展示更新日志，应用内下载并调起系统安装器，失败均有中文提示）；「项目信息」展示模块名、运行时版本、包名、框架、作者、仓库与许可证。
- **底栏**（`MainActivity.kt`）：两种样式即时切换——悬浮为 `FloatingBottomBar`，经典为 SaltUI 原生 `BottomBar` + `BottomBarItem`，不透明底色与顶部分隔线采用参考色值（亮色 `#F8F8F8` / `#FAFAFA`，暗色 `#222222` / `#3C3C3C`，含底部导航栏安全区整条同色），未选中项亮色 `#C2C2C2`、暗色 `#838488`，选中项跟随系统主色；仅「主页」「设置」两项；设置页按系统返回键回主页。`edgeToEdge()` + 透明系统栏，图标明暗随当前主题切换。

## 构建

| 组件 | 版本 |
| --- | --- |
| JDK | 21（Java / Kotlin 编译目标 21） |
| Gradle / AGP | 9.5.0（Wrapper）/ 9.3.1 |
| Kotlin / Compose Multiplatform | 2.4.20 / 1.13.0 |
| SaltUI | `io.github.moriafly:salt-ui:3.1.0` |
| Material 3 | `org.jetbrains.compose.material3:material3:1.13.0`（SaltUI 已内置，仅用于读取系统动态配色方案） |
| Android SDK | Platform 37.1、Build-Tools 37.0.0 |
| NDK / CMake | `28.2.13676358` / `3.22.1` |

设置 `JAVA_HOME` 与 `ANDROID_HOME`（或复制 `local.properties.example` 为 `local.properties`），然后执行：

```bash
./gradlew clean testDebugUnitTest lintRelease assembleRelease   # Windows 用 gradlew.bat
```

- 单测共 21 项，覆盖反射工具、作用域元数据与白名单、目标版本匹配策略、AppShare 状态策略与字节重写、NewHook 授权映射、OPPO 健康配置解析与取值转换；设备端 Hook 效果需在 LSPosed 环境中验证。
- `lintRelease` 存在 error 时构建失败；libxposed API 以 `compileOnly` 引入，不打包进 APK。
- Release APK 位于 `app/build/outputs/apk/release/app-release.apk`；Debug 构建使用 `.debug` 后缀，可与 Release 并存。

## 签名与发布

Release 构建使用固定的项目发布密钥：CI 从 GitHub Secrets 注入，本地使用 `signing/` 下的密钥文件（不入库）或 `VIPCRACK_STORE_FILE`、`VIPCRACK_STORE_PASSWORD`、`VIPCRACK_KEY_ALIAS`、`VIPCRACK_KEY_PASSWORD` 环境变量，详见 [signing/README.md](signing/README.md)。缺少密钥时 `release` 构建回退 debug 签名，仅作编译检查。

- 签名身份：1.1.1 及更早为 debug 签名，1.1.2–1.1.8 为旧发布密钥，1.1.9 起为新发布密钥（旧密钥曾进入公开历史，已废弃）。跨身份升级需先卸载旧版，再在 LSPosed 中重新启用并勾选目标。
- [android-ci.yml](.github/workflows/android-ci.yml)：push 到 `main` 时运行单测、lint 与 Debug 构建，产物为 `VIPCrack-ci-debug`（不用于发布）。
- [release.yml](.github/workflows/release.yml)：推送 `vX.Y.Z` tag 时校验 tag 与 `versionName` 一致、`versionCode` 大于上一 tag，从 [CHANGELOG.md](CHANGELOG.md) 提取该版本小节作为 Release 说明，运行测试、lint、构建，校验签名指纹后发布 `VIPCrack-vX.Y.Z.apk` 与 `SHA256SUMS.txt`。

```bash
git tag -a vX.Y.Z -m "VIPCrack vX.Y.Z"
git push origin main vX.Y.Z
```

### 发版前真机检查

CI 只验证单测、lint、构建与签名，Hook 的运行时效果需在真机（`arm64-v8a`、LSPosed 2.x）手动确认后再打 tag：

1. 安装 Release APK，在 LSPosed 中启用 VIPCrack 并勾选四个目标，强停后重新打开。
2. 逐个目标验证：云挂卡积分与激活徽章；AppShare 会员标记；NewHook 会员卡；OPPO 健康免费表盘与型号伪装开关。
3. 执行 `adb logcat -s VIPCrack YunGuaKaCrack`，确认没有新增 `Hook FAILED`、`unexpected`、`not rewritten` 等失败日志。
4. 确认主页 / 设置两个 Tab、外观三档、悬浮 / 经典底栏切换、隐藏桌面图标开关与「检查并更新」流程可用。
5. 在 tag 说明或 CHANGELOG 对应版本中记录验证用的设备型号、Android 版本、LSPosed 版本与目标应用版本。

## 安装与使用

1. 安装 APK，需 Android 8.1+、`arm64-v8a` 及支持 libxposed API 102 的 LSPosed 2.x（官方 2.2.3 已验证）。
2. 在 LSPosed 中启用 VIPCrack 并保持目标应用为勾选状态，然后强制停止并重新打开目标应用；仍提示未激活时重启设备。
3. 打开 VIPCrack 的「设置 → 功能」，可用「隐藏桌面图标」开关隐藏或恢复桌面入口：隐藏仅禁用 `LauncherActivity` 别名，始终启用的 `ModuleInfoActivity`（`ACTION_MAIN` + `CATEGORY_INFO`）让 LSPosed、系统设置等仍可通过启动 Intent 打开模块，且不会在桌面显示图标；隐藏后不再常驻通知。
4. 需要恢复桌面图标时，从 LSPosed、系统设置等入口打开 VIPCrack，或执行 `adb shell am start -n com.fuck.vipcrack/.ui.MainActivity` 后在「设置」中恢复。

## OPPO 健康配置

首次进入 `com.heytap.health` 进程时会以目标应用权限创建 `/data/user/0/com.heytap.health/files/heytap_fuck_headers.txt`：

```properties
deviceModel=OWW261
skuCode=OWW261/00000011
```

- 每行 `key=value` 写入商店请求头 `TreeMap`；`enabled=false`（或 `0`、`off`、`no`）只关闭设备型号伪装，表盘解锁仍生效。
- H5 设备信息使用同路径的 `heytap_fuck_cfg.txt`，键名对应 `p0.a` 返回 Bean 的 setter，例如 `deviceModel`、`firmwareVersion`。
- 两份配置的读取顺序均为：私有 `files/`、设备保护存储 `files/`、`/sdcard/Android/data/com.heytap.health/files/`，使用第一个包含有效配置项的文件。

## 日志与排查

```bash
adb logcat -s VIPCrack        # Java 层统一 tag
adb logcat -s YunGuaKaCrack   # 云挂卡原生层
```

| 现象 | 排查 |
| --- | --- |
| LSPosed 提示未激活 | 确认 LSPosed 支持 API 102、模块已启用；强停目标应用或重启设备 |
| 云挂卡无变化 / 闪退 | 确认 `arm64-v8a`；对比 `YunGuaKaCrack` 的 `libapp build-id`、`learned Dart String cid` 是否变化，以及是否报入口指令不匹配 |
| 适配器部分失效 | 查看 `[AppShare]` / `[NewHook]` / `[HeytapHealth]` 中的 `target version mismatch` 与 `Hook FAILED`，通常为目标版本变化 |
| 桌面图标找不到 | 从 LSPosed / 系统设置打开 VIPCrack，或 `adb shell am start -n com.fuck.vipcrack/.ui.MainActivity` 后恢复 |
| 构建提示缺少 NDK / CMake | 安装上表版本，或同步修改 `app/build.gradle` |

## 限制

- 适配依赖目标应用的版本、混淆名或原生偏移，目标升级后可能失效；未命中的 Hook 会跳过并记录日志。
- 仅支持 `arm64-v8a`；不支持 libxposed API 102 的框架无法加载。
- 只改写本地状态，不提供任何服务端权益。
- 不联网、不统计、无账号；日志仅输出到 Logcat 与 LSPosed 日志。

## 新增适配器

1. 在 `module/` 新增适配器类，暴露包名常量与 `install(...)`，封装全部目标相关逻辑。
2. 同步更新 `scope.list`、`ScopePolicy`、`ScopePolicyTest` 与 `VIPCrackEntry.dispatch()`。
3. 原生 Hook 放入 `cpp/`，仅限 `arm64-v8a`，具备入口校验与失败回退。
4. 为纯逻辑补充 JUnit 测试；如需在主页展示，把软件加入 `ui/AdaptedApps.kt` 的数据源（版本号取自适配器公开的 `TARGET_VERSION_NAME`）。
5. 更新 README、`CHANGELOG.md`，按 MINOR 递增版本。

## 版本与更新日志

版本号遵循 SemVer，唯一来源为 `app/build.gradle` 的 `versionCode`（每次严格 +1）与 `versionName`，发布 tag 为 `vX.Y.Z`。每次变更同步更新版本、README 当前版本与 `CHANGELOG.md`。

更新日志简约凝练，每条只写结果；每版保留完整的 `## [X.Y.Z] - YYYY-MM-DD` 小节，tag 发布时该小节原样写入 GitHub Release 说明。完整规则见 [CONTRIBUTING.md](CONTRIBUTING.md)，安全问题按 [SECURITY.md](SECURITY.md) 报告。

## 许可证

[MIT](LICENSE) © 2026 Leon
