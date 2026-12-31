# 发布签名

项目 Release 使用固定的统一签名身份。密钥与密码**不随仓库提交**，而是存放在 GitHub Actions Secrets；本地构建使用同一份密钥的本地副本（已在 `.gitignore` 中忽略）或环境变量。两条路径产物签名一致，可互相覆盖升级。

| 项目 | 值 |
| --- | --- |
| Keystore 文件 | `signing/vipcrack-release.jks`（仅本地，Git 忽略） |
| 本地配置 | `signing/keystore.properties`（仅本地，Git 忽略） |
| 类型 / 算法 | PKCS12 / RSA 4096，SHA256withRSA |
| Alias | `vipcrack` |
| 有效期 | 10000 天 |
| 证书 SHA-256 | `68:90:A6:05:F5:C0:5B:7C:AE:81:01:01:DF:37:27:9A:5D:1A:90:34:9A:FE:AE:BD:0B:10:83:16:5F:B1:47:87` |

> 1.1.9 起使用上表所示的新密钥（旧密钥曾进入公开仓库历史，已废弃）。1.1.8 及更早的已装设备需先卸载旧版再安装 1.1.9+。

## GitHub Secrets

在仓库 Settings → Secrets and variables → Actions 中配置：

| Secret | 内容 |
| --- | --- |
| `VIPCRACK_KEYSTORE_B64` | `.jks` 文件的 Base64，例如 `base64 -w0 signing/vipcrack-release.jks` |
| `VIPCRACK_STORE_PASSWORD` | keystore 密码 |
| `VIPCRACK_KEY_PASSWORD` | key 密码（Alias 固定为 `vipcrack`） |

`release.yml` 在构建前将密钥解码到 runner 临时目录，并通过 `VIPCRACK_STORE_FILE`、`VIPCRACK_STORE_PASSWORD`、`VIPCRACK_KEY_ALIAS`、`VIPCRACK_KEY_PASSWORD` 注入构建，随后用 `apksigner` 校验证书指纹与上表一致；缺少任一 Secret 时发布失败。

## 本机构建

在本机 `signing/` 目录放好 `vipcrack-release.jks` 与 `keystore.properties`（均已被 `.gitignore` 忽略），直接执行 `./gradlew assembleRelease` 即可；也可用同名环境变量覆盖：

| 环境变量 | 字段 |
| --- | --- |
| `VIPCRACK_STORE_FILE` | `storeFile`（相对仓库根目录或绝对路径） |
| `VIPCRACK_STORE_PASSWORD` | `storePassword` |
| `VIPCRACK_KEY_ALIAS` | `keyAlias` |
| `VIPCRACK_KEY_PASSWORD` | `keyPassword` |

本机与 CI 都没有提供密钥时，`release` 构建回退到 debug 签名，仅用于编译检查，不用于发布。`assembleDebug` 始终使用 debug 签名并带 `.debug` applicationId。

## 注意

- 这是固定发布身份：不要删除或替换密钥，否则已安装设备必须先卸载才能安装新签名的 APK。
- GitHub Secrets 写入后无法读回，本机与离线备份必须保留那份 `.jks` 和密码。
- 旧密钥仍存在于公开的 Git 历史中，但已不再用于新版本；不要用旧身份发布任何东西。
