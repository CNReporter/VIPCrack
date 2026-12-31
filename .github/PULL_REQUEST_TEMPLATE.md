## 修改说明

<!-- 解决什么问题？涉及哪个适配器、构建或文档部分？ -->

## 变更类型

- [ ] 修复、维护或文档更新（PATCH）
- [ ] 向后兼容的新能力（MINOR）
- [ ] 不兼容变更（MAJOR）

## 版本与更新日志（强制）

- [ ] `app/build.gradle` 的 `versionCode` 已 +1，`versionName` 已按 SemVer 升级
- [ ] README“当前版本”已更新
- [ ] `CHANGELOG.md` 已新增完整的 `## [X.Y.Z] - YYYY-MM-DD` 小节，内容简约且涵盖全部变更

## 验证

- [ ] `./gradlew clean testDebugUnitTest lintRelease assembleRelease` 通过
- [ ] 已在设备 / LSPosed 环境验证（设备型号、Android 版本、LSPosed 版本、目标应用版本：）
- [ ] 纯逻辑改动有 JUnit 测试覆盖，或已说明原因
- [ ] 失败路径使用 `HookLog` 记录，不影响其他适配器与目标应用启动

## 兼容性与文件

- [ ] 未改变作用域；若调整，已同步 `scope.list`、`ScopePolicy`、`VIPCrackEntry.dispatch()`、README 与测试
- [ ] 原生代码变更仅面向 `arm64-v8a`，具备入口校验与失败回退
- [ ] 未提交 `local.properties`、其他 keystore / `key.properties`、构建产物或敏感日志
