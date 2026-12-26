package com.example.studyflow.ui.study

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyflow.data.FlashcardItem
import com.example.studyflow.data.formatNextReviewLabel
import com.example.studyflow.ui.theme.Cinnabar
import com.example.studyflow.ui.theme.CinnabarSoft
import com.example.studyflow.ui.theme.GoldOchre
import com.example.studyflow.ui.theme.Hairline
import com.example.studyflow.ui.theme.InkSoft
import com.example.studyflow.ui.theme.Jade
import com.example.studyflow.ui.theme.JadeSoft
import com.example.studyflow.ui.theme.Paper
import com.example.studyflow.ui.theme.PaperDeep
import com.example.studyflow.ui.theme.Porcelain
import com.example.studyflow.ui.theme.SlateAccent
import com.example.studyflow.ui.theme.SumiInk
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * Tactile spring press scale modifier for flagship editorial cards and buttons.
 */
fun Modifier.tactilePressScale(
  enabled: Boolean = true,
  pressedScale: Float = 0.965f,
  onClick: () -> Unit,
): Modifier = composed {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed && enabled) pressedScale else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "tactileScale",
  )
  this
    .graphicsLayer {
      scaleX = scale
      scaleY = scale
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      enabled = enabled,
      onClick = onClick,
    )
}

/**
 * Staggered editorial entrance reveal with smooth fade + vertical rise.
 */
@Composable
fun StaggeredReveal(
  index: Int,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val progress = remember { Animatable(0f) }
  LaunchedEffect(index) {
    delay((index.coerceIn(0, 6) * 42L))
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
    )
  }
  Box(
    modifier = modifier.graphicsLayer {
      alpha = progress.value
      translationY = (1f - progress.value) * 26f
    },
  ) {
    content()
  }
}

/**
 * Subtle animated Ink-Wash ambient watercolor mist behind the top header.
 */
@Composable
fun InkMistAmbientBackdrop(modifier: Modifier = Modifier) {
  val infinite = rememberInfiniteTransition(label = "inkMist")
  val drift by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 6.283185f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 16_000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "mistDrift",
  )

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val c1 = Offset(
      x = w * (0.18f + 0.08f * cos(drift)),
      y = h * (0.28f + 0.12f * sin(drift)),
    )
    val c2 = Offset(
      x = w * (0.84f + 0.07f * sin(drift * 0.8f)),
      y = h * (0.22f + 0.10f * cos(drift * 0.8f)),
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Jade.copy(alpha = 0.11f), Color.Transparent),
        center = c1,
        radius = w * 0.52f,
      ),
      center = c1,
      radius = w * 0.52f,
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Cinnabar.copy(alpha = 0.10f), Color.Transparent),
        center = c2,
        radius = w * 0.46f,
      ),
      center = c2,
      radius = w * 0.46f,
    )
  }
}

@Composable
fun EditorialBadge(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = containerColor,
  ) {
    Text(
      text = text,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      fontFamily = FontFamily.Monospace,
      fontSize = 10.sp,
      fontWeight = FontWeight.SemiBold,
      color = contentColor,
      letterSpacing = 0.5.sp,
    )
  }
}

/**
 * True 3D perspective flip flashcard with non-mirrored back face & SRS metadata.
 */
@Composable
fun Flip3DFlashcard(
  card: FlashcardItem,
  indexLabel: String,
  flipped: Boolean,
  onToggleFlip: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current.density
  val rotation by animateFloatAsState(
    targetValue = if (flipped) 180f else 0f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioLowBouncy,
      stiffness = Spring.StiffnessLow,
    ),
    label = "cardFlip3D",
  )
  val isBackVisible = rotation > 90f
  val isDue = card.isDue()
  val reviewLabel = formatNextReviewLabel(card.nextReviewAt)

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .graphicsLayer {
        rotationY = rotation
        cameraDistance = 14f * density
      }
      .tactilePressScale(pressedScale = 0.98f, onClick = onToggleFlip),
    shape = RoundedCornerShape(26.dp),
    color = if (isBackVisible) JadeSoft else Porcelain,
    border = BorderStroke(1.2.dp, if (isBackVisible) Jade.copy(alpha = 0.65f) else Hairline),
    shadowElevation = 4.dp,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .graphicsLayer {
          if (isBackVisible) rotationY = 180f
        }
        .padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        EditorialBadge(
          text = if (isBackVisible) "ĐÁP ÁN · $indexLabel" else "CÂU HỎI · $indexLabel",
          containerColor = if (isBackVisible) Jade.copy(alpha = 0.14f) else CinnabarSoft,
          contentColor = if (isBackVisible) Jade else Cinnabar,
        )
        EditorialBadge(
          text = reviewLabel,
          containerColor = if (isDue) CinnabarSoft else PaperDeep,
          contentColor = if (isDue) Cinnabar else InkSoft,
        )
      }

      Text(
        text = if (isBackVisible) card.back else card.front,
        style = MaterialTheme.typography.titleLarge,
        color = SumiInk,
      )

      Spacer(Modifier.height(4.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = card.citation.ifBlank { "Ghi chú môn học" },
          style = MaterialTheme.typography.labelSmall,
          color = Jade,
        )
        Text(
          text = if (isBackVisible) "Chạm để xem câu hỏi ↺" else "Chạm để lật đáp án ↻",
          style = MaterialTheme.typography.bodySmall,
          color = InkSoft,
        )
      }
    }
  }
}

/**
 * Animated circular GPA progress ring with target tick marker.
 */
@Composable
fun AnimatedGpaRing(
  gpa4: Float,
  targetGpa: Float,
  rank: String,
  size: Dp = 132.dp,
  modifier: Modifier = Modifier,
) {
  val animatedSweep by animateFloatAsState(
    targetValue = (gpa4 / 4.0f).coerceIn(0f, 1f) * 300f,
    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
    label = "gpaRingSweep",
  )
  val targetAngle = 120f + (targetGpa / 4.0f).coerceIn(0f, 1f) * 300f
  val accentColor = when {
    gpa4 >= 3.2f -> Jade
    gpa4 >= 2.5f -> GoldOchre
    else -> Cinnabar
  }

  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = 11.dp.toPx()
      val inset = strokePx / 2f + 4.dp.toPx()
      val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
      val topLeft = Offset(inset, inset)

      // Track arc
      drawArc(
        color = PaperDeep,
        startAngle = 120f,
        sweepAngle = 300f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      // Animated value arc
      drawArc(
        brush = Brush.sweepGradient(
          colors = listOf(accentColor, SlateAccent, accentColor),
        ),
        startAngle = 120f,
        sweepAngle = animatedSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      // Target GPA marker dot on ring
      val rad = Math.toRadians(targetAngle.toDouble())
      val r = arcSize.width / 2f
      val center = Offset(this.size.width / 2f, this.size.height / 2f)
      val markerCenter = Offset(
        x = center.x + (r * cos(rad)).toFloat(),
        y = center.y + (r * sin(rad)).toFloat(),
      )
      drawCircle(color = Porcelain, radius = 6.dp.toPx(), center = markerCenter)
      drawCircle(color = Cinnabar, radius = 3.8.dp.toPx(), center = markerCenter)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "%.2f".format(gpa4),
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        color = SumiInk,
      )
      Text(
        text = rank.uppercase(),
        fontFamily = FontFamily.Monospace,
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
        color = accentColor,
      )
    }
  }
}

/**
 * Smooth cubic Bezier Canvas GPA trajectory chart with soft ink-wash fill & target line.
 */
@Composable
fun SmoothGpaTrajectoryChart(
  points: List<Float>,
  target: Float,
  modifier: Modifier = Modifier,
) {
  val animProgress = remember { Animatable(0f) }
  LaunchedEffect(points) {
    animProgress.snapTo(0f)
    animProgress.animateTo(1f, animationSpec = tween(750, easing = FastOutSlowInEasing))
  }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text("QUỸ ĐẠO GPA TÍCH LUỸ", style = MaterialTheme.typography.labelSmall)
      Text("Mục tiêu ${"%.2f".format(target)}", style = MaterialTheme.typography.labelSmall, color = Cinnabar)
    }
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(132.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(Paper)
        .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
      val w = size.width
      val h = size.height
      val maxVal = 4.0f
      val minVal = 1.0f
      val range = maxVal - minVal
      fun yFor(v: Float): Float = h - ((v.coerceIn(minVal, maxVal) - minVal) / range) * h

      // Subtle editorial gridlines at 2.0, 3.0, 4.0
      listOf(2.0f, 3.0f, 4.0f).forEach { gridVal ->
        val gy = yFor(gridVal)
        drawLine(
          color = Hairline,
          start = Offset(0f, gy),
          end = Offset(w, gy),
          strokeWidth = 1.5f,
        )
      }

      // Dashed target line
      val targetY = yFor(target)
      drawLine(
        color = Cinnabar.copy(alpha = 0.85f),
        start = Offset(0f, targetY),
        end = Offset(w, targetY),
        strokeWidth = 3f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
      )

      if (points.isEmpty()) return@Canvas
      val stepX = if (points.size > 1) w / (points.size - 1) else w
      val coords = points.mapIndexed { idx, v ->
        val animatedV = minVal + (v - minVal) * animProgress.value
        Offset(idx * stepX, yFor(animatedV))
      }

      val linePath = Path().apply {
        moveTo(coords.first().x, coords.first().y)
        for (i in 0 until coords.lastIndex) {
          val p0 = coords[i]
          val p1 = coords[i + 1]
          val ctrlX = (p0.x + p1.x) / 2f
          cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
        }
      }

      val fillPath = Path().apply {
        addPath(linePath)
        lineTo(coords.last().x, h)
        lineTo(coords.first().x, h)
        close()
      }

      drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
          colors = listOf(Jade.copy(alpha = 0.22f), Color.Transparent),
          startY = 0f,
          endY = h,
        ),
      )

      drawPath(
        path = linePath,
        color = Jade,
        style = Stroke(width = 5.5f, cap = StrokeCap.Round),
      )

      coords.forEach { pt ->
        drawCircle(color = Porcelain, radius = 8f, center = pt)
        drawCircle(color = Jade, radius = 5f, center = pt)
      }
    }
  }
}

/**
 * Native Android DatePickerDialog returning YYYY-MM-DD with zero external dependencies.
 */
fun showNativeDatePicker(
  context: Context,
  initialIsoDate: String?,
  onDateSelected: (String) -> Unit,
) {
  val cal = Calendar.getInstance()
  if (!initialIsoDate.isNullOrBlank()) {
    val parts = initialIsoDate.trim().split("-")
    if (parts.size == 3) {
      val y = parts[0].toIntOrNull()
      val m = parts[1].toIntOrNull()
      val d = parts[2].toIntOrNull()
      if (y != null && m != null && d != null) {
        cal.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
      }
    }
  }
  DatePickerDialog(
    context,
    { _, year, month, dayOfMonth ->
      onDateSelected("%04d-%02d-%02d".format(year, month + 1, dayOfMonth))
    },
    cal.get(Calendar.YEAR),
    cal.get(Calendar.MONTH),
    cal.get(Calendar.DAY_OF_MONTH),
  ).show()
}
