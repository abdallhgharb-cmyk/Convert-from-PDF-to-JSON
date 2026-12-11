package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PageBlock
import com.example.ui.theme.DeepAmber
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.SkyAccent
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SoftAmber
import com.example.ui.theme.WarmAmber
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LawBlockCard(
  law: PageBlock.Law,
  replaySignal: Int,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(WarmAmber.copy(alpha = 0.12f))
      .border(1.dp, DeepAmber.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Science,
        contentDescription = null,
        tint = DeepAmber,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = law.label,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = Color(0xFF78350F),
      )
    }

    if (law.formula.isNotBlank()) {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, ParchmentBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = law.formula,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = InkDark,
            textAlign = TextAlign.Center,
          )
        }
      }
    }

    if (law.explanation.isNotBlank()) {
      Text(
        text = law.explanation,
        style = MaterialTheme.typography.bodyMedium,
        color = InkMuted,
      )
    }

    SimulationConsole(
      simulationId = law.simulationId,
      replaySignal = replaySignal,
    )
  }
}

@Composable
private fun SimulationConsole(
  simulationId: String,
  replaySignal: Int,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(Color(0xFF062C23))
      .border(1.dp, EmeraldAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
      .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    when (simulationId) {
      "sim_velocity" -> VelocitySimulation(replaySignal)
      "sim_inertia" -> InertiaSimulation(replaySignal)
      "sim_reflection" -> ReflectionSimulation()
      else -> GenericLawSimulation(simulationId, replaySignal)
    }
  }
}

@Composable
private fun VelocitySimulation(replaySignal: Int) {
  var runCounter by remember(replaySignal) { mutableIntStateOf(0) }
  val progress = remember { Animatable(0f) }

  LaunchedEffect(replaySignal, runCounter) {
    progress.snapTo(0f)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1900, easing = LinearEasing),
    )
  }

  val p = progress.value
  val distanceMeters = p * p * 24f
  val velocityMs = p * 8f

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "محاكاة السرعة (v = Δx / Δt)",
      style = MaterialTheme.typography.labelMedium,
      color = Color(0xFF6EE7B7),
    )
    FilledTonalButton(
      onClick = { runCounter++ },
      modifier = Modifier.testTag("sim_velocity_replay_btn"),
    ) {
      Icon(Icons.Rounded.Refresh, contentDescription = "إعادة", modifier = Modifier.size(16.dp))
      Spacer(Modifier.size(4.dp))
      Text("إعادة", fontSize = 11.sp)
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(SlateSurface)
        .border(1.dp, EmeraldAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      val travelPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        (maxWidth - 130.dp).coerceAtLeast(40.dp).toPx()
      }
      Box(
        modifier = Modifier
          .offset { IntOffset((p * p * travelPx).roundToInt(), 0) }
          .size(18.dp)
          .clip(CircleShape)
          .background(WarmAmber),
      )
      Text(
        text = "x = %.1fm | v = %.1fm/s".format(distanceMeters, velocityMs),
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        color = Color(0xFF6EE7B7),
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}

@Composable
private fun InertiaSimulation(replaySignal: Int) {
  var runCounter by remember(replaySignal) { mutableIntStateOf(0) }
  val progress = remember { Animatable(0f) }

  LaunchedEffect(replaySignal, runCounter) {
    progress.snapTo(0f)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1900, easing = LinearEasing),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "محاكاة القصور الذاتي",
      style = MaterialTheme.typography.labelMedium,
      color = SkyAccent,
    )
    FilledTonalButton(
      onClick = { runCounter++ },
      modifier = Modifier.testTag("sim_inertia_replay_btn"),
    ) {
      Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل", modifier = Modifier.size(16.dp))
      Spacer(Modifier.size(4.dp))
      Text("تشغيل", fontSize = 11.sp)
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(SlateSurface)
        .border(1.dp, SkyAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      val travelPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        (maxWidth - 150.dp).coerceAtLeast(40.dp).toPx()
      }
      Box(
        modifier = Modifier
          .offset { IntOffset((progress.value * travelPx).roundToInt(), 0) }
          .size(20.dp)
          .clip(RoundedCornerShape(5.dp))
          .background(SkyAccent),
      )
      Text(
        text = "∑F = 0 • حركة منتظمة",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        color = SkyAccent,
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}

@Composable
private fun ReflectionSimulation() {
  var angleDeg by remember { mutableFloatStateOf(35f) }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "زاوية الانعكاس (θ_i = θ_r)",
      style = MaterialTheme.typography.labelMedium,
      color = SoftAmber,
    )
    Text(
      text = "${angleDeg.roundToInt()}°",
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      color = WarmAmber,
    )
  }

  Slider(
    value = angleDeg,
    onValueChange = { angleDeg = it },
    valueRange = 10f..75f,
    colors = SliderDefaults.colors(
      thumbColor = WarmAmber,
      activeTrackColor = WarmAmber,
      inactiveTrackColor = SlateOutline,
    ),
    modifier = Modifier.testTag("sim_reflection_slider"),
  )

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .height(96.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(SlateSurface)
      .border(1.dp, WarmAmber.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
      .padding(8.dp),
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(80.dp)) {
      val midX = size.width / 2f
      val mirrorY = size.height * 0.85f
      val rayLen = size.height * 0.76f
      val rad = Math.toRadians(angleDeg.toDouble())
      val dx = (sin(rad) * rayLen).toFloat()
      val dy = (cos(rad) * rayLen).toFloat()

      drawLine(
        color = Color(0xFF94A3B8),
        start = Offset(16f, mirrorY),
        end = Offset(size.width - 16f, mirrorY),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color(0xFF64748B),
        start = Offset(midX, 8f),
        end = Offset(midX, mirrorY),
        strokeWidth = 2.5f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
      )
      drawLine(
        color = WarmAmber,
        start = Offset(midX - dx, mirrorY - dy),
        end = Offset(midX, mirrorY),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = SkyAccent,
        start = Offset(midX, mirrorY),
        end = Offset(midX + dx, mirrorY - dy),
        strokeWidth = 5f,
        cap = StrokeCap.Round,
      )
    }
  }
}

@Composable
private fun GenericLawSimulation(
  simulationId: String,
  replaySignal: Int,
) {
  var runCounter by remember(replaySignal) { mutableIntStateOf(0) }
  val progress = remember { Animatable(0f) }

  LaunchedEffect(replaySignal, runCounter) {
    progress.snapTo(0f)
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
    )
  }

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = "محاكاة • $simulationId",
      style = MaterialTheme.typography.labelMedium,
      color = Color(0xFF6EE7B7),
    )
    FilledTonalButton(
      onClick = { runCounter++ },
      modifier = Modifier.testTag("sim_generic_replay_btn"),
    ) {
      Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل", modifier = Modifier.size(16.dp))
      Spacer(Modifier.size(4.dp))
      Text("تشغيل", fontSize = 11.sp)
    }
  }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(44.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(SlateSurface)
        .border(1.dp, EmeraldAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp),
      contentAlignment = Alignment.CenterStart,
    ) {
      val travelPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        (maxWidth - 76.dp).coerceAtLeast(30.dp).toPx()
      }
      Box(
        modifier = Modifier
          .offset { IntOffset((progress.value * travelPx).roundToInt(), 0) }
          .size(16.dp)
          .clip(CircleShape)
          .background(WarmAmber),
      )
      Text(
        text = "${(progress.value * 100).roundToInt()}%",
        fontFamily = JetBrainsMonoFontFamily,
        fontSize = 11.sp,
        color = Color(0xFF6EE7B7),
        modifier = Modifier.align(Alignment.CenterEnd),
      )
    }
  }
}

@Composable
fun DrawingOrVideoBlockCard(
  block: PageBlock.DrawingOrVideo,
  drawStepByStep: Boolean,
  replaySignal: Int,
  modifier: Modifier = Modifier,
) {
  val dataUri = block.imageDataUrl ?: block.assetUrl
    ?: block.assetRef.takeIf { it.startsWith("data:image") }

  val decodedBitmap: ImageBitmap? by produceState<ImageBitmap?>(initialValue = null, dataUri) {
    value = if (dataUri != null && dataUri.startsWith("data:image")) {
      withContext(Dispatchers.Default) {
        runCatching {
          val base64Part = dataUri.substringAfter("base64,", "")
          val bytes = Base64.decode(base64Part, Base64.DEFAULT)
          BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
      }
    } else null
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(SlateSurface)
      .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
      .padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = block.caption,
      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
      color = SkyAccent,
    )

    if (decodedBitmap != null) {
      Image(
        bitmap = decodedBitmap!!,
        contentDescription = block.caption,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 260.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF070B14))
          .padding(6.dp),
      )
    } else {
      val drawProgress = remember(drawStepByStep, replaySignal) {
        Animatable(if (drawStepByStep) 0f else 1f)
      }
      LaunchedEffect(drawStepByStep, replaySignal) {
        if (drawStepByStep) {
          drawProgress.snapTo(0f)
          drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
          )
        } else {
          drawProgress.snapTo(1f)
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(126.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF070B14), Color(0xFF0E162B)),
            )
          )
          .padding(10.dp),
      ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(106.dp)) {
          val baseY = size.height * 0.84f
          drawLine(
            color = Color(0xFF475569),
            start = Offset(20f, baseY),
            end = Offset(size.width - 20f, baseY),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
          )
          drawLine(
            color = Color(0xFF334155),
            start = Offset(28f, 12f),
            end = Offset(28f, baseY),
            strokeWidth = 2.5f,
          )

          val fullPath = Path().apply {
            moveTo(34f, baseY - 10f)
            cubicTo(
              size.width * 0.35f, baseY - 14f,
              size.width * 0.56f, size.height * 0.44f,
              size.width - 26f, size.height * 0.14f,
            )
          }

          val measure = PathMeasure()
          measure.setPath(fullPath, false)
          val segmentPath = Path()
          val endDist = measure.length * drawProgress.value
          measure.getSegment(0f, endDist, segmentPath, true)

          drawPath(
            path = segmentPath,
            color = SkyAccent,
            style = Stroke(width = 6f, cap = StrokeCap.Round),
          )

          if (endDist > 1f) {
            val headPos = measure.getPosition(endDist)
            drawCircle(
              color = WarmAmber.copy(alpha = 0.28f),
              radius = 15f,
              center = headPos,
            )
            drawCircle(
              color = WarmAmber,
              radius = 8f,
              center = headPos,
            )
          }
        }
      }
    }
  }
}
