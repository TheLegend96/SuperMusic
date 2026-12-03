package com.music.bitchord.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import kotlin.math.PI
import kotlin.math.sin

/** Palette tokens derived from Vibe's obsidian & violet-magenta neon wave identity. */
object VibeTokens {
    val ObsidianVoid = Color(0xFF050409)
    val ObsidianSurface = Color(0xFF0E0B16)
    val ObsidianSurfaceVariant = Color(0xFF171324)
    val ObsidianOutline = Color(0xFF2B2440)
    val ObsidianMutedText = Color(0xFFA099B5)

    val StudioBackground = Color(0xFFFCFBFF)
    val StudioSurface = Color(0xFFF5F3FA)
    val StudioSurfaceVariant = Color(0xFFECE8F7)
    val StudioOutline = Color(0xFFDFD8F0)
    val StudioMutedText = Color(0xFF5D5673)

    val NeonViolet = Color(0xFFB388FF)
    val OnNeonViolet = Color(0xFF090512)
    val DeepViolet = Color(0xFF6D28D9)
    val PlasmaViolet = Color(0xFF8B5CF6)
    val PlasmaMagenta = Color(0xFFD946EF)
    val HotFilament = Color(0xFFE879F9)

    /** Subtle top-lit rim border gradient for floating glass pills (MiniPlayer & FloatingBottomBar). */
    fun glassRimBrush(dark: Boolean): Brush = Brush.horizontalGradient(
        colors = if (dark) {
            listOf(
                NeonViolet.copy(alpha = 0.24f),
                HotFilament.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.08f),
                NeonViolet.copy(alpha = 0.16f),
            )
        } else {
            listOf(
                DeepViolet.copy(alpha = 0.20f),
                PlasmaMagenta.copy(alpha = 0.12f),
                Color.Black.copy(alpha = 0.06f),
                DeepViolet.copy(alpha = 0.14f),
            )
        },
    )

    fun activePillBrush(dark: Boolean): Brush = Brush.horizontalGradient(
        colors = if (dark) {
            listOf(
                PlasmaViolet.copy(alpha = 0.22f),
                PlasmaMagenta.copy(alpha = 0.14f),
            )
        } else {
            listOf(
                DeepViolet.copy(alpha = 0.14f),
                PlasmaMagenta.copy(alpha = 0.09f),
            )
        },
    )
}

/**
 * Whisper-soft twin neon wave wash tucked cleanly behind the Home header/logo,
 * fading out completely before the shelf cards so text and artwork keep clean contrast.
 */
@Composable
fun VibePlasmaHeaderWash(
    surfaceBackground: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = surfaceBackground.luminance() < 0.5f
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Soft radial violet aura behind the top-left Vibe mark
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    VibeTokens.PlasmaViolet.copy(alpha = if (isDark) 0.14f else 0.07f),
                    VibeTokens.PlasmaMagenta.copy(alpha = if (isDark) 0.07f else 0.03f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.22f, h * 0.34f),
                radius = w * 0.68f,
            ),
            radius = w * 0.68f,
            center = Offset(w * 0.22f, h * 0.34f),
        )

        fun drawHorizonWave(yBase: Float, amplitude: Float, phase: Float, brush: Brush, strokeWidth: Float) {
            val path = Path()
            val steps = 36
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = w * t
                val slopeY = yBase - h * 0.10f * t
                val y = slopeY + (sin(t * PI * 2.0 + phase) * amplitude).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                brush = brush,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }

        // Primary ambient wave + delicate filament hairline fade-out
        val auraAlpha = if (isDark) 0.12f else 0.055f
        val lineAlpha = if (isDark) 0.22f else 0.11f
        drawHorizonWave(
            yBase = h * 0.48f,
            amplitude = h * 0.09f,
            phase = 0.4f,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    VibeTokens.PlasmaViolet.copy(alpha = auraAlpha),
                    VibeTokens.PlasmaMagenta.copy(alpha = auraAlpha * 0.9f),
                    Color.Transparent,
                ),
            ),
            strokeWidth = h * 0.18f,
        )
        drawHorizonWave(
            yBase = h * 0.46f,
            amplitude = h * 0.085f,
            phase = 0.4f,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    VibeTokens.NeonViolet.copy(alpha = lineAlpha),
                    VibeTokens.HotFilament.copy(alpha = lineAlpha),
                    Color.Transparent,
                ),
            ),
            strokeWidth = 2.5f,
        )
        drawHorizonWave(
            yBase = h * 0.56f,
            amplitude = h * 0.065f,
            phase = -0.6f,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    VibeTokens.PlasmaMagenta.copy(alpha = lineAlpha * 0.72f),
                    VibeTokens.NeonViolet.copy(alpha = lineAlpha * 0.55f),
                    Color.Transparent,
                ),
            ),
            strokeWidth = 1.6f,
        )

        // Bottom feather scrim guaranteeing 0 hard boundary into the scroll feed below
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.55f to Color.Transparent,
                1f to surfaceBackground,
            ),
        )
    }
}
