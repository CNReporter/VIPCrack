# 贡献指南

感谢你愿意改进 VIPCrack。提交前请先阅读以下约定。

## 开发环境

- JDK 21（Gradle 与 lint 运行时；Java 源码兼容级别为 17）
- Android SDK Platform 36、Build-Tools 36.0.0
- NDK `28.2.13676358`
- CMake `3.22.1`
- Gradle 使用仓库自带的 wrapper（9.5.0），Android Gradle Plugin 9.3.1

SDK 路径通过 `ANDROID_HOME` / `ANDROID_SDK_ROOT` 指定，或在本地创建
`local.properties`（已被 `.gitignore` 忽略）。不要提交本机路径、keystore 或
`key.properties`。

## 本地验证

```bash
./gradlew clean testDebugUnitTest assembleRelease lintRelease
```

Windows：

```powershell
.\gradlew.bat clean testDebugUnitTest assembleRelease lintRelease
```

若全局 `gradle.properties` 固定了旧 JDK，而 `JAVA_HOME` 已指向 JDK 21，可用
`.\gradlew.bat "-Dorg.gradle.java.home=$env:JAVA_HOME" ...` 显式覆盖 Gradle 运行时。

提交 PR 前请确认：

1. `testDebugUnitTest` 全部通过、`assembleRelease` 成功，`lintRelease` 没有 error，
   且没有新增编译警告。
2. 新增/修改的 hook 均在独立 `try/catch` 中安装，失败时通过 `HookLog.error`
   记录并继续执行其他模块。
3. 目标应用版本或混淆名变化时，不匹配的 hook 能安全跳过，不影响目标应用启动。
4. 若新增作用域，`app/src/main/res/values/arrays.xml` 与
   `VIPCrackEntry.isSupported` / 分发分支必须同时更新，并在 README 说明。
5. 不引入与功能无关的第三方依赖；当前模块仅使用 Android Framework 与
   `compileOnly` 的 Xposed API 82，测试使用 JUnit 4。
6. 修改纯策略逻辑时同步补充或更新 `app/src/test` 下的 JUnit 测试；涉及设备行为的
   改动在 PR 中注明目标应用版本与验证结果。
7. 已按下方“版本号与更新约定”递增 `versionCode` 与 `versionName`，并同步更新
   README 的当前版本和 CHANGELOG。

## 版本号与更新约定（强制）

项目遵循 [Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)。**每次更新都必须升级版本号**，
包括功能、修复、目标应用适配、资源 / 图标、构建配置和文档改动，不存在“只改一点所以不升版本”
的例外。PR 缺少版本升级或变更记录时不得合并。

版本升级规则：

1. **MAJOR**：不向后兼容的变更，例如修改包名 / 入口、删除或重命名已有适配能力、
   改变作用域语义、提高最低 Android 版本。
2. **MINOR**：向后兼容地新增能力，例如新增目标应用或作用域、新增可选配置、增加对
   新目标版本的适配且不破坏原有用法。
3. **PATCH**：向后兼容的修复和维护，例如修复 hook 失败路径、纠正适配细节、
   更新图标 / 文案 / 构建配置 / 文档。任何未达到 MAJOR 或 MINOR 条件的更新都至少
   递增 PATCH。
4. 预发布版本可使用 `X.Y.Z-alpha.N`、`-beta.N`、`-rc.N`；正式发布必须恢复为
   `MAJOR.MINOR.PATCH`，并按实际兼容性影响升级对应段。

每次合并前必须同步完成：

1. 在 `app/build.gradle` 中将 `versionCode` 严格加 1（不得回退、跳回或复用旧值），并将
   `versionName` 按上述 SemVer 规则递增。
2. 将 README“当前版本”更新为新的 `versionName（versionCode N）`。
3. 在 `CHANGELOG.md` 顶部新增对应版本条目，记录日期，并按 Keep a Changelog 分类写明
   Added / Changed / Deprecated / Removed / Fixed / Security；同一天多次更新也必须有独立
   的版本号或明确的未发布分组，不能覆盖旧记录。
4. 在 PR 描述中注明本次属于 MAJOR / MINOR / PATCH 中的哪一类及原因。

示例：修复 OPPO 健康适配并调整图标 → `1.0.1`（versionCode +1）；新增一个目标应用适配 →
`1.1.0`；调整包名导致无法覆盖安装 → `2.0.0`。Debug 构建的 `.debug` applicationId 与
`-debug` versionName 后缀是构建变体行为，不改变上述正式版本规则。

## 代码风格

- Java 17 语法，4 空格缩进，UTF-8，LF 换行。
- 类名使用 UpperCamelCase，方法和字段使用 lowerCamelCase，常量使用 UPPER_SNAKE_CASE。
- 每个模块保持独立类并暴露 `install(...)`；入口只做包名白名单与分发。
- 日志统一使用 `HookLog`，高频回调使用 `limited` 或 `once`，避免刷屏。
- 注释解释“为什么”和版本适配点，避免无意义的逐行注释。
- 原生代码只构建 `arm64-v8a`；修改内联 hook 时同步更新偏移、校验字与 README。

## 提交信息

推荐使用 Conventional Commits，例如：

```text
feat(appshare): adapt checkup radar hook for 6.0.2
fix(oppo): disable model spoof when enabled=false
docs: add FAQ for LSPosed scope activation
```

推荐在提交正文或 PR 中关联版本变更，例如 `release: bump version to 1.0.1 (versionCode 2)`。

## 报告问题

- 使用 Issue 模板，附上设备 / Android 版本、LSPosed 版本、目标应用版本与
  `adb logcat -s VIPCrack` 相关日志。
- 日志可能包含账号或设备标识，请先脱敏。
- 安全相关问题请按 [SECURITY.md](SECURITY.md) 的方式私下报告。
