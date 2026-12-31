# 开发指南

本文说明项目定位、本地构建与发布规范。项目只做客户端本地状态改写，作用域由模块清单静态声明，逻辑按适配器隔离。

## 环境

- JDK 21（Java / Kotlin 编译目标 21）、Android SDK Platform 37.1（minor 1）、Build-Tools 37.0.0、NDK `28.2.13676358`、CMake `3.22.1`。
- Gradle 使用仓库 Wrapper（9.5.0），AGP 9.3.1，Kotlin 2.4.20，Compose Multiplatform 1.13.0。
- SDK 路径通过 `ANDROID_HOME` / `ANDROID_SDK_ROOT` 或本地 `local.properties`（已忽略）指定，不要提交。
- 发布签名统一使用 `signing/`，不要提交其他 keystore 或 `key.properties`。

## 构建与验证

```bash
./gradlew clean testDebugUnitTest lintRelease assembleRelease   # Windows 用 gradlew.bat
```

提交前确认：

1. 单测与 `lintRelease` 全部通过，无新增编译警告。
2. 新增 Hook 在独立 `try/catch` 中安装，失败经 `HookLog.error` 记录，不影响其他 Hook 与目标应用启动。
3. 目标版本或混淆名不匹配时安全跳过。
4. 涉及作用域时，`scope.list`、`ScopePolicy`、`ScopePolicyTest`、`VIPCrackEntry.dispatch()` 同步更新，`module.prop` 保持 `staticScope=true`。
5. 不引入无关第三方依赖（Android Framework、SaltUI 3.1.0 及其已内置的 Compose / Material 3 动态配色运行时、`compileOnly` 的 libxposed API、测试用 JUnit 4）。
6. 纯逻辑（状态映射、配置解析、字节重写）补充 JUnit 测试；设备端改动在变更说明中注明目标版本与验证结果。
7. 已升级版本并更新 README 与 `CHANGELOG.md`。
8. 涉及 Hook 行为的改动已按 README“发版前真机检查”在设备上验证。

## 版本与更新日志规则

版本号遵循 [Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)，唯一来源是 `app/build.gradle`：

- **MAJOR**：不兼容变更，如包名、入口、作用域语义变化，删除适配器或提高最低系统版本。
- **MINOR**：向后兼容的新能力，如新增适配器、新作用域、新增可选配置。
- **PATCH**：修复与维护，如 Hook 修正、资源、构建配置与文档更新。未达 MAJOR / MINOR 的变更至少递增 PATCH。
- 每次更新 `versionCode` 严格 +1，`versionName` 递增；发布 tag 为 `vX.Y.Z`（与 `versionName` 完全一致），`release.yml` 会校验其大于上一 tag 的 `versionCode`。

每次更新必须同步：

1. `app/build.gradle` 的 `versionCode` 与 `versionName`。
2. README“当前版本”。
3. `CHANGELOG.md` 顶部新增 `## [X.Y.Z] - YYYY-MM-DD` 小节。

更新日志规则：

- **简约凝练**：每条只写结果（做了什么、影响哪个适配器），不写过程、不复述免责声明、不重复 README 内容；按 Added / Changed / Fixed / Removed 分类，同类合并为一两条。
- **必须写全**：推送 `v*` tag 时，`.github/workflows/release.yml` 会原样截取该版本小节作为 GitHub Release 说明；缺少小节或内容不完整会导致发布失败，因此该小节必须涵盖本版全部用户可见变更。
- 同一版本只保留一个小节；不得覆盖或改写已发布版本的历史条目。

## 代码规范

- Kotlin / Java 21 语法，4 空格缩进，UTF-8，LF。
- 界面只使用 SaltUI 3.1.0 原生组件与主题 token：配色经 `SystemColors.kt` 的 `SaltDynamicColors` 直接取系统动态色（Android 12+，低版本回退 SaltUI 默认配色）；除 `InfoBanner.kt` 外不自绘、不写颜色字面量，经典底栏的参考色值集中在 `ClassicBottomBarColors`。
- 适配器独立成类并暴露 `install(...)`；入口只做校验与分发。
- 每个适配器在类顶部声明 `TARGET_VERSION_*` 适配基准，并在 `install` 开头调用 `TargetVersion.check(...)`；版本不符只告警不跳过。
- Hook 统一使用 `core/compat` 与真实反射对象，不引入 legacy Xposed API。
- 日志统一使用 `HookLog`，高频回调使用 `limited` / `once`；先完成状态改写，再记录诊断日志。
- 注释解释设计原因与版本适配点。
- 原生代码仅 `arm64-v8a`，修改偏移或校验字时同步更新注释与文档。

## 文档规范

- 简体中文、规范 Markdown；术语统一：目标应用对应“适配器”，注入范围对应“作用域”，总入口称为“模块入口”。
- 只描述项目自身的设计、使用与兼容性；不写本地路径、账号、Token 或与项目无关的背景。
- 行为、配置、作用域或构建流程变化时，同步更新 README、相关文档与 `CHANGELOG.md`。

## 提交信息

使用 Conventional Commits，例如：

```text
feat(appshare): adapt membership hook for <target version>
fix(oppo): skip empty config files
docs: simplify README and changelog
release: bump version to X.Y.Z (versionCode N)
```
