# VIPCrack

[![Version](https://img.shields.io/badge/version-1.0.2-4B32C3.svg)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-8.1%2B-3DDC84.svg)](https://developer.android.com/about/versions/oreo)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

VIPCrack 是一个基于 LSPosed / Xposed API 的 Android 本地模块，将多个目标应用的客户端状态适配集中到同一个模块中。项目采用统一入口、精确作用域匹配和独立适配器结构，便于维护现有能力并持续扩展新的目标应用。

当前版本内置云挂卡、AppShare、NewHook 与 OPPO 健康适配器，适配器清单可按需扩展。

> 本项目的所有能力均为客户端本地状态重写，不提供服务端权益，也不修改远程接口或绕过服务端校验。

## 项目信息

| 项目 | 说明 |
| --- | --- |
| 应用名称 | VIPCrack |
| 包名 | `com.fuck.vipcrack` |
| 模块入口 | `com.fuck.vipcrack.VIPCrackEntry` |
| 当前版本 | 1.0.2（versionCode 3） |
| 最低系统 | Android 8.1（API 27） |
| 目标版本 | Android 15（API 35） |
| 支持 ABI | `arm64-v8a` |
| 框架声明 | Xposed API 82 编译；`xposedminversion=93` |
| 许可证 | [MIT](LICENSE) |

## 特性

- **单一模块入口**：一个 LSPosed 模块统一加载和管理所有适配器。
- **精确作用域**：仅向已声明并注册的包名分发 Hook，未命中时直接返回。
- **独立适配器**：每个目标应用的 Hook 逻辑相互隔离，单个 Hook 失败不会中断其他适配器或进程初始化。
- **原生与 Java 结合**：支持纯 Java Hook，也支持按需携带 `arm64-v8a` 原生 Hook 库。
- **本地状态优先**：不包含账号系统、联网上报或统计逻辑，日志仅写入 Logcat 与 LSPosed 日志。
- **面向扩展**：通过注册新适配器接入其他目标应用，新增适配按 SemVer 作为向后兼容能力发布。

## 当前内置适配器

下表列出当前版本已经实现并验证的目标应用；项目结构不将适配范围限制在这四类目标之内。

| 适配器 | 作用域包名 | 实现方式 | 适配基准 | 能力概要 |
| --- | --- | --- | --- | --- |
| 云挂卡 | `com.boktime.steamx` | Java + arm64 原生库 | `libapp.so` 入口签名匹配 | 重写本地积分显示为 `999999`；不修改远程兑换请求。 |
| AppShare | `info.muge.appshare` | 纯 Java | `6.0.1.beta.1`（versionCode 426） | 覆盖 MMKV 会员 / 试用 / 永久标记、会员描述、序列化用户对象、广告冷却、体检雷达、归档概览与推送权益的本地判定。 |
| NewHook | `com.Lwely.vip`、`com.njh.biubiu` | 纯 Java | `3.1.8` / `3.1.2` | 在管理器进程改写授权状态与会员卡文案；在宿主进程中捕获嵌入模块的类加载器并安装同一组 Hook。 |
| OPPO 健康 | `com.heytap.health` | 纯 Java | `6.13.2` | 在表盘详情、基础表盘 Bean、下载任务与映射阶段统一将付费状态改为 `pay=2`（免费）；另提供可关闭的设备型号与请求头伪装。 |

### 作用域

LSPosed 推荐作用域来自 `app/src/main/res/values/arrays.xml` 的 `xposed_scope`，模块入口会再次精确匹配适配器声明的包名。当前版本的完整作用域为：

```text
com.boktime.steamx
info.muge.appshare
com.Lwely.vip
com.njh.biubiu
com.heytap.health
```

未在清单中的包不会进入 Hook 分发流程。`com.Lwely.vip` 的类加载器是在已授权的 `com.njh.biubiu` 宿主进程内由代码捕获的，因此管理器与宿主两个包都需要列入作用域。

## 工作原理

1. LSPosed 读取 `assets/xposed_init`，加载唯一入口 `com.fuck.vipcrack.VIPCrackEntry`。
2. `VIPCrackEntry.handleLoadPackage()` 校验当前包名，再分发到对应的适配器；适配器内部与入口均设有异常隔离，失败原因写入统一日志。
3. 各适配器按目标应用特点安装 Hook：
   - **云挂卡**：加载 `libyunguakacrack.so`，通过 `dl_iterate_phdr` 等待目标 `libapp.so` 映射；校验入口指令字后安装 `arm64` 内联 trampoline，并在原指令重放后跳回，最终重写本地 `RxInt` 写入值。
   - **AppShare**：通过 MMKV 原生方法与稳定 key 重写持久化标记，再对 Bean 构造、序列化与本地权益计算点做精确 Hook。
   - **NewHook**：在管理器进程按原名 / 混淆名双候选安装授权与界面 Hook；在 `com.njh.biubiu` 进程中监视类加载器，捕获加载 `com.Lwely.vip.*` 的独立类加载器后安装同一组 Hook，并使用 `WeakHashMap` 与 `ThreadLocal` 防止重复安装和重入。
   - **OPPO 健康**：统一 `pay` / `payStatus` 的 getter 与 setter，使本地免费判定生效，并改写服务端映射的本地处理结果；设备型号与请求头伪装为独立可关闭层。

## 目录结构

```text
VIPCrack/
├─ app/
│  ├─ build.gradle
│  ├─ proguard-rules.pro
│  ├─ libs/api-82.jar                    # Xposed API，仅编译期使用
│  └─ src/
│     ├─ main/
│     │  ├─ AndroidManifest.xml
│     │  ├─ assets/xposed_init
│     │  ├─ cpp/
│     │  │  ├─ CMakeLists.txt
│     │  │  ├─ yunguakacrack.cpp         # 云挂卡原生 Hook
│     │  │  └─ rx_relay.S                # arm64 trampoline
│     │  ├─ java/com/fuck/vipcrack/
│     │  │  ├─ VIPCrackEntry.java        # 入口、作用域校验与分发
│     │  │  ├─ core/                     # HookLog、Reflect
│     │  │  ├─ module/                   # 各目标应用适配器
│     │  │  └─ ui/MainActivity.java      # 模块信息页
│     │  └─ res/                         # 字符串、作用域数组、主题与自适应图标
│     └─ test/java/com/fuck/vipcrack/    # JUnit 单元测试
├─ .github/                              # CI、Issue 与 PR 模板
├─ gradle/wrapper/                       # Gradle 9.5.0 Wrapper
├─ build.gradle / settings.gradle / gradle.properties
├─ gradlew / gradlew.bat
├─ CHANGELOG.md
├─ CONTRIBUTING.md
├─ SECURITY.md
└─ README.md
```

## 构建

### 环境要求

| 组件 | 版本 |
| --- | --- |
| JDK（Gradle / lint 运行时） | 21（Java 源码兼容级别 17） |
| Gradle | 9.5.0（由仓库内 Wrapper 提供） |
| Android Gradle Plugin | 9.3.1 |
| Android SDK Platform | 36 |
| Build-Tools | 36.0.0 |
| NDK | `28.2.13676358` |
| CMake | `3.22.1` |

请将 `JAVA_HOME` 指向 JDK 21，并设置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`。也可以从 `local.properties.example` 复制生成 `local.properties` 并填写本机 SDK 路径；该文件不会提交到仓库。

### 构建命令

Linux / macOS：

```bash
chmod +x gradlew
./gradlew clean testDebugUnitTest assembleRelease lintRelease
```

Windows：

```powershell
.\gradlew.bat clean testDebugUnitTest assembleRelease lintRelease
```

`testDebugUnitTest` 运行 JVM 单元测试，覆盖反射工具、AppShare 策略与字节重写、NewHook 授权映射和 OPPO 健康配置解析；`lintRelease` 在存在 lint error 时使构建失败。设备上的实际 Hook 效果仍需在对应 LSPosed 环境中验证。

### 产物与签名

Release APK 输出路径：

```text
app/build/outputs/apk/release/app-release.apk
```

Debug 构建会额外使用 `com.fuck.vipcrack.debug` 作为 applicationId，并附加 `-debug` 版本后缀，可与 Release 并存：

```bash
./gradlew assembleDebug
```

仓库不包含任何发布密钥。当前 `release` 构建类型默认使用 Android SDK 自动生成的 debug keystore，仅用于本地安装测试。正式分发前请在 `app/build.gradle` 中配置独立的 `signingConfigs.release`，并通过环境变量或未入库的 `key.properties` 提供密码；不要提交 keystore、密码或 `local.properties`。

## 安装与使用

1. 安装 VIPCrack APK。运行环境需为 Android 8.1 及以上、`arm64-v8a` 设备，并具备可加载该模块的 LSPosed 环境（框架 API 满足 `xposedminversion=93`）。
2. 打开 **VIPCrack** 信息页，确认当前版本与适配器作用域。
3. 在 LSPosed 管理器中启用 VIPCrack，并按需勾选目标应用对应的作用域；可参考上文的完整作用域列表。
4. 强制停止对应目标应用后重新打开。若 LSPosed 仍显示模块未激活，请重启设备。
5. 打开目标应用并进入对应功能。若只使用部分适配器，可仅启用其对应作用域。

## 新增适配器

当前入口采用显式注册方式，由 `arrays.xml` 与 `VIPCrackEntry` 共同维护作用域和分发关系。需要接入其他目标应用时，按以下步骤新增适配器即可，无需改变模块的基础结构：

1. 在 `app/src/main/java/com/fuck/vipcrack/module/` 下新增适配器类（例如 `XxxHook.java`），暴露目标包名常量和 `install(...)` 入口；将目标相关的 Hook 逻辑封装在适配器内部。
2. 在 `app/src/main/res/values/arrays.xml` 的 `xposed_scope` 中加入实际需要注入的包名，避免添加无关进程。
3. 在 `VIPCrackEntry` 的 `isSupported()` 与 `handleLoadPackage()` 中注册包名到适配器的映射，并确保与 `arrays.xml` 一致。
4. 如目标需要原生 Hook，将代码放入 `cpp/`，限定支持的 ABI，并加入版本或指令签名校验与失败回退；不要把原生偏移硬编码到 Java 层。
5. 为状态映射、配置解析、字节重写等纯逻辑补充 JVM 单元测试，并运行完整的 Gradle 校验。
6. 如需在信息页展示新适配器，同步更新 `ui/MainActivity.java` 与 `res/values/strings.xml`，然后更新 README 适配器表与 `CHANGELOG.md`。

每个适配器必须使用 `HookLog` 输出日志并独立处理异常。新增适配器属于向后兼容能力，版本号按 SemVer 提升 MINOR 位。

## 可选配置（OPPO 健康）

以下配置仅作用于 `com.heytap.health` 适配器。模块首次进入目标进程时，会以目标应用自身 uid 创建：

```text
/data/user/0/com.heytap.health/files/heytap_fuck_headers.txt
```

默认内容：

```properties
deviceModel=OWW261
skuCode=OWW261/00000011
```

读取顺序为应用私有 `files/`、设备保护存储 `files/`、以及 `/sdcard/Android/data/com.heytap.health/files/heytap_fuck_headers.txt`，优先使用第一个可读且非空的文件。每行 `key=value` 会写入商店请求头 `TreeMap`。在配置中加入 `enabled=false`（也支持 `0`、`off`、`no`）可只关闭设备型号伪装，表盘本地解锁仍然生效。

H5 商店设备信息可通过 `files/heytap_fuck_cfg.txt`（支持相同的三处路径）配置，键名对应 `p0.a` 返回 Bean 的 setter，例如：

```properties
deviceModel=OWW261
firmwareVersion=1.0.0
```

配置文件由目标应用自身权限读取，不需要 root 或额外存储权限。

## 日志与排查

Java 层统一使用日志 tag `VIPCrack`，消息前缀标明适配器：

```text
VIPCrack: [Entry] dispatching com.heytap.health process=com.heytap.health
VIPCrack: [AppShare] ...
VIPCrack: [NewHook] ...
VIPCrack: [HeytapHealth] ...
```

过滤命令：

```bash
adb logcat -s VIPCrack
adb logcat -s YunGuaKaCrack   # 云挂卡原生层日志
```

也可以在 LSPosed 日志中搜索 `VIPCrack:`。

| 现象 | 排查方向 |
| --- | --- |
| LSPosed 显示模块未激活 | 确认已勾选对应作用域并强制停止目标应用；仍无效时重启设备。 |
| 云挂卡没有变化 | 确认设备为 `arm64-v8a`；查看 `YunGuaKaCrack` 日志是否提示入口指令或偏移不匹配，目标 `libapp.so` 可能已更新。 |
| AppShare 部分功能未解锁 | 查看 `[AppShare]` 中哪个 Hook 报 `FAILED`，通常是目标应用版本或混淆结构变化。 |
| NewHook 宿主内无效 | 确认 `com.njh.biubiu` 也在作用域中，并查看是否出现类加载器捕获日志；嵌入模块尚未加载时没有可 Hook 的类属于正常情况。 |
| OPPO 健康无效果或异常 | 确认目标版本为 `6.13.2`；查看 `[HeytapHealth]` 的 `Hook FAILED` 与配置日志。 |
| 构建提示缺少 NDK / CMake | 安装上文指定版本，或同步修改 `app/build.gradle` 中的 `ndkVersion` 与 CMake 版本。 |

## 兼容性与限制

- **版本敏感**：AppShare、NewHook 与 OPPO 健康的 Hook 依赖目标版本的类名、混淆名或字段；云挂卡依赖特定 `libapp.so` 的指令偏移。目标应用升级后适配可能失效，模块会跳过未命中的 Hook 并记录原因。
- **仅 `arm64-v8a`**：APK 仅打包 `lib/arm64-v8a/libyunguakacrack.so`，原生 Hook 与内联 trampoline 也只针对该架构实现。
- **只修改本地状态**：不会提供服务端权益，不会绕过服务端校验，也不会解锁任何需要服务端授权的能力。
- **签名一致**：覆盖安装必须使用与已安装版本相同的签名；更换签名前需卸载旧版并重新在 LSPosed 中启用作用域。
- **不收集数据**：模块不包含联网、统计或账号逻辑，日志仅输出到 Logcat 与 LSPosed 日志。

## 版本管理

本项目遵循 [Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)，版本号的唯一来源为 `app/build.gradle` 中的 `versionCode` 与 `versionName`。

- **MAJOR**：不向后兼容的变更，例如包名、入口或作用域语义变化，删除或重命名已有适配器，或提高最低 Android 版本。
- **MINOR**：向后兼容地新增能力，例如新增目标应用适配器、新增可选配置，或增加对新目标版本的适配且不破坏原有用法。
- **PATCH**：向后兼容的修复与维护更新，例如修复 Hook 失败路径、纠正适配细节，或更新图标、文案、构建配置与文档。
- 每次更新必须递增 `versionCode`（严格加 1，不得回退或复用）并更新合法的 SemVer `versionName`；发布标签使用 `vX.Y.Z`。预发布可使用 `1.1.0-beta.1`、`1.1.0-rc.1` 等形式，正式发布仍需使用完整的 `MAJOR.MINOR.PATCH`。
- 每次更新需同步修改 `app/build.gradle`、本文件的“当前版本”和 [CHANGELOG.md](CHANGELOG.md)。Debug 构建附加 `.debug` applicationId 与 `-debug` 版本后缀，不改变正式版本号。

## 贡献与安全

欢迎适配新版本、新增目标应用和修复兼容性问题。提交前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)，变更记录见 [CHANGELOG.md](CHANGELOG.md)；安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

核心约束：

- 新增或修改 Hook 必须独立容错，并统一使用 `HookLog`。
- 作用域来源 `arrays.xml` 必须与 `VIPCrackEntry` 的包名白名单和分发逻辑保持同步。
- 原生代码只针对 `arm64-v8a`；修改偏移或校验字时同步更新适配器说明、README 与 CHANGELOG。
- 修改状态映射、配置解析、字节重写等纯逻辑时同步补充 JUnit 测试。
- 不提交 keystore、`key.properties`、`local.properties` 或构建产物。

## 许可证

[MIT](LICENSE) © 2026 VIPCrack contributors
