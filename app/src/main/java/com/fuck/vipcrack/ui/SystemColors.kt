package com.fuck.vipcrack.ui

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.moriafly.salt.ui.SaltColors
import com.moriafly.salt.ui.SaltDynamicColors

/**
 * 应用整体配色直接取系统动态取色（Material You，Android 12+），
 * 低版本回退 SaltUI 默认配色。
 *
 * SaltUI 官方说明：自定义配色通过 [SaltColors] 与 Material 3 配色方案映射。
 */
@Composable
fun rememberSystemColors(context: Context): SaltDynamicColors {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return remember { SaltDynamicColors.default() }
    }
    val lightScheme = dynamicLightColorScheme(context)
    val darkScheme = dynamicDarkColorScheme(context)
    return remember(lightScheme, darkScheme) {
        SaltDynamicColors(
            light = lightScheme.toSaltColors(isDark = false),
            dark = darkScheme.toSaltColors(isDark = true)
        )
    }
}

private fun ColorScheme.toSaltColors(isDark: Boolean): SaltColors {
    // 以 SaltUI 默认配色为底（保留卡片半透明底、弹窗、成功/警告/错误色），
    // 主色、文字色与页面底色直接替换为系统取色。
    val base = if (isDark) SaltColors.defaultDark() else SaltColors.defaultLight()
    return base.copy(
        highlight = primary,
        text = onSurface,
        subText = onSurfaceVariant,
        background = surface,
        stroke = onSurfaceVariant.copy(alpha = if (isDark) 0.1f else 0.15f),
        onHighlight = onPrimary
    )
}

/**
 * 经典底栏的固定色值：不透明底色与顶部 1dp 分隔线。
 * 未选中项由 SaltUI 默认次级文字色按 50% 透明度绘制，正好落在参考色值上。
 */
internal object ClassicBottomBarColors {
    private val LightBackground = Color(0xFFF8F8F8)
    private val DarkBackground = Color(0xFF222222)
    private val LightDivider = Color(0xFFFAFAFA)
    private val DarkDivider = Color(0xFF3C3C3C)
    private val LightInactive = SaltColors.defaultLight().subText
    private val DarkInactive = SaltColors.defaultDark().subText

    fun background(isDark: Boolean): Color = if (isDark) DarkBackground else LightBackground

    fun divider(isDark: Boolean): Color = if (isDark) DarkDivider else LightDivider

    /** 底栏内部配色：选中项（highlight）跟随系统主色，未选中项对齐参考底栏。 */
    fun colors(systemColors: SaltDynamicColors): SaltDynamicColors = SaltDynamicColors(
        light = systemColors.light.copy(subText = LightInactive),
        dark = systemColors.dark.copy(subText = DarkInactive)
    )
}
