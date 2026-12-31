# 更新日志

格式遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循
[Semantic Versioning 2.0.0](https://semver.org/lang/zh-CN/)。

编写规则：每条只写结果，不写过程、不重复免责声明；每版必须有完整的
`## [X.Y.Z] - YYYY-MM-DD` 小节，推送 `vX.Y.Z` tag 时 CI 会原样截取该小节作为
GitHub Release 说明。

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
