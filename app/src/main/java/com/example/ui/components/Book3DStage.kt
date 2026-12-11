package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BookMeta
import com.example.model.BookPage
import com.example.model.PageBlock
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepAmber
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.ParchmentPaper
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import kotlinx.coroutines.delay

fun parseBookThemeColor(hex: String?): Color {
  if (hex.isNullOrBlank()) return DeepAmber
  return runCatching {
    Color(android.graphics.Color.parseColor(hex.trim()))
  }.getOrDefault(DeepAmber)
}

@Composable
fun Book3DStage(
  meta: BookMeta,
  page: BookPage?,
  cacheSourceLabel: String,
  instantTextMode: Boolean,
  replaySignal: Int,
  turnDirectionSignal: Int,
  onSwipeNext: () -> Unit,
  onSwipePrev: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor = remember(meta.themeColor) { parseBookThemeColor(meta.themeColor) }
  val isRtl = meta.direction.lowercase() != "ltr"
  val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  val pageTilt = remember { Animatable(0f) }
  val pageAlpha = remember { Animatable(1f) }
  var dragAccumulator by remember { mutableFloatStateOf(0f) }

  LaunchedEffect(page?.pageNumber, turnDirectionSignal) {
    if (turnDirectionSignal != 0) {
      val dir = if (turnDirectionSignal > 0) -1f else 1f
      pageTilt.snapTo(dir * 22f)
      pageAlpha.snapTo(0.74f)
      pageTilt.animateTo(
        targetValue = 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
      )
    } else {
      pageTilt.snapTo(0f)
    }
    pageAlpha.animateTo(1f, tween(260))
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(
        Brush.verticalGradient(
          listOf(SlateSurface, Color(0xFF0E162B), MidnightBg),
        )
      )
      .border(1.dp, SlateOutline, RoundedCornerShape(24.dp))
      .pointerInput(isRtl, page?.pageNumber) {
        detectHorizontalDragGestures(
          onDragStart = { dragAccumulator = 0f },
          onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
          onDragEnd = {
            if (kotlin.math.abs(dragAccumulator) > 65f) {
              if (dragAccumulator > 0f) {
                if (isRtl) onSwipeNext() else onSwipePrev()
              } else {
                if (isRtl) onSwipePrev() else onSwipeNext()
              }
            }
            dragAccumulator = 0f
          },
        )
      }
      .padding(horizontal = 12.dp, vertical = 18.dp),
    contentAlignment = Alignment.Center,
  ) {
    // 3D book cover & layered paper stack backdrop
    Canvas(
      modifier = Modifier
        .matchParentSize()
        .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
      val coverW = size.width * 0.94f
      val coverH = size.height * 0.97f
      val left = (size.width - coverW) / 2f
      val top = (size.height - coverH) / 2f

      drawRoundRect(
        brush = Brush.radialGradient(
          colors = listOf(accentColor.copy(alpha = 0.22f), Color.Transparent),
          center = Offset(size.width / 2f, size.height * 0.45f),
          radius = size.width * 0.65f,
        ),
        size = size,
      )

      // Outer 3D book cover edge
      drawRoundRect(
        color = accentColor.copy(alpha = 0.72f),
        topLeft = Offset(left - 6f, top + 6f),
        size = Size(coverW + 12f, coverH),
        cornerRadius = CornerRadius(24f, 24f),
      )
      // Stacked paper edge layer
      drawRoundRect(
        color = Color(0xFFEBDDC0),
        topLeft = Offset(left + 4f, top + 3f),
        size = Size(coverW - 8f, coverH - 4f),
        cornerRadius = CornerRadius(20f, 20f),
      )
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 430.dp)
          .graphicsLayer {
            rotationY = pageTilt.value
            alpha = pageAlpha.value
            cameraDistance = 14f * density
            translationX = -pageTilt.value * 0.9f
          }
          .shadow(18.dp, RoundedCornerShape(18.dp))
          .clip(RoundedCornerShape(18.dp))
          .background(ParchmentPaper)
          .border(1.dp, ParchmentBorder, RoundedCornerShape(18.dp)),
      ) {
        // Book spine accent stripe + content
        Row(modifier = Modifier.fillMaxWidth()) {
          Box(
            modifier = Modifier
              .width(7.dp)
              .heightIn(min = 430.dp)
              .background(accentColor),
          )

          Column(
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            if (page == null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(340.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "جاري تحميل الصفحة...",
                  style = MaterialTheme.typography.bodyMedium,
                  color = InkMuted,
                )
              }
            } else {
              AnimatedPageContent(
                meta = meta,
                page = page,
                cacheSourceLabel = cacheSourceLabel,
                instantTextMode = instantTextMode,
                replaySignal = replaySignal,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AnimatedPageContent(
  meta: BookMeta,
  page: BookPage,
  cacheSourceLabel: String,
  instantTextMode: Boolean,
  replaySignal: Int,
) {
  val speedMs = page.animationConfig.textTypingSpeedMs.coerceIn(0, 60)
  val totalCharsToReveal = remember(page, instantTextMode) {
    if (instantTextMode || speedMs == 0) Int.MAX_VALUE
    else page.title.length + page.blocks.sumOf { block ->
      when (block) {
        is PageBlock.Paragraph -> block.content.length
        is PageBlock.Law -> 12
        is PageBlock.DrawingOrVideo -> 12
      }
    }
  }

  var revealedChars by remember(page.pageNumber, meta.bookId, instantTextMode, replaySignal) {
    mutableIntStateOf(if (instantTextMode || speedMs == 0) Int.MAX_VALUE else 0)
  }

  LaunchedEffect(page.pageNumber, meta.bookId, instantTextMode, replaySignal) {
    if (instantTextMode || speedMs == 0) {
      revealedChars = Int.MAX_VALUE
    } else {
      revealedChars = 0
      val stepDelay = speedMs.toLong().coerceAtLeast(8L)
      while (revealedChars < totalCharsToReveal) {
        delay(stepDelay)
        revealedChars += 2
      }
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // Chapter + Cache Tag + Page Number
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = page.chapter,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = Color(0xFF92400E),
        modifier = Modifier.weight(1f),
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = cacheSourceLabel,
          fontFamily = JetBrainsMonoFontFamily,
          fontSize = 10.sp,
          color = Color(0xFF78350F),
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(DeepAmber.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        Text(
          text = "صفحة ${page.pageNumber}",
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = Color(0xFF92400E),
        )
      }
    }

    HorizontalDivider(color = DeepAmber.copy(alpha = 0.18f))

    // Animated Heading Title
    val visibleTitle = if (revealedChars == Int.MAX_VALUE) {
      page.title
    } else {
      page.title.take(revealedChars.coerceAtMost(page.title.length))
    }

    Text(
      text = visibleTitle,
      fontFamily = AmiriFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      lineHeight = 34.sp,
      color = InkDark,
    )

    // Sequential Blocks
    var cursorOffset = page.title.length
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      page.blocks.forEach { block ->
        val blockWeight = when (block) {
          is PageBlock.Paragraph -> block.content.length
          is PageBlock.Law -> 12
          is PageBlock.DrawingOrVideo -> 12
        }

        val visibleForBlock = (revealedChars - cursorOffset).coerceAtLeast(0)
        cursorOffset += blockWeight

        if (revealedChars == Int.MAX_VALUE || visibleForBlock > 0) {
          when (block) {
            is PageBlock.Paragraph -> {
              val shownText = if (revealedChars == Int.MAX_VALUE) {
                block.content
              } else {
                block.content.take(visibleForBlock.coerceAtMost(block.content.length))
              }
              Text(
                text = shownText,
                fontFamily = AmiriFontFamily,
                fontSize = 18.sp,
                lineHeight = 30.sp,
                color = Color(0xFF1E293B),
              )
            }
            is PageBlock.Law -> {
              LawBlockCard(
                law = block,
                replaySignal = replaySignal,
              )
            }
            is PageBlock.DrawingOrVideo -> {
              DrawingOrVideoBlockCard(
                block = block,
                drawStepByStep = page.animationConfig.drawSvgStepByStep && !instantTextMode,
                replaySignal = replaySignal,
              )
            }
          }
        }
      }
    }

    Spacer(Modifier.height(6.dp))
    HorizontalDivider(color = DeepAmber.copy(alpha = 0.16f))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = meta.title,
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFF78350F).copy(alpha = 0.7f),
      )
      Text(
        text = "اسحب يميناً أو يساراً للتقليب",
        style = MaterialTheme.typography.labelSmall,
        color = Color(0xFF78350F).copy(alpha = 0.7f),
      )
    }
  }
}
