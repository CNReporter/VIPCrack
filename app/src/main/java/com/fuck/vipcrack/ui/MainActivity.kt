package com.fuck.vipcrack.ui

import android.app.Activity
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    val systemColors = rememberSystemColors(context)
    val configs = remember(dark) { SaltConfigs.default(isDarkTheme = dark) }
    val classicBarColors = remember(systemColors) { ClassicBottomBarColors.colors(systemColors) }
    SaltTheme(configs = configs, dynamicColors = systemColors) {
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
                val barBackground = ClassicBottomBarColors.background(dark)
                val barDivider = ClassicBottomBarColors.divider(dark)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(barBackground)
                        .navigationBarsPadding()
                ) {
                    SaltTheme(configs = configs, dynamicColors = classicBarColors) {
                        BottomBar(backgroundColor = barBackground) {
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
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(barDivider)
                    )
                }
            }
        }
    }
}
