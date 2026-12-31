# VIPCrack 发布签名

本目录保存 VIPCrack 的统一发布签名身份。本地 `assembleRelease` 与由
`v*` tag 触发的 GitHub Actions 发布工作流都使用这里的同一把密钥，
因此两条路径生成的 Release APK 可以由同一已安装版本覆盖升级。

| 项目 | 值 |
| --- | --- |
| Keystore | `signing/vipcrack-release.jks` |
| 配置 | `signing/keystore.properties` |
| 类型 / 算法 | PKCS12 / RSA 4096，SHA256withRSA |
| Alias | `vipcrack` |
| 有效期 | 10000 天 |
| 证书 SHA-256 | `95:BF:1C:76:20:C4:31:B5:A6:B6:03:A8:5A:61:07:90:21:FA:F1:8A:F2:77:5A:5E:CB:20:66:ED:69:FB:AD:1D` |

## 使用方式

`app/build.gradle` 默认读取 `signing/keystore.properties`，因此普通构建无需额外参数：

```bash
./gradlew assembleRelease
```

也支持用环境变量覆盖对应字段，便于在受控环境中改用 secrets：

| 环境变量 | 对应字段 |
| --- | --- |
| `VIPCRACK_STORE_FILE` | `storeFile`（相对于仓库根目录） |
| `VIPCRACK_STORE_PASSWORD` | `storePassword` |
| `VIPCRACK_KEY_ALIAS` | `keyAlias` |
| `VIPCRACK_KEY_PASSWORD` | `keyPassword` |

`assembleDebug` 仍使用 Android SDK 的 debug 签名，并且 applicationId 带
`.debug`，不会与正式版冲突。

## 注意

- 这是固定的发布身份。不要随意删除或替换密钥，否则已经安装发布版的设备必须先卸载，
  才能安装用新密钥签名的 APK。
- 项目要求把发布密钥与默认配置随仓库保存，以便本机和 GitHub Actions 共用同一签名。
  如果仓库公开，任何能访问仓库的人都能取得这些签名材料；请根据发布物的分发范围控制
  仓库可见性，或在 fork/镜像中改用独立的签名材料。
- 发布工作流会校验 APK 的签名证书 SHA-256 是否等于上表指纹，防止误用 debug 签名或其他密钥。
