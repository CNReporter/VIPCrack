# VIPCrack

[![Version](https://img.shields.io/badge/version-1.1.2-4B32C3.svg)](CHANGELOG.md)
[![Android](https://img.shields.io/badge/Android-8.1%2B-3DDC84.svg)](https://developer.android.com/about/versions/oreo)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

VIPCrack 是一个基于 LSPosed 与 libxposed API 102 的 Android 本地模块，将多个目标应用的客户端状态适配集中到同一个模块中。项目采用现代模块格式、静态声明的候选作用域、统一入口和独立适配器结构，并在应用信息页提供隐藏 / 恢复桌面图标的开关。

> 本项目的所有能力均为客户端本地状态重写，不提供服务端权益，也不修改远程接口或绕过服务端校验。

## 项目信息

| 项目 | 说明 |
| --- | --- |
| 应用名称 | VIPCrack |
| 包名 | `com.fuck.vipcrack` |
| 模块入口 | `com.fuck.vipcrack.VIPCrackEntry` |
| 当前版本 | 1.1.2（versionCode 10） |
| 最低系统 | Android 8.1（API 27） |
| 目标版本 | Android 15（API 35） |
| 支持 ABI | `arm64-v8a` |
| 框架声明 | libxposed API 102；`minApiVersion=102`；`targetApiVersion=102`；现代模块格式 |
| 许可证 | [MIT](LICENSE) |

## 特性

- **单一模块入口**：一个 LSPosed 模块统一加载和管理所有适配器。
- **静态声明作用域**：通过现代模块元数据声明 `staticScope=true` 与精确的 `scope.list`，固定管理器中的候选应用列表并默认勾选；LSPosed 管理器不会提供清单外应用，但官方管理器仍允许取消已列出应用的勾选。
- **精确分发**：模块入口仅向已注册的目标包名分发 Hook，未命中时直接返回。
- **独立适配器**：每个目标应用的 Hook 逻辑相互隔离，单个 Hook 失败不会中断其他适配器或进程初始化。
- **原生与 Java 结合**：支持纯 Java Hook，也支持按需携带 `arm64-v8a` 原生 Hook 库。
- **本地状态优先**：不包含账号系统、联网上报或统计逻辑，日志仅写入 Logcat 与 LSPosed 日志。
- **桌面图标开关**：应用内可隐藏或恢复桌面图标；隐藏时通过 `activity-alias` 移除启动器入口，并保留持续通知作为打开应用与恢复图标的通道。Android 13 及以上需要授予通知权限。
- **面向扩展**：通过注册新适配器接入其他目标应用，新增适配按 SemVer 作为向后兼容能力发布。

## 静态作用域与边界

模块采用 libxposed 现代模块格式，相关文件位于 `app/src/main/resources/META-INF/xposed/`：

| 文件 | 内容 | 作用 |
| --- | --- | --- |
| `module.prop` | `minApiVersion=102`、`targetApiVersion=102`、`staticScope=true` | 声明框架 API 版本并声明静态作用域 |
| `scope.list` | 仅包含下表四个目标包名，每行一个 | 模块声明的候选目标范围 |
| `java_init.list` | `com.fuck.vipcrack.VIPCrackEntry` | 现代入口类，继承 `XposedModule` |

支持 libxposed API 102 的 LSPosed 2.x 会读取 `staticScope=true`，管理器只列出 `scope.list` 中的候选应用，并显示“模块声明了静态作用域”提示，不会提供添加清单外应用的入口。该标记是模块声明与默认范围，不是管理器只读锁：在官方 LSPosed 2.2.3（versionCode 7998）管理器上实测，仍可取消某个已列出应用的勾选，取消后框架不再向该进程注入。`VIPCrackEntry` 与 `ScopePolicy` 始终按同一清单二次校验，任何清单外进程都不会进入 Hook 分发。

调整作用域需要同步修改 `scope.list` 与 `ScopePolicy`，更新对应测试后重新构建安装。在管理器中取消勾选只会停用对应目标，无法将模块扩展到未声明的包名；如需让管理器 UI 也完全不可编辑，必须修改 LSPosed 管理器本身，VIPCrack 模块无法强制。

当前作用域为云挂卡（`com.boktime.steamx`）、AppShare（`info.muge.appshare`）、NewHook 管理器本身（`com.Lwely.vip`）与 OPPO 健康（`com.heytap.health`）。**biubiu 加速器（`com.njh.biubiu`）不在作用域内**：它是 NewHook 用于破解的第三方宿主，与 VIPCrack 无关，VIPCrack 不会向该进程注入任何 Hook。

## 当前内置适配器

下表列出当前版本已经实现并验证的目标应用；项目结构不将适配范围限制在这四类目标之内。

| 适配器 | 目标包名 | 实现方式 | 适配基准 | 能力概要 |
| --- | --- | --- | --- | --- |
| 云挂卡 | `com.boktime.steamx` | Java + arm64 原生库 | `libapp.so` 入口签名匹配 | 重写本地积分显示为 `999999`，首页激活卡片显示为本地激活天数 `36500`，激活续时页同步改写状态颜色与徽章文案为绿色“已激活”；不修改服务端账号状态、真实权益或远程兑换请求。 |
| AppShare | `info.muge.appshare` | 纯 Java | `6.0.1.beta.1`（versionCode 426） | 覆盖 MMKV 会员 / 试用 / 永久标记、会员描述、序列化用户对象、广告冷却、体检雷达、归档概览与推送权益的本地判定。 |
| NewHook | `com.Lwely.vip` | 纯 Java | `3.1.8` / `3.1.2` | 仅在 NewHook 管理器进程改写授权状态与会员卡文案；不注入 biubiu 加速器等第三方宿主，也不捕获其类加载器。 |
| OPPO 健康 | `com.heytap.health` | 纯 Java | `6.13.2` | 在表盘详情、基础表盘 Bean、下载任务与映射阶段统一将付费状态改为 `pay=2`（免费）；另提供可关闭的设备型号与请求头伪装。 |

## 工作原理

1. LSPosed 读取 `META-INF/xposed/module.prop` 与 `java_init.list`，在 `scope.list` 声明且被管理器勾选的范围内加载唯一入口 `com.fuck.vipcrack.VIPCrackEntry`。
2. `VIPCrackEntry.onPackageReady()` 调用 `ScopePolicy.supports()` 校验当前包名，再分发到对应的适配器；适配器内部与入口均设有异常隔离，失败原因写入统一日志。适配器保留原有回调写法，由 `core/compat` 兼容层转换为 libxposed API 102 拦截链。
3. 各适配器按目标应用特点安装 Hook：
   - **云挂卡**：加载 `libyunguakacrack.so`，通过 `dl_iterate_phdr` 等待目标 `libapp.so` 映射；校验入口指令字后安装 `arm64` 内联 trampoline，并在原指令重放后跳回。Hook 学习 `AppState.field_db`（首页激活卡片的天数分支）、`field_df`（本地积分）、`field_e3`（激活状态颜色）与 `field_eb`（激活徽章文案）对应的响应式对象，在用户状态加载与重置路径上分别改为激活天数 `36500`、积分 `999999`、绿色激活状态和“已激活”文案；仅影响本地显示，不修改服务端账号状态或兑换请求。
   - **AppShare**：通过 MMKV 原生方法与稳定 key 重写持久化标记，再对 Bean 构造、序列化与本地权益计算点做精确 Hook。
   - **NewHook**：仅进入 `com.Lwely.vip` 管理器进程，按原名 / 混淆名双候选安装授权、授权闸门与会员卡界面 Hook。该适配器明确不包含 `com.njh.biubiu`，不监视类加载器，也不向 biubiu 加速器或其他嵌入 NewHook 的宿主安装 Hook。
   - **OPPO 健康**：统一 `pay` / `payStatus` 的 getter 与 setter，使本地免费判定生效，并改写服务端映射的本地处理结果；设备型号与请求头伪装为独立可关闭层。

## 目录结构

```text
VIPCrack/
├─ app/
│  ├─ build.gradle
│  ├─ proguard-rules.pro
│  └─ src/
│     ├─ main/
│     │  ├─ AndroidManifest.xml
│     │  ├─ cpp/
│     │  │  ├─ CMakeLists.txt
│     │  │  ├─ yunguakacrack.cpp         # 云挂卡原生 Hook
│     │  │  └─ rx_relay.S                # arm64 trampoline
│     │  ├─ java/com/fuck/vipcrack/
│     │  │  ├─ VIPCrackEntry.java        # 入口、包名校验与分发
│     │  │  ├─ core/                     # HookLog、Reflect、ScopePolicy
│     │  │  │  └─ compat/                # libxposed API 102 兼容回调与反射辅助
│     │  │  ├─ module/                   # 各目标应用适配器
│     │  │  └─ ui/                       # 信息页、桌面图标开关与恢复广播接收器
│     │  ├─ res/                         # 字符串、主题、自适应图标与通知小图标
│     │  └─ resources/META-INF/xposed/
│     │     ├─ module.prop               # 现代模块声明与 staticScope
│     │     ├─ java_init.list            # 现代入口类
│     │     └─ scope.list                # 静态声明的四个目标包名（不含 biubiu）
│     └─ test/java/com/fuck/vipcrack/    # JUnit 单元测试
├─ .github/                              # CI、tag 发布工作流、Issue 与 PR 模板
├─ gradle/wrapper/                       # Gradle 9.5.0 Wrapper
├─ build.gradle / settings.gradle / gradle.properties
├─ gradlew / gradlew.bat
├─ signing/                              # 统一 release 签名密钥、配置与说明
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

请将 `JAVA_HOME` 指向 JDK 21，并设置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`。也可以从 `local.properties.example` 复制生成 `local.properties` 并填写本地 SDK 路径；该文件不会提交到仓库。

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

`testDebugUnitTest` 运行 JVM 单元测试（当前 15 项），覆盖反射工具、静态作用域元数据、AppShare 策略与字节重写、NewHook 授权映射和 OPPO 健康配置解析；其中作用域测试会校验 API 版本为 102、元数据只声明四个包并拒绝 `com.njh.biubiu`。`lintRelease` 在存在 lint error 时使构建失败。libxposed API 通过 Maven 依赖 `io.github.libxposed:api:102.0.0` 在编译期提供，不会打包进 APK。设备上的实际 Hook 效果与桌面图标开关仍需在 Android / LSPosed 环境中验证。

### 产物与签名

Release APK 输出路径：

```text
app/build/outputs/apk/release/app-release.apk
```

Debug 构建会额外使用 `com.fuck.vipcrack.debug` 作为 applicationId，并附加 `-debug` 版本后缀，可与 Release 并存：

```bash
./gradlew assembleDebug
```

仓库携带统一的发布签名身份，详见 [signing/README.md](signing/README.md)：

- `signing/vipcrack-release.jks`：PKCS12 keystore，RSA 4096，alias `vipcrack`，有效期 10000 天。
- `signing/keystore.properties`：Gradle 默认读取的签名配置。本地与 GitHub Actions 的 `assembleRelease` 都使用它，无需额外参数。
- 证书 SHA-256：`95:BF:1C:76:20:C4:31:B5:A6:B6:03:A8:5A:61:07:90:21:FA:F1:8A:F2:77:5A:5E:CB:20:66:ED:69:FB:AD:1D`。

需要覆盖默认配置时，可设置 `VIPCRACK_STORE_FILE`、`VIPCRACK_STORE_PASSWORD`、`VIPCRACK_KEY_ALIAS`、`VIPCRACK_KEY_PASSWORD` 环境变量。`assembleDebug` 仍使用 Android SDK 的 debug keystore，并带有 `.debug` applicationId 后缀，不参与正式发布。可以用下面的命令验证 Release APK 的签名身份：

```bash
apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

> **签名切换说明**：1.1.1 及之前上传的 APK 使用 Android SDK debug keystore 签名，1.1.2 起使用项目统一发布密钥。已安装旧版的设备需先卸载旧版，再安装 1.1.2 及以上版本，并在 LSPosed 中重新启用模块、勾选目标应用；之后所有使用该发布密钥签名的版本都可以直接覆盖升级。

## 自动发布

[.github/workflows/release.yml](.github/workflows/release.yml) 在推送 `v*` 形式的 tag 时自动执行发布流程：

1. 校验 tag 与 `app/build.gradle` 中的 `versionName` 完全一致（tag 为 `vX.Y.Z`，版本为 `X.Y.Z`）。
2. 执行单元测试、Lint 和 `assembleRelease`，生成使用项目统一密钥签名的 APK。
3. 用 `apksigner` 验证签名，并确认签名证书 SHA-256 与 `signing/README.md` 中记录的项目发布指纹一致。
4. 将 APK 重命名为 `VIPCrack-vX.Y.Z.apk`，附上 `SHA256SUMS.txt`，通过仓库内置 `GITHUB_TOKEN` 创建 GitHub Release 并上传资产。

发布新版本的示例：

```bash
git tag -a v1.1.2 -m "VIPCrack v1.1.2"
git push origin main
git push origin v1.1.2
```

## 安装与使用

1. 安装 VIPCrack APK。运行环境需为 Android 8.1 及以上、`arm64-v8a` 设备，并具备支持 libxposed API 102 现代模块格式的 LSPosed 2.x 环境（官方 LSPosed 2.2.3 管理器已验证）。
2. 打开 **VIPCrack** 信息页，确认当前版本与模块状态；如不需要桌面图标，可在“桌面图标”卡片中点击 **隐藏桌面图标**。
3. 在 LSPosed 管理器中启用 VIPCrack。候选应用由 `scope.list` 固定为四个包名（不含 biubiu 加速器），管理器不提供清单外应用的添加入口；请保持所需目标为勾选状态，因为官方管理器仍允许逐项取消勾选。
4. 强制停止对应目标应用后重新打开。若 LSPosed 仍显示模块未激活，请重启设备。
5. 打开目标应用并进入对应功能。

### 桌面图标开关

- 入口位于 VIPCrack 信息页顶部“桌面图标”卡片。隐藏操作只禁用 `com.fuck.vipcrack.ui.LauncherActivity` 这个 launcher alias，不禁用 `MainActivity`，因此应用进程和模块功能不受影响。
- 隐藏后通知栏会保留一条持续通知：点按通知打开 VIPCrack；点按通知中的 **恢复图标** 操作直接恢复桌面入口。也可以进入应用后点击 **恢复桌面图标**。
- Android 13 及以上首次隐藏需要授予 `POST_NOTIFICATIONS` 权限；如果权限被拒绝或系统通知被关闭，VIPCrack 不会隐藏图标，以免失去恢复入口。
- 没有通知权限或通知被手动清除时的兜底：可执行 `adb shell am start -n com.fuck.vipcrack/.ui.MainActivity` 打开应用，再点击 **恢复桌面图标**。

## 新增适配器

当前入口采用显式注册方式，由 `VIPCrackEntry` 维护包名匹配与分发关系。需要接入其他目标应用时，按以下步骤新增适配器即可，无需改变模块的基础结构：

1. 在 `app/src/main/java/com/fuck/vipcrack/module/` 下新增适配器类（例如 `XxxHook.java`），暴露目标包名常量和 `install(...)` 入口；将目标相关的 Hook 逻辑封装在适配器内部。
2. 在 `ScopePolicy` 中注册目标包名，并同步更新 `META-INF/xposed/scope.list`、`ScopePolicyTest` 与 `VIPCrackEntry` 的分发分支；静态作用域清单与运行时白名单必须完全一致。
3. 如目标需要原生 Hook，将代码放入 `cpp/`，限定支持的 ABI，并加入版本或指令签名校验与失败回退；不要把原生偏移硬编码到 Java 层。
4. 为状态映射、配置解析、字节重写等纯逻辑补充 JVM 单元测试，并运行完整的 Gradle 校验。
5. 如需在信息页展示新适配器，同步更新 `ui/MainActivity.java` 与 `res/values/strings.xml`，然后更新 README 适配器表与 `CHANGELOG.md`。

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
| LSPosed 显示模块未激活 | 确认 LSPosed 版本支持 libxposed API 102 现代模块且已启用 VIPCrack；随后强制停止目标应用，仍无效时重启设备。 |
| 云挂卡没有变化 | 确认设备为 `arm64-v8a`；查看 `YunGuaKaCrack` 日志是否提示入口指令或偏移不匹配，目标 `libapp.so` 可能已更新。 |
| AppShare 部分功能未解锁 | 查看 `[AppShare]` 中哪个 Hook 报 `FAILED`，通常是目标应用版本或混淆结构变化。 |
| NewHook 管理器内无效 | 确认目标包为 `com.Lwely.vip` 且已在 LSPosed 中勾选 VIPCrack。VIPCrack 仅适配 NewHook 管理器本身，不向 `com.njh.biubiu`（biubiu 加速器）或其他第三方宿主注入。 |
| biubiu 加速器没有变化 | 预期行为：`com.njh.biubiu` 不在 VIPCrack 的静态作用域与运行时白名单中；如需继续使用 NewHook 对 biubiu 的破解，应使用独立的 NewHook 自身逻辑，而不是 VIPCrack。 |
| 隐藏桌面图标后找不到应用 | 从通知栏打开 VIPCrack 并点击“恢复桌面图标”，或执行 `adb shell am start -n com.fuck.vipcrack/.ui.MainActivity` 后恢复。 |
| OPPO 健康无效果或异常 | 确认目标版本为 `6.13.2`；查看 `[HeytapHealth]` 的 `Hook FAILED` 与配置日志。 |
| 构建提示缺少 NDK / CMake | 安装上文指定版本，或同步修改 `app/build.gradle` 中的 `ndkVersion` 与 CMake 版本。 |

## 兼容性与限制

- **版本敏感**：AppShare、NewHook 与 OPPO 健康的 Hook 依赖目标版本的类名、混淆名或字段；云挂卡依赖特定 `libapp.so` 的指令偏移。目标应用升级后适配可能失效，模块会跳过未命中的 Hook 并记录原因。
- **仅 `arm64-v8a`**：APK 仅打包 `lib/arm64-v8a/libyunguakacrack.so`，原生 Hook 与内联 trampoline 也只针对该架构实现。
- **静态声明作用域**：候选目标由现代模块清单固定为四个包名（不含 `com.njh.biubiu`），管理器不会提供清单外应用，增删候选包名必须重新构建并安装模块；但官方 LSPosed 2.2.3 管理器实测仍可取消勾选已列出的目标，取消后对应应用不再注入。若要求管理器 UI 完全只读，需要修改 LSPosed 管理器，模块侧无法做到。旧版仅支持 legacy Xposed API 或不支持 libxposed API 102 的框架无法加载本模块。
- **只修改本地状态**：不会提供服务端权益，不会绕过服务端校验，也不会解锁任何需要服务端授权的能力。
- **签名一致**：覆盖安装必须使用与已安装版本相同的签名；更换签名前需卸载旧版并重新在 LSPosed 中启用模块。
- **不收集数据**：模块不包含联网、统计或账号逻辑，日志仅输出到 Logcat 与 LSPosed 日志。

## 版本管理

本项目遵循 [Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)，版本号的唯一来源为 `app/build.gradle` 中的 `versionCode` 与 `versionName`。

- **MAJOR**：不向后兼容的变更，例如包名、入口或包名分发规则变化，删除或重命名已有适配器，或提高最低 Android 版本。
- **MINOR**：向后兼容地新增能力，例如新增目标应用适配器、新增可选配置，或增加对新目标版本的适配且不破坏原有用法。
- **PATCH**：向后兼容的修复与维护更新，例如修复 Hook 失败路径、纠正适配细节，或更新图标、文案、构建配置与文档。
- 每次更新必须递增 `versionCode`（严格加 1，不得回退或复用）并更新合法的 SemVer `versionName`；发布标签使用 `vX.Y.Z`。预发布可使用 `1.1.0-beta.1`、`1.1.0-rc.1` 等形式，正式发布仍需使用完整的 `MAJOR.MINOR.PATCH`。
- 每次更新需同步修改 `app/build.gradle`、本文件的“当前版本”和 [CHANGELOG.md](CHANGELOG.md)。Debug 构建附加 `.debug` applicationId 与 `-debug` 版本后缀，不改变正式版本号。

## 贡献与安全

欢迎适配新版本、新增目标应用和修复兼容性问题。提交前请阅读 [CONTRIBUTING.md](CONTRIBUTING.md)，变更记录见 [CHANGELOG.md](CHANGELOG.md)；安全问题请按 [SECURITY.md](SECURITY.md) 私下报告。

核心约束：

- 新增或修改 Hook 必须独立容错，并统一使用 `HookLog`。
- `ScopePolicy`、`META-INF/xposed/scope.list`、`VIPCrackEntry` 分发逻辑与 `ScopePolicyTest` 必须保持一致。
- 原生代码只针对 `arm64-v8a`；修改偏移或校验字时同步更新适配器说明、README 与 CHANGELOG。
- 修改状态映射、配置解析、字节重写等纯逻辑时同步补充 JUnit 测试。
- 发布签名统一使用仓库内的 `signing/vipcrack-release.jks` 与 `signing/keystore.properties`；不要更换已发布的签名身份，也不要提交其他 keystore、`key.properties`、`local.properties` 或构建产物。

## 许可证

[MIT](LICENSE) © 2026 VIPCrack contributors
