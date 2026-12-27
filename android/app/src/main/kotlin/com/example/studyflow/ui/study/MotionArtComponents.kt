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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarData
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.studyflow.R
import com.example.studyflow.data.Course
import com.example.studyflow.data.OtaUpdateInfo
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
 * Clean precision circular Pomodoro progress dial (zero liquid slosh / meaningless waves).
 */
@Composable
fun TidalPomodoroRing(
  progress: Float,
  timeText: String,
  running: Boolean,
  modifier: Modifier = Modifier.size(112.dp),
) {
  val smoothProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0.02f, 1f),
    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
    label = "precisionProgress",
  )

  val ringColor = if (running) Cinnabar else Jade
  val innerSurface = PaperDeep

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)
      val stroke = 7.dp.toPx()

      drawCircle(color = innerSurface.copy(alpha = 0.55f), radius = radius - stroke, center = center)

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
        color = ringColor,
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
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = SumiInk,
        maxLines = 1,
        softWrap = false,
      )
      Text(
        if (running) "TẬP TRUNG" else "SẴN SÀNG",
        style = MaterialTheme.typography.labelSmall,
        color = ringColor,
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
 * Editorial Studio Microphone illustration + clean animated equalizer bars (zero abstract rings).
 */
@Composable
fun EchoWaveOrb(
  active: Boolean,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "eqBars")
  val barPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = (2 * PI).toFloat(),
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
    label = "barPhase",
  )

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      modifier = Modifier.size(104.dp),
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(if (active) 2.dp else 1.dp, if (active) Cinnabar else Hairline),
      shadowElevation = if (active) 6.dp else 2.dp,
    ) {
      Image(
        painter = painterResource(R.drawable.art_recorder_mic),
        contentDescription = "Phòng thu âm bài giảng",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    }

    Row(
      modifier = Modifier.height(26.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      repeat(12) { idx ->
        val h = if (active) {
          8f + 16f * ((sin(barPhase + idx * 0.65f) + 1f) / 2f)
        } else {
          6f + (idx % 3) * 3f
        }
        Box(
          modifier = Modifier
            .width(3.5.dp)
            .height(h.dp)
            .clip(CircleShape)
            .background(if (active) Cinnabar else PaperDeep),
        )
      }
    }
  }
}

/**
 * Editorial Floating Snackbar replacing the default black Material bar.
 */
@Composable
fun EditorialFloatingSnackbar(data: SnackbarData) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 6.dp),
    shape = RoundedCornerShape(20.dp),
    color = Porcelain,
    border = BorderStroke(1.dp, Hairline),
    shadowElevation = 8.dp,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(Jade),
      )
      Text(
        text = data.visuals.message,
        style = MaterialTheme.typography.bodyMedium,
        color = SumiInk,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

/**
 * Automatic Startup OTA Update Popup Dialog.
 */
@Composable
fun AutoOtaUpdateDialog(
  otaInfo: OtaUpdateInfo,
  downloading: Boolean,
  progressPercent: Int,
  onDismiss: () -> Unit,
  onUpdateNow: () -> Unit,
) {
  Dialog(onDismissRequest = { if (!downloading) onDismiss() }) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(28.dp),
      color = Porcelain,
      border = BorderStroke(1.dp, Hairline),
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 4.dp,
          ) {
            Image(
              painter = painterResource(R.drawable.ic_studyflow_logo),
              contentDescription = "StudyFlow Logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            EditorialBadge("BẢN CẬP NHẬT MỚI v${otaInfo.latestVersion}", CinnabarSoft, Cinnabar)
            Text(
              "Đã có StudyFlow v${otaInfo.latestVersion}",
              style = MaterialTheme.typography.titleMedium,
              color = SumiInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = Paper,
        ) {
          Text(
            text = otaInfo.releaseNotes.ifBlank { "Cải thiện hiệu năng, giao diện và trải nghiệm học tập." },
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = SumiInk,
          )
        }

        if (downloading) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LinearProgressIndicator(
              progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
              color = Cinnabar,
              trackColor = PaperDeep,
            )
            Text(
              "Đang tải bản cập nhật... $progressPercent%",
              style = MaterialTheme.typography.labelSmall,
              color = Cinnabar,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            enabled = !downloading,
            shape = CircleShape,
            border = BorderStroke(1.dp, Hairline),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
          ) {
            Text("Để sau", fontSize = 12.sp, color = InkSoft, maxLines = 1, softWrap = false)
          }
          Button(
            onClick = onUpdateNow,
            enabled = !downloading,
            colors = ButtonDefaults.buttonColors(containerColor = Cinnabar, contentColor = Color.White),
            shape = CircleShape,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = 10.dp),
          ) {
            Text(
              if (downloading) "$progressPercent%" else "Cập nhật ngay",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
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
