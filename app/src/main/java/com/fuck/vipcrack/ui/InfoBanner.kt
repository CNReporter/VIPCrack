/*
 * 自绘例外说明：本文件是本次唯一允许自绘的文件（主页顶部多彩信息框）。
 * Canvas / drawBehind / graphicsLayer / Brush 渐变 / RoundedCornerShape / 颜色字面量
 * 仅允许出现在本文件内；所有色值集中在 InfoBannerColors 中（亮色 / 暗色各一套）。
 * 其余 UI 文件不得出现自绘代码；唯一的固定色值是 SystemColors.kt 中经典底栏的参考色值。
 */

@file:OptIn(com.moriafly.salt.ui.UnstableSaltUiApi::class)

package com.fuck.vipcrack.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fuck.vipcrack.BuildConfig
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text

/** 信息框的全部颜色：亮色 / 暗色各一套；主色使用 SaltTheme.colors.highlight。 */
internal object InfoBannerColors {

    data class Palette(
        val gradientStart: Color,
        val gradientMid: Color,
        val gradientEnd: Color,
        val glowA: Color,
        val glowB: Color,
        val glowC: Color,
        val sweep: Color,
        val statusDot: Color,
        val content: Color,
        val transparent: Color
    )

    private val Light = Palette(
        gradientStart = Color(0xFF0A3D91),
        gradientMid = Color(0xFF4A1E9E),
        gradientEnd = Color(0xFF0470E6),
        glowA = Color(0x8C38BDF8),
        glowB = Color(0x80A78BFA),
        glowC = Color(0x5CF472B6),
        sweep = Color(0x38FFFFFF),
        statusDot = Color(0xFF7DF3C4),
        content = Color(0xFFFFFFFF),
        transparent = Color(0x00FFFFFF)
    )

    private val Dark = Palette(
        gradientStart = Color(0xFF051E4D),
        gradientMid = Color(0xFF2B1066),
        gradientEnd = Color(0xFF0B5A8A),
        glowA = Color(0x8C0088FF),
        glowB = Color(0x7A8B5CF6),
        glowC = Color(0x52EC4899),
        sweep = Color(0x2EFFFFFF),
        statusDot = Color(0xFF5EEAD4),
        content = Color(0xFFFFFFFF),
        transparent = Color(0x00FFFFFF)
    )

    fun of(isDarkTheme: Boolean, primary: Color): Palette {
        val base = if (isDarkTheme) Dark else Light
        // 亮色直接用主题主色作为渐变末端（白字对比度约 4.7:1）；
        // 暗色主色 #0088FF 偏亮，与深蓝起点混合后仍保留主色色相并保证对比度 ≥ 4.5:1。
        val end = if (isDarkTheme) lerp(base.gradientStart, primary, 0.55f) else primary
        return base.copy(gradientEnd = end)
    }
}

@Composable
fun InfoBanner(modifier: Modifier = Modifier) {
    val palette = InfoBannerColors.of(SaltTheme.configs.isDarkTheme, SaltTheme.colors.highlight)
    val textStyles = SaltTheme.textStyles
    val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()

    var driftA: State<Float>? = null
    var driftB: State<Float>? = null
    var driftC: State<Float>? = null
    var sweep: State<Float>? = null
    var breath: State<Float>? = null
    if (animatorsEnabled) {
        val transition = rememberInfiniteTransition(label = "info-banner")
        driftA = transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Reverse),
            label = "driftA"
        )
        driftB = transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Reverse),
            label = "driftB"
        )
        driftC = transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Reverse),
            label = "driftC"
        )
        sweep = transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
            label = "sweep"
        )
        breath = transition.animateFloat(
            initialValue = 1f, targetValue = 0.5f,
            animationSpec = infiniteRepeatable(
                tween(950, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "breath"
        )
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = SaltTheme.dimens.padding,
                end = SaltTheme.dimens.padding,
                top = SaltTheme.dimens.padding * 0.5f,
                bottom = SaltTheme.dimens.padding * 0.5f
            )
            .clip(shape)
            .drawBehind {
                drawInfoBanner(
                    palette = palette,
                    driftA = driftA?.value ?: 0f,
                    driftB = driftB?.value ?: 0f,
                    driftC = driftC?.value ?: 0f,
                    sweep = sweep?.value ?: 0f
                )
            }
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                text = "LSPOSED · LOCAL MODULE",
                style = textStyles.sub,
                color = palette.content.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "VIPCrack",
                style = textStyles.largeTitle,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME} · LSPosed 本地模块",
                style = textStyles.main,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .graphicsLayer {
                            val value = breath?.value ?: 1f
                            alpha = value
                            scaleX = 0.72f + value * 0.28f
                            scaleY = 0.72f + value * 0.28f
                        }
                        .drawBehind { drawCircle(color = palette.statusDot) }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "已适配 ${AdaptedApps.size} 个应用",
                    style = textStyles.main,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun DrawScope.drawInfoBanner(
    palette: InfoBannerColors.Palette,
    driftA: Float,
    driftB: Float,
    driftC: Float,
    sweep: Float
) {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(palette.gradientStart, palette.gradientMid, palette.gradientEnd),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    drawGlow(
        color = palette.glowA,
        center = Offset(size.width * (0.92f - 0.10f * driftA), size.height * (0.02f + 0.22f * driftA)),
        radius = size.height * 1.05f
    )
    drawGlow(
        color = palette.glowB,
        center = Offset(size.width * (0.02f + 0.16f * driftB), size.height * (0.98f - 0.18f * driftB)),
        radius = size.height * 0.95f
    )
    drawGlow(
        color = palette.glowC,
        center = Offset(size.width * (0.30f + 0.10f * driftC), size.height * (0.34f + 0.14f * driftC)),
        radius = size.height * 0.75f
    )
    val bandWidth = size.width * 0.28f
    val sweepX = -bandWidth + sweep * (size.width + bandWidth * 1.4f)
    rotate(degrees = 16f, pivot = Offset(size.width / 2f, size.height / 2f)) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(palette.transparent, palette.sweep, palette.transparent),
                start = Offset(sweepX, 0f),
                end = Offset(sweepX + bandWidth, 0f)
            ),
            topLeft = Offset(sweepX, -size.height),
            size = Size(bandWidth, size.height * 3f)
        )
    }
}

private fun DrawScope.drawGlow(color: Color, center: Offset, radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color, color.copy(alpha = 0f)),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
