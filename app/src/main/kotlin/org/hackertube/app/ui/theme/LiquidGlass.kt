package org.hackertube.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Immutable
data class PerformanceConfig(
  val isLowEnd: Boolean = false,
  val enableAmbientGlow: Boolean = true,
  val enableSpringBounce: Boolean = true,
  val enableShimmerTransitions: Boolean = true,
  val enableLiveBackdropBlur: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
)

val LocalPerformanceConfig = compositionLocalOf { PerformanceConfig() }

@Immutable
data class LiquidGlassPalette(
  val isDark: Boolean,
  val baseBackground: Color,
  val ambientOrange: Color,
  val ambientBlue: Color,
  val ambientIndigo: Color,
  val glassSurface: Color,
  val glassElevated: Color,
  val glassChromeBlurred: Color,
  val glassChromeFallback: Color,
  val glassPillActive: Color,
  val glassPillBorder: Color,
  val glassPillShadow: Color,
  val specularTop: Color,
  val specularMid: Color,
  val specularBottom: Color,
  val rimHighlight: Color,
  val rimMid: Color,
  val rimShadow: Color,
  val outerHairline: Color,
  val innerGlow: Color,
)

val DarkLiquidGlassPalette = LiquidGlassPalette(
  isDark = true,
  baseBackground = Color(0xFF06080D),
  ambientOrange = Color(0xFF070A12),
  ambientBlue = Color(0xFF0E1422),
  ambientIndigo = Color(0xFF07090F),
  glassSurface = Color(0x72151924),
  glassElevated = Color(0xD8171B26),
  glassChromeBlurred = Color(0x52141822),
  glassChromeFallback = Color(0xCC131722),
  glassPillActive = Color(0x2EFFFFFF),
  glassPillBorder = Color(0x88FFFFFF),
  glassPillShadow = Color(0x40000000),
  specularTop = Color(0x28FFFFFF),
  specularMid = Color(0x07FFFFFF),
  specularBottom = Color(0x14FFFFFF),
  rimHighlight = Color(0xA8FFFFFF),
  rimMid = Color(0x2893C5FD),
  rimShadow = Color(0x58FFFFFF),
  outerHairline = Color(0x22000000),
  innerGlow = Color(0x22FFFFFF),
)

val LightLiquidGlassPalette = LiquidGlassPalette(
  isDark = false,
  baseBackground = Color(0xFFDCE6F4),
  ambientOrange = Color(0xFFD2E0F3),
  ambientBlue = Color(0xFFEDF3FB),
  ambientIndigo = Color(0xFFD5E2F3),
  glassSurface = Color(0xA2FFFFFF),
  glassElevated = Color(0xDCFFFFFF),
  glassChromeBlurred = Color(0x94FFFFFF),
  glassChromeFallback = Color(0xCCFFFFFF),
  glassPillActive = Color(0xE8FFFFFF),
  glassPillBorder = Color(0xFFFFFFFF),
  glassPillShadow = Color(0x1E0F172A),
  specularTop = Color(0xEBFFFFFF),
  specularMid = Color(0x4CFFFFFF),
  specularBottom = Color(0x84FFFFFF),
  rimHighlight = Color(0xFFFFFFFF),
  rimMid = Color(0x78A8C5EC),
  rimShadow = Color(0xF0FFFFFF),
  outerHairline = Color(0x1A0F172A),
  innerGlow = Color(0x88FFFFFF),
)

val LocalLiquidGlassPalette = compositionLocalOf { DarkLiquidGlassPalette }

@Composable
fun rememberManagedGraphicsLayer(): GraphicsLayer {
  val graphicsContext = LocalGraphicsContext.current
  val layer = remember(graphicsContext) { graphicsContext.createGraphicsLayer() }
  DisposableEffect(graphicsContext, layer) {
    onDispose { graphicsContext.releaseGraphicsLayer(layer) }
  }
  return layer
}

class LiquidBackdropState(
  val layer: GraphicsLayer,
) {
  var originInRoot by mutableStateOf(Offset.Zero)
  var isRecording: Boolean = false
    internal set
}

/**
 * Provides a shared backdrop GraphicsLayer on API 31+ high/normal devices so floating glass bars
 * render genuine iPhone-style real-time backdrop blur of scrolling content behind them.
 */
@Composable
fun rememberLiquidBackdropLayer(): LiquidBackdropState? {
  val perf = LocalPerformanceConfig.current
  return if (!perf.isLowEnd && perf.enableLiveBackdropBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val layer = rememberManagedGraphicsLayer()
    remember(layer) { LiquidBackdropState(layer) }
  } else {
    null
  }
}

fun Modifier.captureLiquidBackdrop(
  backdrop: LiquidBackdropState?,
  enabled: Boolean = true,
): Modifier {
  if (backdrop == null || !enabled) return this
  return this
    .onGloballyPositioned { coords ->
      backdrop.originInRoot = coords.positionInRoot()
    }
    .drawWithContent {
      backdrop.isRecording = true
      try {
        backdrop.layer.record {
          this@drawWithContent.drawContent()
        }
      } finally {
        backdrop.isRecording = false
      }
      drawLayer(backdrop.layer)
    }
}

@Composable
fun LiquidBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalLiquidGlassPalette.current
  val perf = LocalPerformanceConfig.current

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(palette.baseBackground)
      .drawWithCache {
        val base = palette.baseBackground
        if (!perf.enableAmbientGlow || perf.isLowEnd || size.width <= 0f || size.height <= 0f) {
          onDrawBehind { drawRect(base) }
        } else {
          // Clean, atmospheric iOS 26 glass studio backdrop so translucent glass panels visibly refract depth
          val canvasBrush = Brush.verticalGradient(
            0f to palette.ambientOrange,
            0.46f to palette.ambientBlue,
            1f to palette.ambientIndigo,
            startY = 0f,
            endY = size.height,
          )
          val centerLuminance = Brush.radialGradient(
            colors = if (palette.isDark) {
              listOf(Color(0x283B82F6), Color.Transparent)
            } else {
              listOf(Color(0x66FFFFFF), Color.Transparent)
            },
            center = Offset(size.width * 0.5f, size.height * 0.34f),
            radius = size.maxDimension * 0.62f,
          )
          onDrawBehind {
            drawRect(brush = canvasBrush)
            drawRect(brush = centerLuminance)
          }
        }
      },
    content = content,
  )
}

/**
 * Premium iPhone-inspired Liquid Glass surface.
 * Uses a zero-allocation drawWithCache fast path when [backdropLayer] is null (all list cards/chips)
 * so 120Hz scrolling stays locked even on low-end devices. When [backdropLayer] is provided on API 31+
 * devices, renders real-time optical backdrop refraction underneath translucent glass chrome.
 */
fun Modifier.liquidGlass(
  palette: LiquidGlassPalette,
  shape: Shape = RoundedCornerShape(24.dp),
  elevated: Boolean = false,
  isChrome: Boolean = false,
  activeTint: Color? = null,
  borderWidth: Dp = 1.dp,
  backdropLayer: LiquidBackdropState? = null,
): Modifier {
  if (backdropLayer == null) {
    return this
      .clip(shape)
      .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val fillColor = when {
          activeTint != null -> activeTint
          isChrome -> palette.glassChromeFallback
          elevated -> palette.glassElevated
          else -> palette.glassSurface
        }
        // iOS 26 specular glaze + inner bounce integrated cleanly with the translucent body
        val glassBodyBrush = Brush.verticalGradient(
          0f to palette.specularTop.compositeOver(fillColor),
          0.18f to palette.specularMid.compositeOver(fillColor),
          0.56f to fillColor,
          0.84f to fillColor,
          1f to palette.specularBottom.compositeOver(fillColor),
          startY = 0f,
          endY = size.height,
        )
        val rimBrush = Brush.linearGradient(
          0f to palette.rimHighlight,
          0.48f to palette.rimMid,
          1f to palette.rimShadow,
          start = Offset.Zero,
          end = Offset(size.width, size.height),
        )
        val strokePx = borderWidth.toPx()
        val outerStrokePx = 0.55.dp.toPx()
        val rr = (outline as? Outline.Rounded)?.roundRect
        val uniformCr = if (rr != null && rr.topLeftCornerRadius == rr.bottomRightCornerRadius) {
          rr.topLeftCornerRadius
        } else {
          null
        }

        onDrawBehind {
          if (uniformCr != null) {
            drawRoundRect(brush = glassBodyBrush, size = size, cornerRadius = uniformCr)
            // Outer hairline definition makes white glass edges crisp against light backgrounds
            drawRoundRect(
              color = palette.outerHairline,
              topLeft = Offset(outerStrokePx * 0.5f, outerStrokePx * 0.5f),
              size = Size(
                (size.width - outerStrokePx).coerceAtLeast(0f),
                (size.height - outerStrokePx).coerceAtLeast(0f),
              ),
              cornerRadius = uniformCr,
              style = Stroke(width = outerStrokePx),
            )
            // Inner luminous iOS 26 specular bevel rim
            drawRoundRect(
              brush = rimBrush,
              topLeft = Offset(strokePx * 0.7f, strokePx * 0.7f),
              size = Size(
                (size.width - strokePx * 1.4f).coerceAtLeast(0f),
                (size.height - strokePx * 1.4f).coerceAtLeast(0f),
              ),
              cornerRadius = uniformCr,
              style = Stroke(width = strokePx),
            )
          } else {
            drawOutline(outline = outline, brush = glassBodyBrush)
            drawOutline(outline = outline, color = palette.outerHairline, style = Stroke(width = outerStrokePx))
            drawOutline(outline = outline, brush = rimBrush, style = Stroke(width = strokePx))
          }
        }
      }
  }

  return composed {
    var rootOffset by remember { mutableStateOf(Offset.Zero) }
    val localBlurLayer = rememberManagedGraphicsLayer()

    this
      .onGloballyPositioned { coords ->
        rootOffset = coords.positionInRoot()
      }
      .clip(shape)
      .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipPath = Path().apply { addOutline(outline) }
        val fillColor = when {
          activeTint != null -> activeTint
          isChrome -> palette.glassChromeBlurred
          elevated -> palette.glassElevated
          else -> palette.glassSurface
        }
        val glassBodyBrush = Brush.verticalGradient(
          0f to palette.specularTop.compositeOver(fillColor),
          0.18f to palette.specularMid.compositeOver(fillColor),
          0.56f to fillColor,
          0.84f to fillColor,
          1f to palette.specularBottom.compositeOver(fillColor),
          startY = 0f,
          endY = size.height,
        )
        val rimBrush = Brush.linearGradient(
          0f to palette.rimHighlight,
          0.48f to palette.rimMid,
          1f to palette.rimShadow,
          start = Offset.Zero,
          end = Offset(size.width, size.height),
        )
        val strokePx = borderWidth.toPx()
        val outerStrokePx = 0.55.dp.toPx()
        // 0.20x downsample + 13px blur gives ~65px creamy optical bokeh at 1/25 GPU fill cost
        val blurW = (size.width * 0.20f).roundToInt().coerceAtLeast(1)
        val blurH = (size.height * 0.20f).roundToInt().coerceAtLeast(1)
        val downScaleX = if (size.width > 0f) blurW / size.width else 0.20f
        val downScaleY = if (size.height > 0f) blurH / size.height else 0.20f
        val upScaleX = if (blurW > 0) size.width / blurW.toFloat() else 5f
        val upScaleY = if (blurH > 0) size.height / blurH.toFloat() else 5f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          localBlurLayer.renderEffect = BlurEffect(13f, 13f, TileMode.Clamp)
        }

        onDrawBehind {
          if (!backdropLayer.isRecording && size.width > 0f && size.height > 0f) {
            val dx = backdropLayer.originInRoot.x - rootOffset.x
            val dy = backdropLayer.originInRoot.y - rootOffset.y
            localBlurLayer.record(size = IntSize(blurW, blurH)) {
              scale(scaleX = downScaleX, scaleY = downScaleY, pivot = Offset.Zero) {
                translate(left = dx, top = dy) {
                  drawLayer(backdropLayer.layer)
                }
              }
            }
            clipPath(clipPath) {
              scale(scaleX = upScaleX, scaleY = upScaleY, pivot = Offset.Zero) {
                drawLayer(localBlurLayer)
              }
            }
          }
          drawOutline(outline = outline, brush = glassBodyBrush)
          drawOutline(outline = outline, color = palette.outerHairline, style = Stroke(width = outerStrokePx))
          drawOutline(outline = outline, brush = rimBrush, style = Stroke(width = strokePx))
        }
      }
  }
}

fun Modifier.liquidGlassShadow(
  cornerRadius: Dp = 32.dp,
  isDark: Boolean,
): Modifier = this.drawWithCache {
  val r = cornerRadius.toPx()
  val spreads = listOf(8.dp.toPx(), 5.dp.toPx(), 3.dp.toPx(), 1.2.dp.toPx())
  val yOffsets = listOf(5.dp.toPx(), 3.dp.toPx(), 1.8.dp.toPx(), 0.8.dp.toPx())
  val alphas = if (isDark) {
    listOf(0.06f, 0.08f, 0.10f, 0.12f)
  } else {
    listOf(0.022f, 0.032f, 0.044f, 0.060f)
  }
  val cornerRadii = spreads.map { s -> CornerRadius(r + s * 0.6f, r + s * 0.6f) }
  val colors = alphas.map { a -> Color.Black.copy(alpha = a) }

  onDrawBehind {
    for (i in spreads.indices) {
      val s = spreads[i]
      drawRoundRect(
        color = colors[i],
        topLeft = Offset(-s * 0.5f, yOffsets[i]),
        size = Size(size.width + s, size.height + s),
        cornerRadius = cornerRadii[i],
      )
    }
  }
}

fun Modifier.liquidHighlightPill(
  cornerRadius: Dp = 28.dp,
  fill: Color,
  borderColor: Color,
  shadowColor: Color = Color.Transparent,
): Modifier = this.drawWithCache {
  val r = cornerRadius.toPx()
  val cr = CornerRadius(r, r)
  val strokePx = 0.75.dp.toPx()
  val shadowPad = 1.5.dp.toPx()
  val sheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.18f),
    0.42f to Color.White.copy(alpha = 0.04f),
    1f to Color.Transparent,
    startY = 0f,
    endY = size.height,
  )
  onDrawBehind {
    if (shadowColor != Color.Transparent) {
      drawRoundRect(
        color = shadowColor,
        topLeft = Offset(0f, shadowPad),
        size = size,
        cornerRadius = cr,
      )
    }
    drawRoundRect(color = fill, size = size, cornerRadius = cr)
    drawRoundRect(brush = sheen, size = size, cornerRadius = cr)
    drawRoundRect(
      color = borderColor,
      size = Size(size.width - strokePx, size.height - strokePx),
      topLeft = Offset(strokePx / 2f, strokePx / 2f),
      cornerRadius = cr,
      style = Stroke(width = strokePx),
    )
  }
}

@Composable
fun Modifier.liquidBounceClick(
  enabled: Boolean = true,
  pressedScale: Float = 0.962f,
  onClick: () -> Unit,
): Modifier {
  val perf = LocalPerformanceConfig.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && perf.enableSpringBounce) pressedScale else 1f,
    animationSpec = spring(
      dampingRatio = 0.68f,
      stiffness = 650f,
    ),
    label = "liquidBounce",
  )

  return this
    .graphicsLayer {
      if (perf.enableSpringBounce && scale != 1f) {
        scaleX = scale
        scaleY = scale
      }
    }
    .clickable(
      enabled = enabled,
      interactionSource = interactionSource,
      indication = null,
      onClick = onClick,
    )
}
