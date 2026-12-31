# 发布签名

本目录保存项目统一的 Release 签名身份，本地 `assembleRelease` 与 `v*` tag 触发的 GitHub Actions 发布流程共用同一密钥，保证两条路径产出的 APK 可互相覆盖升级。

| 项目 | 值 |
| --- | --- |
| Keystore | `signing/vipcrack-release.jks` |
| 配置 | `signing/keystore.properties` |
| 类型 / 算法 | PKCS12 / RSA 4096，SHA256withRSA |
| Alias | `vipcrack` |
| 有效期 | 10000 天 |
| 证书 SHA-256 | `95:BF:1C:76:20:C4:31:B5:A6:B6:03:A8:5A:61:07:90:21:FA:F1:8A:F2:77:5A:5E:CB:20:66:ED:69:FB:AD:1D` |

## 使用

`app/build.gradle` 默认读取 `signing/keystore.properties`，直接执行 `./gradlew assembleRelease` 即可。也可用环境变量覆盖：

| 环境变量 | 字段 |
| --- | --- |
| `VIPCRACK_STORE_FILE` | `storeFile`（相对仓库根目录） |
| `VIPCRACK_STORE_PASSWORD` | `storePassword` |
| `VIPCRACK_KEY_ALIAS` | `keyAlias` |
| `VIPCRACK_KEY_PASSWORD` | `keyPassword` |

`assembleDebug` 仍使用 debug 签名，applicationId 带 `.debug`，不与正式版冲突。发布工作流会用 `apksigner` 校验 APK 签名证书指纹与上表一致。

## 注意

- 这是固定发布身份：不要删除或替换密钥，否则已安装设备必须先卸载才能安装新签名的 APK。
- 密钥与密码按项目要求随仓库保存；仓库公开时任何人都能取得，请控制仓库可见性，勿将 `signing/` 推送到不可信的 fork 或镜像。
