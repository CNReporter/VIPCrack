## 修改说明

<!-- 这个 PR 解决了什么问题？关联哪个 Issue？涉及哪个适配器或构建/文档部分？ -->

## 变更类型

- [ ] 新增适配器或向后兼容能力（MINOR）
- [ ] 修复、维护或文档更新（PATCH）
- [ ] 不兼容变更（MAJOR）

## 版本更新（强制）

- [ ] 已按 SemVer 升级 `versionName`
- [ ] 已将 `app/build.gradle` 的 `versionCode` 严格加 1
- [ ] 已同步更新 README“当前版本”与 `CHANGELOG.md` 对应条目
- [ ] 已在本节或 PR 描述中说明版本类型与原因

## 验证

- [ ] `./gradlew clean testDebugUnitTest assembleRelease lintRelease` 通过
- [ ] 已在实际设备 / LSPosed 环境验证（设备型号、Android 版本、LSPosed 版本、目标应用版本：）
- [ ] 新增或修改的纯逻辑有 JUnit 测试覆盖，或已说明无法覆盖的原因
- [ ] 失败路径使用 `HookLog` 记录，且不影响其他适配器或目标应用启动

## 兼容性与影响范围

- [ ] 未改变 `ScopePolicy`、`scope.list` 与 `VIPCrackEntry` 的对应关系
- [ ] 若新增或调整作用域，已同步更新 `scope.list`、`ScopePolicy`、入口分发、README 与测试
- [ ] 若涉及原生代码，已确认仅面向 `arm64-v8a`，并具备入口校验与失败回退
- [ ] 未提交 keystore、`key.properties`、`local.properties`、构建产物或敏感日志

## 文档

- [ ] README、相关指南与 `CHANGELOG.md` 已同步更新
- [ ] 文档仅描述项目自身设计，不包含本地环境路径、账号或个人配置

## 其他说明

<!-- 脱敏日志、截图、兼容性备注或后续计划。 -->
