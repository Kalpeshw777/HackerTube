package org.hackertube.app.ui.theme

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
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
  val innerGlow: Color,
)

val DarkLiquidGlassPalette = LiquidGlassPalette(
  isDark = true,
  baseBackground = Color(0xFF05060A),
  ambientOrange = Color(0x40FF6A12),
  ambientBlue = Color(0x362962FF),
  ambientIndigo = Color(0x2E7C3AED),
  glassSurface = Color(0xA6131724),
  glassElevated = Color(0xC61B2132),
  glassChromeBlurred = Color(0x52121622),
  glassChromeFallback = Color(0xE6111622),
  glassPillActive = Color(0x3BFFFFFF),
  glassPillBorder = Color(0xA6FFFFFF),
  glassPillShadow = Color(0x46000000),
  specularTop = Color(0x42FFFFFF),
  specularMid = Color(0x10FFFFFF),
  specularBottom = Color(0x18FFFFFF),
  rimHighlight = Color(0x96FFFFFF),
  rimMid = Color(0x3293C5FD),
  rimShadow = Color(0x40FFFFFF),
  innerGlow = Color(0x20FFFFFF),
)

val LightLiquidGlassPalette = LiquidGlassPalette(
  isDark = false,
  baseBackground = Color(0xFFECEFF7),
  ambientOrange = Color(0x34FF7724),
  ambientBlue = Color(0x303B82F6),
  ambientIndigo = Color(0x268B5CF6),
  glassSurface = Color(0xCAFFFFFF),
  glassElevated = Color(0xE0FFFFFF),
  glassChromeBlurred = Color(0x70EAF0FA),
  glassChromeFallback = Color(0xECF4F7FE),
  glassPillActive = Color(0xFFFFFFFF),
  glassPillBorder = Color(0xFFFFFFFF),
  glassPillShadow = Color(0x160F172A),
  specularTop = Color(0xD8FFFFFF),
  specularMid = Color(0x40FFFFFF),
  specularBottom = Color(0x56FFFFFF),
  rimHighlight = Color(0xFFFFFFFF),
  rimMid = Color(0x88BED3FF),
  rimShadow = Color(0x281E293B),
  innerGlow = Color(0x78FFFFFF),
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
      .drawWithCache {
        val base = palette.baseBackground
        if (!perf.enableAmbientGlow || size.width <= 0f || size.height <= 0f) {
          onDrawBehind { drawRect(base) }
        } else {
          // Pre-bake ambient radial gradients once into a tiny 240x520 GPU texture so scrolling/swiping
          // incurs 0 radial shader evaluations per frame while remaining silky smooth via bilinear scaling.
          val texW = 240
          val texH = ((size.height / size.width) * texW).roundToInt().coerceIn(240, 640)
          val bitmap = ImageBitmap(texW, texH)
          val drawScope = CanvasDrawScope()
          val texSize = Size(texW.toFloat(), texH.toFloat())
          val orangeGlow = Brush.radialGradient(
            colors = listOf(palette.ambientOrange, Color.Transparent),
            center = Offset(texSize.width * 0.12f, texSize.height * 0.08f),
            radius = texSize.maxDimension * 0.56f,
          )
          val blueGlow = Brush.radialGradient(
            colors = listOf(palette.ambientBlue, Color.Transparent),
            center = Offset(texSize.width * 0.88f, texSize.height * 0.45f),
            radius = texSize.maxDimension * 0.58f,
          )
          val indigoGlow = Brush.radialGradient(
            colors = listOf(palette.ambientIndigo, Color.Transparent),
            center = Offset(texSize.width * 0.25f, texSize.height * 0.88f),
            radius = texSize.maxDimension * 0.52f,
          )
          drawScope.draw(
            density = this,
            layoutDirection = layoutDirection,
            canvas = ComposeCanvas(bitmap),
            size = texSize,
          ) {
            drawRect(base)
            drawRect(orangeGlow)
            drawRect(blueGlow)
            drawRect(indigoGlow)
          }
          val dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
          onDrawBehind {
            drawImage(image = bitmap, dstSize = dstSize)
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
  borderWidth: Dp = 0.9.dp,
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
        // Porter-Duff SrcOver is associative: composite specular sheen with fillColor once
        // so cards render with 1 fill pass instead of 2 overdraw passes on low-end GPUs.
        val glassBodyBrush = Brush.verticalGradient(
          0f to palette.specularTop.compositeOver(fillColor),
          0.26f to palette.specularMid.compositeOver(fillColor),
          0.62f to fillColor,
          0.88f to fillColor,
          1f to palette.specularBottom.compositeOver(fillColor),
          startY = 0f,
          endY = size.height,
        )
        val rimBrush = Brush.linearGradient(
          0f to palette.rimHighlight,
          0.45f to palette.rimMid,
          1f to palette.rimShadow,
          start = Offset.Zero,
          end = Offset(size.width, size.height),
        )
        val strokePx = borderWidth.toPx()
        val rr = (outline as? Outline.Rounded)?.roundRect
        val uniformCr = if (rr != null && rr.topLeftCornerRadius == rr.bottomRightCornerRadius) {
          rr.topLeftCornerRadius
        } else {
          null
        }

        onDrawBehind {
          if (uniformCr != null) {
            drawRoundRect(brush = glassBodyBrush, size = size, cornerRadius = uniformCr)
            drawRoundRect(
              brush = rimBrush,
              topLeft = Offset(strokePx * 0.5f, strokePx * 0.5f),
              size = Size(
                (size.width - strokePx).coerceAtLeast(0f),
                (size.height - strokePx).coerceAtLeast(0f),
              ),
              cornerRadius = uniformCr,
              style = Stroke(width = strokePx),
            )
          } else {
            drawOutline(outline = outline, brush = glassBodyBrush)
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
          0.26f to palette.specularMid.compositeOver(fillColor),
          0.62f to fillColor,
          0.88f to fillColor,
          1f to palette.specularBottom.compositeOver(fillColor),
          startY = 0f,
          endY = size.height,
        )
        val rimBrush = Brush.linearGradient(
          0f to palette.rimHighlight,
          0.45f to palette.rimMid,
          1f to palette.rimShadow,
          start = Offset.Zero,
          end = Offset(size.width, size.height),
        )
        val strokePx = borderWidth.toPx()
        val blurW = (size.width * 0.20f).roundToInt().coerceAtLeast(1)
        val blurH = (size.height * 0.20f).roundToInt().coerceAtLeast(1)
        val downScaleX = if (size.width > 0f) blurW / size.width else 0.20f
        val downScaleY = if (size.height > 0f) blurH / size.height else 0.20f
        val upScaleX = if (blurW > 0) size.width / blurW.toFloat() else 5f
        val upScaleY = if (blurH > 0) size.height / blurH.toFloat() else 5f

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          // 8.5px radius in 0.2x downsampled space gives ~42px creamy optical blur at ~1/25 GPU cost
          localBlurLayer.renderEffect = BlurEffect(8.5f, 8.5f, TileMode.Clamp)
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
  val outerSpread = 4.dp.toPx()
  val innerSpread = 2.dp.toPx()
  val yOffset = 2.dp.toPx()
  val outerCr = CornerRadius(r + outerSpread, r + outerSpread)
  val innerCr = CornerRadius(r + innerSpread, r + innerSpread)
  val outerColor = Color.Black.copy(alpha = if (isDark) 0.18f else 0.06f)
  val innerColor = Color.Black.copy(alpha = if (isDark) 0.24f else 0.08f)
  onDrawBehind {
    drawRoundRect(
      color = outerColor,
      topLeft = Offset(-outerSpread / 2f, yOffset),
      size = Size(size.width + outerSpread, size.height + outerSpread),
      cornerRadius = outerCr,
    )
    drawRoundRect(
      color = innerColor,
      topLeft = Offset(-innerSpread / 2f, yOffset * 0.6f),
      size = Size(size.width + innerSpread, size.height + innerSpread),
      cornerRadius = innerCr,
    )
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
  val strokePx = 1.dp.toPx()
  val shadowPad = 1.5.dp.toPx()
  val sheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.36f),
    0.45f to Color.White.copy(alpha = 0.08f),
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
