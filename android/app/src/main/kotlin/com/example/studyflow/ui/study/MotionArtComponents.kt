package com.example.studyflow.ui.study

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyflow.R
import com.example.studyflow.data.Course
import com.example.studyflow.data.todayVietnameseDayOfWeek
import com.example.studyflow.ui.theme.Cinnabar
import com.example.studyflow.ui.theme.CinnabarSoft
import com.example.studyflow.ui.theme.GoldOchre
import com.example.studyflow.ui.theme.Hairline
import com.example.studyflow.ui.theme.InkSoft
import com.example.studyflow.ui.theme.Jade
import com.example.studyflow.ui.theme.JadeSoft
import com.example.studyflow.ui.theme.JetBrainsMonoFamily
import com.example.studyflow.ui.theme.Paper
import com.example.studyflow.ui.theme.PaperDeep
import com.example.studyflow.ui.theme.Porcelain
import com.example.studyflow.ui.theme.SlateAccent
import com.example.studyflow.ui.theme.SumiInk
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Deterministic course cover illustration & accent color mapping so every subject has a vivid identity.
 */
@DrawableRes
fun courseCoverDrawable(code: String, name: String): Int {
  val key = "$code $name".lowercase()
  return when {
    key.contains("fin") || key.contains("tài chính") || key.contains("eco") || key.contains("kinh tế") -> R.drawable.art_course_finance
    key.contains("mis") || key.contains("cs") || key.contains("dữ liệu") || key.contains("lập trình") || key.contains("sql") -> R.drawable.art_course_tech
    else -> R.drawable.art_course_design
  }
}

fun courseAccentColor(code: String, name: String): Color {
  val key = "$code $name".lowercase()
  return when {
    key.contains("fin") || key.contains("tài chính") -> Cinnabar
    key.contains("eco") || key.contains("kinh tế") -> Jade
    key.contains("mis") || key.contains("dữ liệu") -> SlateAccent
    key.contains("des") || key.contains("ux") -> GoldOchre
    else -> Color(0xFF7A4B7B)
  }
}

/**
 * Living animated organic ink-aurora wash behind the app so Haze Liquid Glass visibly blurs rich color.
 */
@Composable
fun LivingInkAuroraBackdrop(modifier: Modifier = Modifier) {
  val infinite = rememberInfiniteTransition(label = "aurora")
  val driftA by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing)),
    label = "driftA",
  )
  val driftB by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(19_000, easing = LinearEasing)),
    label = "driftB",
  )

  val c1 = Cinnabar.copy(alpha = 0.14f)
  val c2 = Jade.copy(alpha = 0.14f)
  val c3 = GoldOchre.copy(alpha = 0.11f)

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    val p1 = Offset(w * (0.18f + 0.10f * cos(driftA)), h * (0.14f + 0.06f * sin(driftA)))
    drawCircle(
      brush = Brush.radialGradient(listOf(c1, Color.Transparent), center = p1, radius = w * 0.65f),
      radius = w * 0.65f,
      center = p1,
    )

    val p2 = Offset(w * (0.84f + 0.09f * sin(driftB)), h * (0.26f + 0.08f * cos(driftB)))
    drawCircle(
      brush = Brush.radialGradient(listOf(c2, Color.Transparent), center = p2, radius = w * 0.62f),
      radius = w * 0.62f,
      center = p2,
    )

    val p3 = Offset(w * (0.50f + 0.12f * cos(driftB * 0.7f)), h * (0.85f + 0.06f * sin(driftA)))
    drawCircle(
      brush = Brush.radialGradient(listOf(c3, Color.Transparent), center = p3, radius = w * 0.70f),
      radius = w * 0.70f,
      center = p3,
    )
  }
}

/**
 * Magic UI-inspired Border Beam container: sweeps a luminous light beam along the card border.
 */
@Composable
fun BorderBeamBox(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 26.dp,
  beamColors: List<Color> = listOf(Color.Transparent, Cinnabar, GoldOchre, Jade, Color.Transparent),
  active: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val infinite = rememberInfiniteTransition(label = "borderBeam")
  val angle by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
    label = "beamAngle",
  )

  val shape = RoundedCornerShape(cornerRadius)
  val rad = angle * PI.toFloat() / 180f
  val borderBrush = if (active) {
    Brush.linearGradient(
      colors = beamColors,
      start = Offset(200f * cos(rad), 200f * sin(rad)),
      end = Offset(400f + 200f * cos(rad + PI.toFloat()), 400f + 200f * sin(rad + PI.toFloat())),
    )
  } else {
    Brush.linearGradient(listOf(Hairline, Hairline))
  }

  Box(
    modifier = modifier
      .clip(shape)
      .border(width = if (active) 1.5.dp else 1.dp, brush = borderBrush, shape = shape),
    content = content,
  )
}

/**
 * Magic UI / React Bits Number Ticker: smoothly rolls numbers whenever target changes.
 */
@Composable
fun NumberTickerText(
  targetValue: Float,
  format: (Float) -> String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
) {
  var started by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { started = true }

  val animated by animateFloatAsState(
    targetValue = if (started) targetValue else 0f,
    animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
    label = "numberTicker",
  )

  Text(
    text = format(animated),
    style = style,
    color = color,
    maxLines = 1,
    softWrap = false,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}

/**
 * Fragma UI Tidal Fill + React Bits Slosh Gauge: living liquid wave rising inside a Pomodoro circular dial.
 */
@Composable
fun TidalPomodoroRing(
  progress: Float,
  timeText: String,
  running: Boolean,
  modifier: Modifier = Modifier.size(116.dp),
) {
  val infinite = rememberInfiniteTransition(label = "tidal")
  val wavePhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(if (running) 1600 else 3600, easing = LinearEasing)),
    label = "wavePhase",
  )
  val smoothProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0.05f, 1f),
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
    label = "tidalProgress",
  )

  val waveColor = if (running) Cinnabar else Jade
  val waveBackColor = waveColor.copy(alpha = 0.22f)
  val waveFrontColor = waveColor.copy(alpha = 0.36f)
  val trackBg = PaperDeep

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)

      // Soft inner circle background
      drawCircle(color = trackBg.copy(alpha = 0.7f), radius = radius - 4.dp.toPx(), center = center)

      // Liquid slosh wave clipped inside circle
      val circlePath = Path().apply {
        addOval(
          androidx.compose.ui.geometry.Rect(
            center.x - (radius - 6.dp.toPx()),
            center.y - (radius - 6.dp.toPx()),
            center.x + (radius - 6.dp.toPx()),
            center.y + (radius - 6.dp.toPx()),
          ),
        )
      }
      clipPath(circlePath) {
        val fillY = size.height * (1f - smoothProgress)
        val amp = if (running) 6.dp.toPx() else 3.dp.toPx()

        fun buildWave(phaseOffset: Float): Path = Path().apply {
          moveTo(0f, size.height)
          var x = 0f
          while (x <= size.width + 6f) {
            val y = fillY + sin((x / size.width) * 2f * PI.toFloat() + wavePhase + phaseOffset) * amp
            lineTo(x, y)
            x += 6f
          }
          lineTo(size.width, size.height)
          close()
        }

        drawPath(buildWave(1.4f), color = waveBackColor)
        drawPath(buildWave(0f), color = waveFrontColor)
      }

      // Outer progress ring arc
      val stroke = 6.dp.toPx()
      drawArc(
        color = Hairline,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
      drawArc(
        color = waveColor,
        startAngle = -90f,
        sweepAngle = 360f * smoothProgress,
        useCenter = false,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        timeText,
        fontFamily = JetBrainsMonoFamily,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = SumiInk,
        maxLines = 1,
        softWrap = false,
      )
      Text(
        if (running) "TẬP TRUNG" else "SẴN SÀNG",
        style = MaterialTheme.typography.labelSmall,
        color = waveColor,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

/**
 * Fragma UI Advent House-inspired 7-day study streak tiles (T2..CN) with subtle 3D spring lift.
 */
@Composable
fun StreakAdventRow(
  streakDays: Int,
  modifier: Modifier = Modifier,
) {
  val today = todayVietnameseDayOfWeek() // 2..8
  val days = listOf(2 to "T2", 3 to "T3", 4 to "T4", 5 to "T5", 6 to "T6", 7 to "T7", 8 to "CN")

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = Porcelain,
    shadowElevation = 2.dp,
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Cinnabar, modifier = Modifier.size(18.dp))
          Text(
            "Chuỗi ngày học",
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            softWrap = false,
          )
        }
        EditorialBadge(
          text = "$streakDays NGÀY LIÊN TIẾP",
          containerColor = if (streakDays > 0) CinnabarSoft else PaperDeep,
          contentColor = if (streakDays > 0) Cinnabar else InkSoft,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        days.forEach { (dow, label) ->
          val isToday = dow == today
          val daysAgo = today - dow
          val lit = streakDays > 0 && daysAgo in 0 until streakDays
          val scale by animateFloatAsState(
            targetValue = if (isToday) 1.06f else 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "dayScale",
          )

          Column(
            modifier = Modifier
              .weight(1f)
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
              }
              .clip(RoundedCornerShape(14.dp))
              .background(
                when {
                  lit -> Jade
                  isToday -> CinnabarSoft
                  else -> Paper
                },
              )
              .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Text(
              label,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              color = when {
                lit -> Color.White
                isToday -> Cinnabar
                else -> InkSoft
              },
              maxLines = 1,
              softWrap = false,
            )
            if (lit) {
              Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            } else {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(if (isToday) Cinnabar else Hairline),
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Animated per-course focus minutes bar chart (clean, zero text wrapping, vibrant course colors).
 */
@Composable
fun StudyFocusBarChart(
  courses: List<Course>,
  focusMinutesByCourse: Map<String, Int>,
  modifier: Modifier = Modifier,
) {
  var revealed by remember { mutableStateOf(false) }
  LaunchedEffect(Unit) { revealed = true }

  val items = courses.take(5).map { c ->
    Triple(c.code, (focusMinutesByCourse[c.id] ?: 0).coerceAtLeast(0), courseAccentColor(c.code, c.name))
  }
  val maxMin = (items.maxOfOrNull { it.second } ?: 0).coerceAtLeast(30)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    color = Porcelain,
    shadowElevation = 2.dp,
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Biểu đồ thời gian học theo môn", style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false)
        Text(
          "${focusMinutesByCourse.values.sum()} phút",
          fontFamily = JetBrainsMonoFamily,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
          color = Jade,
          maxLines = 1,
          softWrap = false,
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(104.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        items.forEach { (code, mins, color) ->
          val targetFraction = if (mins == 0) 0.10f else (mins.toFloat() / maxMin.toFloat()).coerceIn(0.16f, 1f)
          val animatedFraction by animateFloatAsState(
            targetValue = if (revealed) targetFraction else 0.05f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
            label = "bar_$code",
          )

          Column(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
          ) {
            Text(
              "${mins}p",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp,
              color = InkSoft,
              maxLines = 1,
              softWrap = false,
            )
            Spacer(Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth(0.72f)
                .fillMaxHeight(animatedFraction * 0.72f)
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(
                  Brush.verticalGradient(
                    listOf(color, color.copy(alpha = 0.55f)),
                  ),
                ),
            )
            Spacer(Modifier.height(5.dp))
            Text(
              code,
              fontFamily = JetBrainsMonoFamily,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold,
              color = SumiInk,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

/**
 * Magic UI Text Highlighter: sweeping translucent marker stroke behind important exam-focus text.
 */
@Composable
fun HighlighterCallout(
  timestamp: String,
  summary: String,
  modifier: Modifier = Modifier,
) {
  var swept by remember { mutableStateOf(false) }
  LaunchedEffect(summary) { swept = true }
  val sweepFraction by animateFloatAsState(
    targetValue = if (swept) 1f else 0f,
    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
    label = "highlightSweep",
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(Paper),
  ) {
    // Sweeping marker highlight layer
    Box(
      modifier = Modifier
        .matchParentSize()
        .fillMaxWidth(sweepFraction)
        .background(CinnabarSoft.copy(alpha = 0.75f)),
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(shape = CircleShape, color = Cinnabar) {
        Text(
          timestamp,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1,
          softWrap = false,
        )
      }
      Text(
        summary,
        style = MaterialTheme.typography.bodySmall,
        color = SumiInk,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

/**
 * Fragma UI Echo Bars + Concentric Radial Audio Orb for Recorder Studio.
 */
@Composable
fun EchoWaveOrb(
  active: Boolean,
  modifier: Modifier = Modifier.size(120.dp),
) {
  val infinite = rememberInfiniteTransition(label = "echoOrb")
  val pulse1 by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
    label = "p1",
  )
  val pulse2 by infinite.animateFloat(
    initialValue = 0.5f,
    targetValue = 1.5f,
    animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
    label = "p2",
  )
  val barPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
    label = "barPhase",
  )

  val orbColor = if (active) Cinnabar else SlateAccent

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val maxR = size.minDimension / 2f

      if (active) {
        val r1 = maxR * (0.45f + 0.55f * pulse1)
        drawCircle(color = orbColor.copy(alpha = (1f - pulse1) * 0.35f), radius = r1, center = center)

        val norm2 = pulse2 % 1f
        val r2 = maxR * (0.45f + 0.55f * norm2)
        drawCircle(color = GoldOchre.copy(alpha = (1f - norm2) * 0.28f), radius = r2, center = center)
      }

      drawCircle(
        brush = Brush.radialGradient(
          listOf(orbColor, orbColor.copy(alpha = 0.75f)),
          center = center,
          radius = maxR * 0.48f,
        ),
        radius = maxR * 0.48f,
        center = center,
      )
    }

    // Echo Bars inside orb
    Row(
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(5) { idx ->
        val h = if (active) {
          10f + 16f * ((sin(barPhase + idx * 0.9f) + 1f) / 2f)
        } else {
          8f + (idx % 3) * 4f
        }
        Box(
          modifier = Modifier
            .width(3.5.dp)
            .height(h.dp)
            .clip(CircleShape)
            .background(Color.White),
        )
      }
    }
  }
}

/**
 * Konfetti celebratory burst overlay (GitHub: DanielMartinUs/Konfetti) when completing Pomodoro or Quiz!
 */
@Composable
fun CelebrationConfettiOverlay(
  triggerKey: Int,
  modifier: Modifier = Modifier.fillMaxSize(),
) {
  if (triggerKey <= 0) return
  val parties = remember(triggerKey) {
    listOf(
      Party(
        speed = 0f,
        maxSpeed = 28f,
        damping = 0.9f,
        spread = 360,
        colors = listOf(0xFFC2412D.toInt(), 0xFF1F6E5C.toInt(), 0xFFD99126.toInt(), 0xFF364B63.toInt()),
        position = Position.Relative(0.5, 0.25),
        emitter = Emitter(duration = 160, TimeUnit.MILLISECONDS).max(65),
      ),
    )
  }
  KonfettiView(
    modifier = modifier,
    parties = parties,
  )
}
