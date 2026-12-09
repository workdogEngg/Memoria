package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFlashDarkTheme
import kotlin.math.ceil
import kotlin.math.max

/**
 * Generates a single deterministic micro-grain tile once per process
 * so frosted glass surfaces render at full frame rate with zero per-frame allocation.
 */
private object FrostNoiseCache {
    val tile: ImageBitmap by lazy {
        val size = 96
        val pixels = IntArray(size * size)
        var seed = 0x5F3759DF
        for (i in pixels.indices) {
            seed = seed * 1664525 + 1013904223
            val v = (seed ushr 24) and 0xFF
            val tone = if (v > 127) 255 else 205
            val alpha = (v % 44) + 10
            pixels[i] = (alpha shl 24) or (tone shl 16) or (tone shl 8) or tone
        }
        Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
}

/**
 * Frosted watch-glass container with translucent frost texture, convex dome specular highlight,
 * lower-edge refraction catch-light, and a beveled glass rim.
 */
@Composable
fun WatchGlassSurface(
    shape: Shape,
    transparency: Float,
    modifier: Modifier = Modifier,
    accentTinted: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalFlashDarkTheme.current
    val clampedTransparency = transparency.coerceIn(0.15f, 0.90f)
    val fillAlpha = (1f - clampedTransparency).coerceIn(0.10f, 0.85f)

    val baseSurface = if (accentTinted) {
        MaterialTheme.colorScheme.primaryContainer
    } else if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val primaryTint = MaterialTheme.colorScheme.primary

    val effectiveFillAlpha = if (isDark) {
        fillAlpha
    } else {
        (fillAlpha + 0.08f).coerceAtMost(0.88f)
    }

    val topSpecularAlpha = if (isDark) 0.28f else 0.56f
    val domeGleamAlpha = if (isDark) 0.22f else 0.42f
    val bottomRefractAlpha = if (isDark) 0.16f else 0.26f
    val edgeDepthAlpha = if (isDark) 0.20f else 0.09f
    val frostGrainAlpha = (0.14f + fillAlpha * 0.14f).coerceIn(0.12f, 0.28f)

    val bevelBorder = BorderStroke(
        width = 1.25.dp,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = if (isDark) 0.46f else 0.80f),
                0.35f to Color.White.copy(alpha = if (isDark) 0.16f else 0.34f),
                0.78f to primaryTint.copy(alpha = if (isDark) 0.18f else 0.20f),
                1.0f to Color.White.copy(alpha = if (isDark) 0.26f else 0.48f)
            )
        )
    )

    // Subtle outer hairline gives the crystal separation over bright wallpapers without muddy shadow bleed
    val outerHairline = Color.Black.copy(alpha = if (isDark) 0.36f else 0.14f)

    Box(
        contentAlignment = contentAlignment,
        modifier = modifier
            .border(width = 0.6.dp, color = outerHairline, shape = shape)
            .clip(shape)
            .drawBehind {
                if (size.width <= 0f || size.height <= 0f) return@drawBehind

                // 1. Translucent glass body fill
                drawRect(color = baseSurface.copy(alpha = effectiveFillAlpha))

                // 2. Subtle dynamic accent warmth through the crystal
                drawRect(color = primaryTint.copy(alpha = effectiveFillAlpha * 0.12f))

                // 3. Tiled frosted micro-grain texture
                val noise = FrostNoiseCache.tile
                val cols = ceil(size.width / noise.width).toInt().coerceAtLeast(1)
                val rows = ceil(size.height / noise.height).toInt().coerceAtLeast(1)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        drawImage(
                            image = noise,
                            topLeft = Offset(
                                x = (c * noise.width).toFloat(),
                                y = (r * noise.height).toFloat()
                            ),
                            alpha = frostGrainAlpha
                        )
                    }
                }

                // 4. Convex watch-glass dome specular arc (top curve catch-light)
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = topSpecularAlpha),
                            0.24f to Color.White.copy(alpha = topSpecularAlpha * 0.45f),
                            0.52f to Color.Transparent,
                            0.82f to Color.Black.copy(alpha = edgeDepthAlpha),
                            1.0f to primaryTint.copy(alpha = bottomRefractAlpha)
                        )
                    )
                )

                // 5. Radial domed center-top lens bulge sheen
                val radius = max(size.width * 0.65f, size.height * 1.15f).coerceAtLeast(1f)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = domeGleamAlpha),
                            Color.White.copy(alpha = domeGleamAlpha * 0.25f),
                            Color.Transparent
                        ),
                        center = Offset(x = size.width * 0.5f, y = -size.height * 0.15f),
                        radius = radius
                    )
                )
            }
            .border(border = bevelBorder, shape = shape),
        content = content
    )
}
