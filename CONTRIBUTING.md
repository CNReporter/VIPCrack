# 贡献指南

感谢参与 VIPCrack 的开发与维护。提交变更前，请先阅读本指南并确认变更符合项目定位：仅处理客户端本地状态，候选作用域由现代模块清单静态声明，按适配器组织目标应用逻辑。

## 适用范围

欢迎以下类型的贡献：

- 新增目标应用适配器，或扩展现有适配器的能力范围。
- 适配目标应用的新版本，修复 Hook 失效、崩溃或兼容性问题。
- 改进本地状态逻辑、配置解析、日志与测试。
- 改进构建流程、项目文档与 GitHub 模板。

提交前请先检索现有 Issue，避免重复工作；涉及较大改动或新增适配器时，建议先提交 Issue 说明目标应用、版本范围与实现思路。

## 开发环境

- JDK 21（Gradle 与 lint 运行时；Java 源码兼容级别为 17）
- Android SDK Platform 36、Build-Tools 36.0.0
- NDK `28.2.13676358`
- CMake `3.22.1`
- Gradle 使用仓库自带的 Wrapper（9.5.0），Android Gradle Plugin 9.3.1

SDK 路径通过 `ANDROID_HOME` / `ANDROID_SDK_ROOT` 指定，或在本地创建 `local.properties`（已被 `.gitignore` 忽略）；不要提交本地环境路径。正式版签名统一使用仓库内 `signing/` 的发布密钥与配置，详见 [signing/README.md](signing/README.md)；不要提交其他本地 keystore 或 `key.properties`。

## 构建与验证

Linux / macOS：

```bash
chmod +x gradlew
./gradlew clean testDebugUnitTest assembleRelease lintRelease
```

Windows：

```powershell
.\gradlew.bat clean testDebugUnitTest assembleRelease lintRelease
```

提交 PR 前请确认：

1. `testDebugUnitTest` 全部通过、`assembleRelease` 成功，`lintRelease` 没有 error，且没有新增编译警告。
2. 新增或修改的 Hook 均在独立 `try/catch` 中安装，失败时通过 `HookLog.error` 记录，并继续执行其他适配器逻辑。
3. 目标应用版本或混淆名变化时，不匹配的 Hook 能够安全跳过，不影响目标应用启动。
4. 若新增或调整作用域，`app/src/main/resources/META-INF/xposed/scope.list`、`ScopePolicy`、`ScopePolicyTest` 与 `VIPCrackEntry` 分发分支必须同步更新，并在 README 中说明；`module.prop` 必须保持 `staticScope=true`。
5. 不引入与功能无关的第三方依赖。当前模块仅使用 Android Framework 与 `compileOnly` 的 `io.github.libxposed:api:102.0.0`，测试使用 JUnit 4。
6. 修改状态映射、配置解析、字节重写等纯逻辑时，同步补充或更新 `app/src/test` 下的 JUnit 测试；涉及设备行为的改动在 PR 中注明目标应用版本与验证结果。
7. 已按“版本管理”递增 `versionCode` 与 `versionName`，并同步更新 README 当前版本与 `CHANGELOG.md`。
8. Release 构建使用仓库统一发布密钥并通过 `apksigner verify`；不要更换 `signing/` 中的发布身份或把 Release 改回 debug 签名。

## 版本管理

项目遵循 [Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)。**每次更新都必须升级版本号**，包括功能、修复、目标应用适配、资源 / 图标、构建配置和文档改动。PR 缺少版本升级或变更记录时不得合并。

版本升级规则：

1. **MAJOR**：不向后兼容的变更，例如修改包名或入口、删除或重命名已有适配能力、改变作用域语义、提高最低 Android 版本。
2. **MINOR**：向后兼容地新增能力，例如新增目标应用适配器或作用域、新增可选配置、增加对新目标版本的适配且不破坏原有用法。
3. **PATCH**：向后兼容的修复与维护，例如修复 Hook 失败路径、纠正适配细节、更新图标 / 文案 / 构建配置 / 文档。未达到 MAJOR 或 MINOR 条件的更新至少递增 PATCH。
4. 预发布版本可使用 `X.Y.Z-alpha.N`、`X.Y.Z-beta.N`、`X.Y.Z-rc.N`；正式发布必须使用完整的 `MAJOR.MINOR.PATCH`，并按实际兼容性影响递增对应版本段。

每次合并前必须同步完成：

1. 在 `app/build.gradle` 中将 `versionCode` 严格加 1（不得回退、跳回或复用旧值），并将 `versionName` 按上述规则递增。
2. 将 README“当前版本”更新为新的 `versionName（versionCode N）`。
3. 在 `CHANGELOG.md` 顶部新增对应版本条目，记录日期，并按 Keep a Changelog 分类写明 Added / Changed / Deprecated / Removed / Fixed / Security；同一天多次更新也必须有独立的版本号或明确的未发布分组，不能覆盖旧记录。
4. 在 PR 描述中注明本次属于 MAJOR / MINOR / PATCH 中的哪一类及原因。

示例：修复适配细节或更新文档 → 递增 PATCH；新增目标应用适配 → 递增 MINOR；修改包名导致无法覆盖安装 → 递增 MAJOR。Debug 构建的 `.debug` applicationId 与 `-debug` versionName 后缀是构建变体行为，不改变上述正式版本规则。

## 新增适配器

新增目标应用时，请按 README 的“新增适配器”章节完成以下工作：

1. 在 `app/src/main/java/com/fuck/vipcrack/module/` 下新增适配器类，封装目标包名、版本判定、Hook 安装与失败处理。
2. 同步更新 `app/src/main/resources/META-INF/xposed/scope.list`、`ScopePolicy`、`ScopePolicyTest` 与 `VIPCrackEntry` 的包名校验、分发分支。
3. 为纯逻辑补充 JUnit 测试，并在真实 LSPosed 环境验证目标应用行为。
4. 更新 README 的适配器表、日志排查说明与 `CHANGELOG.md`，按 MINOR 递增版本号。
5. 涉及原生 Hook 时，将代码放入 `cpp/`，仅面向 `arm64-v8a`，加入入口校验与失败回退，并说明目标库版本限制。

## 代码与文档规范

### 代码

- Java 17 语法，4 空格缩进，UTF-8 编码，LF 换行。
- 类名使用 UpperCamelCase，方法和字段使用 lowerCamelCase，常量使用 UPPER_SNAKE_CASE。
- 每个适配器保持独立类并暴露 `install(...)`；入口只负责包名校验与分发。
- 适配器回调统一使用 `core/compat` 兼容层；新增 Hook 应使用 `Executable` / `Method` 等真实反射对象，禁止重新引入 legacy Xposed API 依赖。
- 日志统一使用 `HookLog`，高频回调使用 `limited` 或 `once`，避免刷屏。
- 注释解释设计原因与版本适配点，避免无意义的逐行注释。
- 原生代码只构建 `arm64-v8a`；修改内联 Hook 时同步更新偏移、校验字与适配器说明。

### 文档

- 项目文档统一使用简体中文与规范 Markdown，术语保持一致：目标应用对应“适配器”，注入目标对应“作用域”，模块总入口称为“模块入口”。
- 文档只描述项目自身的设计、使用方式、兼容性与贡献流程，不记录维护者本地环境、个人安装情况或与项目无关的历史背景。
- 文档中的命令、路径与示例不得包含维护者本地绝对路径、账号、Token 或其他敏感信息；路径示例使用通用占位符。
- 行为、配置、作用域或构建流程发生变化时，同步更新 README、相关指南与 `CHANGELOG.md`，并完成版本升级。
- 代码块标注语言，内部链接使用相对路径，外部链接指向稳定来源；提交日志前先脱敏。

## 提交信息

推荐使用 Conventional Commits：

```text
feat(appshare): adapt membership hook for <target version>
fix(oppo): disable model spoof when enabled=false
docs: standardize project documentation
```

涉及版本发布时，在提交正文或 PR 中注明版本类型，例如 `release: bump version to X.Y.Z (versionCode N)`。

## 报告问题

- 使用仓库提供的 Issue 模板，附上设备型号、Android 版本、ABI、LSPosed 版本、VIPCrack 版本与目标应用版本。
- 附上 `adb logcat -s VIPCrack` 的相关日志；云挂卡原生问题同时附上 `adb logcat -s YunGuaKaCrack`。
- 日志可能包含账号或设备标识，提交前请先脱敏。
- 安全相关问题请按 [SECURITY.md](SECURITY.md) 的方式私下报告。
