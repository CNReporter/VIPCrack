# VIPCrack

一个轻量、无额外依赖的 **LSPosed 模块**，把云挂卡、AppShare、NewHook 与 OPPO 健康
四个本地模块合并为单一入口。

- **模块名**：VIPCrack
- **包名**：`com.fuck.vipcrack`
- **入口**：`com.fuck.vipcrack.VIPCrackEntry`
- **最低版本**：Android 8.1（API 27）
- **目标版本**：Android 15（API 35）
- **当前版本**：1.0.1（versionCode 2）
- **许可证**：MIT

> 所有能力都是**客户端本地状态重写**，只影响本机显示或本地判定，不提供服务端
> 权益，也不修改服务端接口。

> **与已有 HookVip 的区分**：本工程独立使用包名 `com.fuck.vipcrack`、应用名
> `VIPCrack`、入口 `com.fuck.vipcrack.VIPCrackEntry` 和日志 tag `VIPCrack`，可与
> 设备上已有的 `com.fuck.hookvip` 并存，不共享安装身份，也不会修改或接管旧模块。

## 功能

| 模块 | 作用域（包名） | 实现 | 适配与说明 |
| --- | --- | --- | --- |
| 云挂卡 | `com.boktime.steamx` | Java 入口 + arm64 原生库 | 本地积分显示固定为 999999；校验 `libapp.so + 0x65a84c` 的 RxInt setter 首字后安装内联 trampoline。仅支持 `arm64-v8a`，不触碰远程兑换请求。 |
| AppShare | `info.muge.appshare` | 纯 Java | 适配 `6.0.1.beta.1`（versionCode 426）。覆盖 MMKV 中的 VIP / 试用 / 永久标记、会员描述、序列化用户对象、广告冷却、体检雷达、归档概览与推送权益。 |
| NewHook | `com.Lwely.vip`、`com.njh.biubiu` | 纯 Java | 兼容 `3.1.8` / `3.1.2`。在 NewHook 管理器进程内改写授权状态与会员卡文案；在 `com.njh.biubiu` 宿主中捕获嵌入模块的类加载器后安装同一组 hook。 |
| OPPO 健康 | `com.heytap.health` | 纯 Java | 适配 `6.13.2`。在表盘详情、基础表盘 Bean、下载任务与映射阶段统一将付费状态改为 `pay=2`（免费）。附带可关闭的设备型号 / 请求头伪装。 |

模块**只处理以上五个包名**：

```java
com.boktime.steamx
info.muge.appshare
com.Lwely.vip
com.njh.biubiu
com.heytap.health
```

作用域同时写在 `app/src/main/res/values/arrays.xml` 与入口白名单中，LSPosed 无法
把 hook 注入到列表之外的普通应用进程（`com.Lwely.vip` 的类加载器是在被授权的
`com.njh.biubiu` 宿主进程内由代码捕获的，不是额外作用域）。

## 工作原理

1. LSPosed 读取 `assets/xposed_init`，加载 `VIPCrackEntry`。
2. `VIPCrackEntry.handleLoadPackage` 精确匹配五个包名之一，再分发到对应模块；每个
   模块独立 `try/catch`，单个 hook 失败不会阻断其他模块。
3. 云挂卡：入口调用 `System.loadLibrary("yunguakacrack")`。构造函数启动工作线程，
   通过 `dl_iterate_phdr` 等待 `libapp.so` 映射，确认首字
   `0xa9bf79fd` 后用 16 字节 trampoline 替换 setter 入口，并在原 4 条指令重放后
   跳回 `+0x65a85c`。`AppState.field_df` 由原代码的三处写回调用学习，之后把该
   RxInt 的写入值改为 `999999 << 1`（Dart Smi）。
4. AppShare：按 MMKV 原生方法与稳定 key 重写持久化标记，再对 Bean 构造、序列化与
   本地权益计算点做精确 hook。
5. NewHook：先按原名/混淆名双候选安装授权 hook；`com.njh.biubiu` 进程钩住
   `ClassLoader.loadClass`，捕获加载 `com.Lwely.vip.*` 的独立 class loader 后安装
   到真实类上，并用 `WeakHashMap + ThreadLocal` 防止重复安装与重入。
6. OPPO 健康：统一 `pay` / `payStatus` getter 与 setter 为 2，使 `isNoPay` 为
   false，并改写服务端映射结果为免费；商店页面模型伪装与请求头注入为独立可选层。

## 目录结构

```text
VIPCrack/
├─ app/
│  ├─ build.gradle
│  ├─ proguard-rules.pro
│  ├─ libs/api-82.jar                # Xposed API（仅编译期）
│  └─ src/
│     ├─ main/
│     │  ├─ AndroidManifest.xml
│     │  ├─ assets/xposed_init
│     │  ├─ cpp/
│     │  │  ├─ CMakeLists.txt
│     │  │  ├─ yunguakacrack.cpp     # 云挂卡原生 Hook
│     │  │  └─ rx_relay.S            # arm64 trampoline
│     │  ├─ java/com/fuck/vipcrack/
│     │  │  ├─ VIPCrackEntry.java     # 唯一入口与包名白名单
│     │  │  ├─ core/HookLog.java     # 统一日志（Logcat + Xposed）
│     │  │  ├─ core/Reflect.java
│     │  │  ├─ module/YunGuaKaHook.java
│     │  │  ├─ module/AppShareHook.java
│     │  │  ├─ module/NewHookPatcher.java
│     │  │  ├─ module/HeytapHealthHook.java
│     │  │  └─ ui/MainActivity.java  # 无第三方依赖的信息页
│     │  └─ res/                     # 字符串、作用域数组、主题、自适应图标
│     └─ test/java/com/fuck/vipcrack/ # JUnit 策略与反射测试
├─ .github/                          # CI、Issue 与 PR 模板
├─ build.gradle / settings.gradle / gradle.properties
├─ gradlew / gradlew.bat / gradle/wrapper/
├─ CHANGELOG.md
├─ CONTRIBUTING.md
├─ SECURITY.md
└─ README.md
```

## 构建

### 环境

| 组件 | 版本 |
| --- | --- |
| JDK（Gradle / lint 运行时） | 21（源码兼容级别为 17） |
| Gradle | 9.5.0（仓库自带 wrapper） |
| Android Gradle Plugin | 9.3.1 |
| Android SDK Platform | 36 |
| Build-Tools | 36.0.0 |
| NDK | `28.2.13676358` |
| CMake | `3.22.1` |

设置 `JAVA_HOME` 与 `ANDROID_HOME`（或 `ANDROID_SDK_ROOT`）。如果使用
`local.properties`，请从 `local.properties.example` 复制并按本机路径修改；该文件
不会入库。

### 命令

Linux / macOS：

```bash
chmod +x gradlew
./gradlew clean testDebugUnitTest assembleRelease lintRelease
```

Windows：

```powershell
.\gradlew.bat clean testDebugUnitTest assembleRelease lintRelease
```

若全局 `~/.gradle/gradle.properties`（Windows 通常是
`%GRADLE_USER_HOME%\gradle.properties`）通过 `org.gradle.java.home` 固定了旧 JDK，
即使 `JAVA_HOME` 指向 JDK 21，Gradle 仍可能使用旧 JDK，导致 lint 抛出
`NoSuchMethodError: List.removeLast`。先确认 `JAVA_HOME` 指向 JDK 21，再在命令中
显式覆盖 Gradle 运行时；不需要修改全局配置：

```powershell
.\gradlew.bat "-Dorg.gradle.java.home=$env:JAVA_HOME" clean testDebugUnitTest assembleRelease lintRelease
```

`testDebugUnitTest` 只运行 JVM 单元测试，覆盖反射工具与各模块的纯策略逻辑；
`lintRelease` 在存在 lint error 时失败。设备上的目标应用 hook 效果仍需在 LSPosed
环境中验证。

产物位置：

```text
app/build/outputs/apk/release/app-release.apk
```

Debug 构建会额外使用 `com.fuck.vipcrack.debug` 作为 applicationId，避免与 Release
覆盖安装冲突：

```bash
./gradlew assembleDebug
```

### 签名说明

仓库**不包含**任何发布密钥。`release` 构建类型默认复用 Android SDK 自动生成的
debug keystore，产物可直接本地安装测试。若要发布，请在
`app/build.gradle` 中配置自己的 `signingConfigs.release`，并通过环境变量或未入库的
`key.properties` 提供密码；不要提交 keystore / 密码。

## 安装与启用

1. 安装 APK（LSPosed 建议 1.9+，模块声明 `xposedminversion=93`）。
2. 打开 **VIPCrack**，核对信息页列出的五个作用域包名。
3. 在 LSPosed 管理器中启用 VIPCrack，并确认作用域勾选：
   - 云挂卡 `com.boktime.steamx`
   - AppShare `info.muge.appshare`
   - NewHook `com.Lwely.vip` 与目标宿主 `com.njh.biubiu`
   - OPPO 健康 `com.heytap.health`
4. 强制停止对应目标应用后重新打开；如果 LSPosed 仍显示“模块未激活”，重启设备。
5. 打开目标应用，进入对应功能即可。云挂卡必须运行在 `arm64-v8a` 设备上。

## 日志与排查

所有 Java 日志使用统一 tag `VIPCrack`，消息前缀标明模块：

```text
VIPCrack: [Entry] dispatching com.heytap.health process=com.heytap.health
VIPCrack: [AppShare] ...
VIPCrack: [NewHook] ...
VIPCrack: [HeytapHealth] ...
```

过滤命令：

```bash
adb logcat -s VIPCrack
```

云挂卡原生层日志 tag 为 `YunGuaKaCrack`：

```bash
adb logcat -s YunGuaKaCrack
```

也可以在 LSPosed 日志中搜索 `VIPCrack:`。高频 hook 使用 `HookLog.limited` 最多输出
6 次，避免刷屏。

| 现象 | 排查方向 |
| --- | --- |
| LSPosed 列表显示未激活 | 确认已勾选对应作用域；强制停止目标应用；仍无效则重启设备。 |
| 云挂卡没有变化 | 确认设备为 arm64；查看 `YunGuaKaCrack` 日志是否出现 `unexpected Rx setter word`（目标 `libapp.so` 版本已变化）。 |
| AppShare 部分功能未解锁 | 查看 `[AppShare]` 下哪个 key 报 `hook FAILED`，多为目标应用版本/混淆变化。 |
| NewHook 宿主内无效 | 确认 `com.njh.biubiu` 也在作用域；查看是否出现 `captured NewHook module loader`。首次加载模块前无类可 Hook 属正常。 |
| OPPO 健康无效果或闪退 | 确认版本为 6.13.2；查看 `[HeytapHealth]` 的 `hook FAILED` / `HEADERCFG` 日志。 |
| 构建失败找不到 NDK/CMake | 安装上文指定版本，或同步修改 `app/build.gradle` 中的 `ndkVersion` / `externalNativeBuild.cmake.version`。 |

## OPPO 健康可选配置

模块首次进入 `com.heytap.health` 进程时，会以目标应用 uid 自动创建：

```text
/data/user/0/com.heytap.health/files/heytap_fuck_headers.txt
```

默认内容：

```properties
deviceModel=OWW261
skuCode=OWW261/00000011
```

读取顺序为应用私有 `files/`、设备保护存储 `files/`、以及
`/sdcard/Android/data/com.heytap.health/files/heytap_fuck_headers.txt`（优先使用
第一个可读且非空的文件）。每行 `key=value` 会写入商店请求头 TreeMap。加入
`enabled=false`（也支持 `0` / `off` / `no`）只关闭模型伪装，表盘解锁仍然生效。

H5 商店设备信息可通过 `files/heytap_fuck_cfg.txt`（同样支持上述三处路径）配置，
键名对应 `p0.a` 返回 Bean 的 setter，例如：

```properties
deviceModel=OWW261
firmwareVersion=1.0.0
```

配置文件由目标应用自身权限读取，不需要 root 或外部存储权限。

## 兼容性与限制

- **版本敏感**：AppShare、NewHook、OPPO 健康的 hook 依赖目标版本的类名、混淆名
  或字段；云挂卡依赖特定 `libapp.so` 的指令偏移。目标应用升级后可能失效，模块
  会安全跳过未命中的 hook，并把原因写入日志。
- **仅 arm64-v8a**：APK 只打包 `lib/arm64-v8a/libyunguakacrack.so`；其他 ABI 上
  AppShare / NewHook / OPPO 健康仍可工作，但云挂卡原生加载会失败并记录日志。
- **只改本地状态**：不会绕过服务端校验，不会解锁任何需要服务端授权的功能，不会
  修改远程接口的返回结果。
- **签名一致性**：覆盖安装必须使用与已安装版本相同的签名；切换签名前先卸载旧版
  并重新在 LSPosed 中启用作用域。
- **不收集数据**：模块不含联网、统计或账号逻辑；所有日志只输出到 Logcat 与
  LSPosed 日志。

## 版本管理

本项目遵循 [Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)。**每次更新都必须升级版本号**，
不得沿用上一版的 `versionCode` 或 `versionName`。

- **MAJOR（主版本）**：存在不向后兼容的变更，例如包名 / 入口 / 作用域语义变化、删除或
  重命名已有适配能力、提高最低 Android 版本。
- **MINOR（次版本）**：向后兼容地新增能力，例如新增目标应用或作用域、新增可选配置、
  增加对新目标版本的适配且不破坏原有用法。
- **PATCH（修订版本）**：向后兼容的问题修复与维护更新，例如修复 hook 失败路径、纠正适配
  细节、更新图标 / 文案 / 构建配置 / 文档。
- 预发布可写成 `1.1.0-beta.1`、`1.1.0-rc.1`，但正式发布仍需使用完整的
  `MAJOR.MINOR.PATCH`。
- `versionCode` 必须是正整数，每次发布严格加 1，不得回退或复用；`versionName` 必须是
  合法 SemVer，且不得比上一版倒退。
- 唯一的发布版本来源是 `app/build.gradle` 中的 `versionCode` 与 `versionName`。每次改动
  都要同步更新本文件的“当前版本”和 [CHANGELOG.md](CHANGELOG.md) 对应条目；发布标签
  使用 `vX.Y.Z`。
- Debug 构建附加 `.debug` applicationId 与 `-debug` versionName 后缀，不改变正式版本号。

示例：修复 OPPO 健康适配细节并调整图标 → `1.0.1`（versionCode +1）；新增一个目标应用
适配 → `1.1.0`；调整包名导致无法覆盖安装 → `2.0.0`。

## 开发与贡献

欢迎提交适配新版本、修复兼容性问题的 PR。请先阅读
[CONTRIBUTING.md](CONTRIBUTING.md)；变更记录见 [CHANGELOG.md](CHANGELOG.md)；
安全问题按 [SECURITY.md](SECURITY.md) 私下报告。

核心约束：

- 新增或修改 hook 必须独立容错，统一使用 `HookLog`。
- 作用域唯一来源是 `arrays.xml`，并需与 `VIPCrackEntry` 白名单同步。
- 原生代码只针对 `arm64-v8a`，修改偏移/校验字时同步更新 README 与 CHANGELOG。
- 修改纯策略逻辑（状态映射、配置解析、字节重写等）时同步补充 JUnit 测试。
- 每次更新至少递增 PATCH，并同步修改 `app/build.gradle` 的 `versionCode` / `versionName`、
  本文件“当前版本”与 `CHANGELOG.md`；具体规则见上方“版本管理”。
- 不提交 keystore、`key.properties`、`local.properties` 或构建产物。

## 许可证

[MIT](LICENSE) © 2026 VIPCrack contributors
