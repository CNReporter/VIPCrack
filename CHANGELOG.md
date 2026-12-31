# Changelog

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 风格，版本号使用
[Semantic Versioning](https://semver.org/lang/zh-CN/)。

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
