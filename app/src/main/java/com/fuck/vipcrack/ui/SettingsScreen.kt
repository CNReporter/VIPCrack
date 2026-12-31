@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.fuck.vipcrack.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fuck.vipcrack.BuildConfig
import com.moriafly.salt.ui.ItemButton
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemLabelValueContainer
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.LabelValue
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.dialog.YesNoDialog
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.rememberScrollState
import com.moriafly.salt.ui.screen.ScreenCard
import com.moriafly.salt.ui.verticalScroll
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    systemDark: Boolean,
    bottomBarStyle: BottomBarStyle,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBottomBarStyleChange: (BottomBarStyle) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var launcherHidden by remember {
        mutableStateOf(!LauncherIconController.isLauncherVisible(context))
    }
    var updateStatus by remember {
        mutableStateOf("当前版本 v${BuildConfig.VERSION_NAME}，点击检查更新")
    }
    var updateBusy by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var pendingApk by remember { mutableStateOf<File?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingApk
        pendingApk = null
        if (file != null && UpdateManager.canInstall(context)) {
            updateStatus = "正在打开系统安装器…"
            runCatching { UpdateManager.install(context, file) }
                .onSuccess { updateStatus = "已打开系统安装器，请按系统提示完成安装" }
                .onFailure { updateStatus = "无法打开安装器：${it.message ?: "未知错误"}" }
        } else {
            updateStatus = "未授予安装未知应用权限，无法安装"
        }
    }

    fun startInstall(file: File) {
        if (UpdateManager.canInstall(context)) {
            updateStatus = "正在打开系统安装器…"
            runCatching { UpdateManager.install(context, file) }
                .onSuccess { updateStatus = "已打开系统安装器，请按系统提示完成安装" }
                .onFailure { updateStatus = "无法打开安装器：${it.message ?: "未知错误"}" }
            return
        }
        pendingApk = file
        updateStatus = "请允许 VIPCrack 安装未知应用，授权后返回重试"
        runCatching { permissionLauncher.launch(UpdateManager.permissionIntent(context)) }
            .onFailure {
                pendingApk = null
                updateStatus = "无法打开安装权限设置"
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(contentPadding.calculateTopPadding()))
        Spacer(Modifier.height(14.dp))

        ScreenCard(header = "外观") {
            ItemCheck(
                state = themeMode == ThemeMode.SYSTEM,
                onChange = { checked -> if (checked) onThemeModeChange(ThemeMode.SYSTEM) },
                text = "跟随系统",
                sub = "随系统深浅色自动切换"
            )
            ItemDivider()
            ItemCheck(
                state = themeMode == ThemeMode.LIGHT,
                onChange = { checked -> if (checked) onThemeModeChange(ThemeMode.LIGHT) },
                text = "亮色"
            )
            ItemDivider()
            ItemCheck(
                state = themeMode == ThemeMode.DARK,
                onChange = { checked -> if (checked) onThemeModeChange(ThemeMode.DARK) },
                text = "暗色"
            )
            ItemDivider()
            Text(
                text = themeModeDescription(themeMode, systemDark),
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                modifier = Modifier.innerPadding()
            )
            ItemDivider()
            ItemCheck(
                state = bottomBarStyle == BottomBarStyle.FLOATING,
                onChange = { checked ->
                    if (checked) onBottomBarStyleChange(BottomBarStyle.FLOATING)
                },
                text = "悬浮底栏",
                sub = "FloatingBottomBar 玻璃胶囊（默认）"
            )
            ItemDivider()
            ItemCheck(
                state = bottomBarStyle == BottomBarStyle.CLASSIC,
                onChange = { checked ->
                    if (checked) onBottomBarStyleChange(BottomBarStyle.CLASSIC)
                },
                text = "经典底栏",
                sub = "BottomBar 贴底全宽"
            )
        }
        Text(
            text = "当前底栏：${if (bottomBarStyle == BottomBarStyle.FLOATING) "悬浮" else "经典"}",
            style = SaltTheme.textStyles.sub,
            color = SaltTheme.colors.subText,
            modifier = Modifier.innerPadding()
        )

        ScreenCard(header = "功能") {
            ItemSwitcher(
                state = launcherHidden,
                onChange = { hidden ->
                    runCatching {
                        LauncherIconController.setLauncherVisible(context, !hidden)
                    }
                    launcherHidden = !LauncherIconController.isLauncherVisible(context)
                },
                text = "隐藏桌面图标",
                sub = "从桌面与抽屉移除图标；仍可从 LSPosed 与系统设置打开"
            )
        }

        ScreenCard(header = "更新") {
            ItemButton(
                onClick = {
                    if (updateBusy) return@ItemButton
                    updateBusy = true
                    updateStatus = "正在检查更新…"
                    scope.launch {
                        UpdateManager.fetchLatest()
                            .onSuccess { info ->
                                if (UpdateManager.isNewer(info.version, BuildConfig.VERSION_NAME)) {
                                    pendingUpdate = info
                                    updateStatus = "发现新版本 v${info.version}"
                                } else {
                                    updateStatus = "当前已是最新版本（v${BuildConfig.VERSION_NAME}）"
                                }
                            }
                            .onFailure {
                                updateStatus = "检查更新失败：${it.message ?: "网络异常"}"
                            }
                        updateBusy = false
                    }
                },
                text = "检查并更新",
                enabled = !updateBusy
            )
            ItemDivider()
            Text(
                text = updateStatus,
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                modifier = Modifier.innerPadding()
            )
        }

        ScreenCard(header = "项目信息") {
            ItemLabelValueContainer {
                LabelValue(label = "模块名", value = "VIPCrack")
                LabelValue(
                    label = "版本",
                    value = "${BuildConfig.VERSION_NAME}（versionCode ${BuildConfig.VERSION_CODE}）"
                )
                LabelValue(label = "包名", value = context.packageName)
                LabelValue(label = "框架", value = "libxposed API 102 · 静态作用域")
                LabelValue(label = "作者", value = "Leon")
                LabelValue(label = "仓库", value = "github.com/CNReporter/VIPCrack")
                LabelValue(label = "许可证", value = "MIT")
            }
        }

        Spacer(Modifier.height(contentPadding.calculateBottomPadding()))
    }

    val update = pendingUpdate
    if (update != null) {
        YesNoDialog(
            onDismissRequest = {
                if (!updateBusy) {
                    pendingUpdate = null
                    if (updateStatus.startsWith("发现新版本")) {
                        updateStatus = "已忽略本次更新，可稍后再次检查"
                    }
                }
            },
            onConfirm = {
                pendingUpdate = null
                if (!updateBusy) {
                    updateBusy = true
                    scope.launch {
                        updateStatus = "开始下载 v${update.version}…"
                        runCatching {
                            UpdateManager.download(context, update.downloadUrl) { percent ->
                                updateStatus = "正在下载 $percent%"
                            }
                        }.onSuccess { apk ->
                            updateStatus = "下载完成"
                            updateBusy = false
                            startInstall(apk)
                        }.onFailure {
                            updateStatus = "下载失败：${it.message ?: "网络异常"}"
                            updateBusy = false
                        }
                    }
                }
            },
            title = "发现新版本 v${update.version}",
            content = update.notes,
            cancelText = "稍后",
            confirmText = "立即下载"
        )
    }
}

private fun themeModeDescription(mode: ThemeMode, systemDark: Boolean): String = when (mode) {
    ThemeMode.SYSTEM -> "当前模式：跟随系统（系统为${if (systemDark) "暗色" else "亮色"}）"
    ThemeMode.LIGHT -> "当前模式：亮色"
    ThemeMode.DARK -> "当前模式：暗色"
}
