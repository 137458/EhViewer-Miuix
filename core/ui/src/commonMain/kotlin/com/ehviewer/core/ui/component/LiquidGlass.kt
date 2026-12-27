package com.ehviewer.core.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ehviewer.core.ui.liquid.lens
import com.ehviewer.core.ui.liquid.vibrancy
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.material.EdgeLightSource
import top.yukonga.miuix.kmp.material.EdgePeak
import top.yukonga.miuix.kmp.material.EdgeStroke
import top.yukonga.miuix.kmp.material.edgeStroke
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DefaultBlurRadius = 20.dp
private val DefaultCornerRadius = 24.dp
private const val DEFAULT_REFRACTION_RATIO = 0.12f
private const val DEFAULT_CHROMATIC_ABERRATION = 0.15f
private const val PRESSED_SCALE = 0.96f

val LiquidGlassHighlightLight = EdgeStroke(
    width = 1.dp,
    bevel = 2.8.dp,
    color = Color.White.copy(alpha = 0.08f),
    primary = EdgeLightSource(
        x = 0.5f,
        y = -0.2f,
        z = -0.15f,
        color = Color.White,
        intensity = 0.55f,
    ),
    secondary = EdgeLightSource(
        x = 0.5f,
        y = 0.85f,
        z = -0.5f,
        color = Color.White,
        intensity = 0.3f,
    ),
    peak = EdgePeak.Dual,
)

val LiquidGlassHighlightDark = EdgeStroke(
    width = 0.8.dp,
    bevel = 2.0.dp,
    color = Color.White.copy(alpha = 0.12f),
    primary = EdgeLightSource(
        x = 0.5f,
        y = -0.15f,
        z = -0.1f,
        color = Color.White,
        intensity = 0.65f,
    ),
    secondary = EdgeLightSource(
        x = 0.5f,
        y = 0.8f,
        z = -0.45f,
        color = Color.White,
        intensity = 0.25f,
    ),
    peak = EdgePeak.Dual,
)

val LocalBackdrop = compositionLocalOf<LayerBackdrop?> { null }

fun Modifier.blurBackdropSource(backdrop: LayerBackdrop?): Modifier = if (backdrop != null) this.layerBackdrop(backdrop) else this

@Composable
fun Modifier.backdropBlur(
    backdrop: Backdrop?,
    shape: Shape = RoundedCornerShape(0.dp),
    blurRadius: Dp = 20.dp,
    tintColor: Color = Color.Unspecified,
    tintAlpha: Float = 0.96f,
): Modifier {
    val effectMode = resolveBackdropEffectMode(
        hasBackdrop = backdrop != null,
        supportsRuntimeShader = isRuntimeShaderSupported(),
        preference = BackdropEffectPreference.Blur,
    )
    val color = if (tintColor != Color.Unspecified) tintColor else Color.White
    return if (effectMode == BackdropEffectMode.Blur && backdrop != null) {
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                blur(blurRadius.toPx(), blurRadius.toPx())
            },
            onDrawSurface = { drawRect(color.copy(alpha = tintAlpha)) },
        )
    } else {
        this.background(color.copy(alpha = tintAlpha), shape)
    }
}

@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop?,
    shape: Shape? = null,
    blurRadius: Dp = 20.dp,
    tintColor: Color = Color.Unspecified,
    tintAlpha: Float = 0.45f,
): Modifier {
    val resolvedShape = shape ?: rememberEhSquircleShape(32.dp)
    // 高光随当前主题取明/暗预设，与 LiquidGlass、LiquidGlassSurface 保持一致
    val highlight = if (MiuixTheme.colorScheme.surface.luminance() < 0.5f) {
        LiquidGlassHighlightDark
    } else {
        LiquidGlassHighlightLight
    }
    val highlightAlpha = if (MiuixTheme.colorScheme.surface.luminance() < 0.5f) 0.9f else 0.85f
    val effectMode = resolveBackdropEffectMode(
        hasBackdrop = backdrop != null,
        supportsRuntimeShader = isRuntimeShaderSupported(),
    )
    val color = if (tintColor != Color.Unspecified) tintColor else Color.White
    return when (effectMode) {
        BackdropEffectMode.LiquidGlass -> this.drawBackdrop(
            backdrop = requireNotNull(backdrop),
            shape = { resolvedShape },
            effects = {
                padding = maxOf(padding, 40.dp.toPx())
                vibrancy()
                blur(blurRadius.toPx(), blurRadius.toPx())
                lens(16.dp.toPx(), 20.dp.toPx())
            },
            onDrawSurface = { drawRect(color.copy(alpha = tintAlpha)) },
        ).edgeStroke(shape = resolvedShape, stroke = highlight, alpha = highlightAlpha)
        BackdropEffectMode.Blur -> backdropBlur(
            backdrop = backdrop,
            shape = resolvedShape,
            blurRadius = blurRadius,
            tintColor = tintColor,
            tintAlpha = tintAlpha,
        )
        BackdropEffectMode.Solid -> this.background(color.copy(alpha = tintAlpha), resolvedShape)
    }
}

@Composable
fun LiquidGlass(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = DefaultCornerRadius,
    blurRadius: Dp = DefaultBlurRadius,
    refractionRatio: Float = DEFAULT_REFRACTION_RATIO,
    chromaticAberration: Float = DEFAULT_CHROMATIC_ABERRATION,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val shape = rememberEhSquircleShape(cornerRadius)
    val effectMode = resolveBackdropEffectMode(
        hasBackdrop = backdrop != null,
        supportsRuntimeShader = isRuntimeShaderSupported(),
    )
    if (effectMode != BackdropEffectMode.LiquidGlass || !enabled) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(MiuixTheme.colorScheme.surfaceContainer, shape),
            content = content,
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale = remember { Animatable(1f) }
    LaunchedEffect(isPressed) {
        pressScale.animateTo(
            targetValue = if (isPressed) PRESSED_SCALE else 1f,
            animationSpec = spring(
                dampingRatio = 0.7f,
                stiffness = 400f,
            ),
        )
    }

    val highlight = remember(isDark) {
        if (isDark) LiquidGlassHighlightDark else LiquidGlassHighlightLight
    }

    val density = LocalDensity.current
    val blurRadiusPx = with(density) { blurRadius.toPx() }
    val refractionAmountPx = blurRadiusPx * refractionRatio.coerceIn(0.08f, 0.15f)

    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {},
            )
            .graphicsLayer {
                scaleX = pressScale.value
                scaleY = pressScale.value
            }
            .clip(shape)
            .drawBackdrop(
                backdrop = requireNotNull(backdrop),
                shape = { shape },
                effects = {
                    padding = maxOf(padding, 40.dp.toPx())
                    vibrancy()
                    blur(blurRadiusPx, blurRadiusPx)
                    lens(
                        refractionHeight = blurRadiusPx * 0.9f,
                        refractionAmount = refractionAmountPx,
                        depthEffect = true,
                        chromaticAberration = chromaticAberration,
                    )
                },
                onDrawSurface = {
                    drawRect(
                        color = if (isDark) {
                            Color.White.copy(alpha = 0.03f)
                        } else {
                            Color.White.copy(alpha = 0.06f)
                        },
                    )
                },
            )
            .edgeStroke(
                shape = shape,
                stroke = highlight,
                alpha = if (isDark) 0.9f else 0.85f,
            ),
        content = content,
    )
}

@Composable
fun LiquidGlassIconButton(
    backdrop: Backdrop?,
    imageVector: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    shape: Shape = CircleShape,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    val surfaceColor = MiuixTheme.colorScheme.surface
    Box(
        modifier = modifier
            .size(size)
            .liquidGlass(
                backdrop = backdrop,
                shape = shape,
                tintColor = surfaceColor,
                tintAlpha = 0.50f,
            )
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}
