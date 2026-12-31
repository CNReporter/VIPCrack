---
name: 问题反馈
about: 报告模块未生效、崩溃、兼容性或界面问题
title: "[Bug] "
labels: bug
---

## 问题概述

<!-- 现象，例如启动崩溃、功能未生效、日志出现 Hook FAILED。 -->

## 环境信息

- 设备型号 / Android 版本 / ABI：
- LSPosed 版本：
- VIPCrack 版本：
- 目标应用及版本：
- 已启用的作用域：

## 复现步骤与实际行为

1.
2.

<!-- 实际结果与期望结果。 -->

## 日志

`adb logcat -s VIPCrack`（云挂卡原生问题另附 `adb logcat -s YunGuaKaCrack`）。提交前请删除账号、设备标识等隐私信息。

```text

```

## 排查确认

- [ ] 已安装最新版本并在 LSPosed 中启用 VIPCrack、勾选目标应用
- [ ] 已强制停止目标应用后重试，必要时已重启设备
- [ ] 目标应用版本与 README 适配基准一致
- [ ] 已查看日志中的 `FAILED` 或未命中信息
