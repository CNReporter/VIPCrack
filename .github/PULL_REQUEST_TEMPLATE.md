## 修改说明

<!-- 这个 PR 解决了什么问题？对应哪个模块 / 目标应用版本？ -->

## 版本更新（强制）

- [ ] 已按 SemVer 升级 `versionName`（本次类型：MAJOR / MINOR / PATCH，原因：）
- [ ] 已将 `app/build.gradle` 的 `versionCode` 严格加 1
- [ ] 已同步更新 README“当前版本”与 `CHANGELOG.md` 对应条目

## 验证

- [ ] `./gradlew clean testDebugUnitTest assembleRelease lintRelease` 通过
- [ ] 已在实际设备 / LSPosed 环境验证（注明设备与目标应用版本）
- [ ] 失败路径有 `HookLog` 日志且不影响其他模块

## 影响范围

- [ ] 未改变 `arrays.xml` 与入口白名单
- [ ] 若改变作用域，已同步更新 manifest 数组、入口分发与 README
- [ ] 未提交签名文件、keystore、`local.properties` 或敏感日志

## 其他说明

<!-- 截图、日志片段（脱敏）或兼容性备注 -->
