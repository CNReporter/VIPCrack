package com.fuck.vipcrack.ui

import android.app.Activity
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.moriafly.salt.ui.BottomBar
import com.moriafly.salt.ui.BottomBarItem
import com.moriafly.salt.ui.Icon
import com.moriafly.salt.ui.SaltConfigs
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.UnstableSaltUiApi
import com.moriafly.salt.ui.bar.FloatingBottomBar
import com.moriafly.salt.ui.bar.FloatingBottomBarItem
import com.moriafly.salt.ui.ext.edgeToEdge
import com.moriafly.salt.ui.ext.safeMainIgnoringVisibility
import com.moriafly.salt.ui.material.GlassEffect
import com.moriafly.salt.ui.material.glass
import com.moriafly.salt.ui.material.glassSource
import com.moriafly.salt.ui.material.rememberGlassSource
import com.moriafly.salt.ui.screen.BasicScreenDefaults

class MainActivity : ComponentActivity() {

    @OptIn(UnstableSaltUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        edgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            VipCrackRoot()
        }
    }
}

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("主页", UiIcons.Home),
    SETTINGS("设置", UiIcons.Settings)
}

@OptIn(UnstableSaltUiApi::class)
@Composable
private fun VipCrackRoot() {
    val context = LocalContext.current
    var themeMode by remember { mutableStateOf(UiPrefs.load(context)) }
    var bottomBarStyle by remember { mutableStateOf(UiPrefs.loadBottomBarStyle(context)) }
    val configuration = LocalConfiguration.current
    val systemDark = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    SaltTheme(configs = SaltConfigs.default(isDarkTheme = dark)) {
        val view = LocalView.current
        val background = SaltTheme.colors.background
        SideEffect {
            val window = (view.context as Activity).window
            window.decorView.setBackgroundColor(background.toArgb())
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }

        var tab by rememberSaveable { mutableStateOf(AppTab.HOME) }
        BackHandler(enabled = tab != AppTab.HOME) { tab = AppTab.HOME }

        val glassSource = rememberGlassSource()
        val bottomBarHeight = 56.dp
        val bottomBarMargin = 12.dp
        val bottomBarInsets = WindowInsets.safeMainIgnoringVisibility
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            .asPaddingValues()
        val extraBottom = if (bottomBarStyle == BottomBarStyle.FLOATING) {
            bottomBarHeight + bottomBarMargin
        } else {
            bottomBarHeight
        }
        val contentPadding = BasicScreenDefaults.ContentPadding +
            PaddingValues(bottom = extraBottom)

        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource(glassSource)
            ) {
                when (tab) {
                    AppTab.HOME -> HomeScreen(contentPadding)
                    AppTab.SETTINGS -> SettingsScreen(
                        contentPadding = contentPadding,
                        themeMode = themeMode,
                        systemDark = systemDark,
                        bottomBarStyle = bottomBarStyle,
                        onThemeModeChange = { mode ->
                            themeMode = mode
                            UiPrefs.save(context, mode)
                        },
                        onBottomBarStyleChange = { style ->
                            bottomBarStyle = style
                            UiPrefs.saveBottomBarStyle(context, style)
                        }
                    )
                }
            }
            if (bottomBarStyle == BottomBarStyle.FLOATING) {
                FloatingBottomBar(
                    glassSource = glassSource,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottomBarInsets)
                        .padding(
                            start = bottomBarMargin,
                            end = bottomBarMargin,
                            bottom = bottomBarMargin
                        )
                        .height(bottomBarHeight)
                ) {
                    AppTab.entries.forEach { destination ->
                        FloatingBottomBarItem(
                            selected = tab == destination,
                            onClick = { tab = destination },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null
                                )
                            }
                        ) {
                            Text(text = destination.label)
                        }
                    }
                }
            } else {
                // 经典底栏：SaltUI 原生 BottomBar 叠在玻璃模糊之上，只有模糊与柔和投影，没有分界线。
                // 玻璃层四周外扩 1dp 再由外层裁剪，遮掉玻璃自带的 1dp 边缘高亮线。
                val classicShape = RoundedCornerShape(0.dp)
                val classicHeight = bottomBarHeight + bottomBarInsets.calculateBottomPadding()
                BoxWithConstraints(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(classicHeight)
                        .shadow(elevation = 8.dp, shape = classicShape, clip = false)
                        .clip(classicShape)
                ) {
                    Box(
                        modifier = Modifier
                            .requiredSize(
                                width = maxWidth + 2.dp,
                                height = maxHeight + 2.dp
                            )
                            .offset(x = (-1).dp, y = (-1).dp)
                            .glass(
                                source = glassSource,
                                shape = classicShape,
                                effect = GlassEffect.Blur
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        BottomBar(
                            backgroundColor = SaltTheme.colors.background.copy(alpha = 0f)
                        ) {
                            AppTab.entries.forEach { destination ->
                                BottomBarItem(
                                    state = tab == destination,
                                    onClick = { tab = destination },
                                    painter = rememberVectorPainter(destination.icon),
                                    text = destination.label
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
