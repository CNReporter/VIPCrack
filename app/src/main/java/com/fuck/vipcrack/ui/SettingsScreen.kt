@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.fuck.vipcrack.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.fuck.vipcrack.BuildConfig
import com.moriafly.salt.ui.ItemCheck
import com.moriafly.salt.ui.ItemDivider
import com.moriafly.salt.ui.ItemLabelValueContainer
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.LabelValue
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.innerPadding
import com.moriafly.salt.ui.rememberScrollState
import com.moriafly.salt.ui.screen.BasicScreen
import com.moriafly.salt.ui.screen.ScreenCard
import com.moriafly.salt.ui.verticalScroll

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    systemDark: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    var launcherHidden by remember {
        mutableStateOf(!LauncherIconController.isLauncherVisible(context))
    }

    BasicScreen(
        actionButton = null,
        title = "设置",
        contentPadding = contentPadding
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(padding.calculateTopPadding()))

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
            }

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

            ScreenCard(header = "项目信息") {
                ItemLabelValueContainer {
                    LabelValue(label = "模块名", value = "VIPCrack")
                    LabelValue(
                        label = "版本",
                        value = "${BuildConfig.VERSION_NAME}（versionCode ${BuildConfig.VERSION_CODE}）"
                    )
                    LabelValue(label = "包名", value = context.packageName)
                    LabelValue(label = "框架", value = "libxposed API 102 · 静态作用域")
                    LabelValue(label = "作者", value = "VIPCrack contributors")
                    LabelValue(label = "仓库", value = "github.com/CNReporter/VIPCrack")
                    LabelValue(label = "许可证", value = "MIT")
                }
            }

            Spacer(Modifier.height(padding.calculateBottomPadding()))
        }
    }
}

private fun themeModeDescription(mode: ThemeMode, systemDark: Boolean): String = when (mode) {
    ThemeMode.SYSTEM -> "当前模式：跟随系统（系统为${if (systemDark) "暗色" else "亮色"}）"
    ThemeMode.LIGHT -> "当前模式：亮色"
    ThemeMode.DARK -> "当前模式：暗色"
}
