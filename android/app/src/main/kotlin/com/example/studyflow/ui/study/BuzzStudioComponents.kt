package com.example.studyflow.ui.study

import android.media.MediaPlayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyflow.R
import com.example.studyflow.data.BilingualTranslation
import com.example.studyflow.data.Course
import com.example.studyflow.data.formatDuration
import com.example.studyflow.data.parseTranscriptSegments
import com.example.studyflow.data.rebuildTranscriptFromSegments
import com.example.studyflow.ui.theme.Cinnabar
import com.example.studyflow.ui.theme.CinnabarSoft
import com.example.studyflow.ui.theme.Hairline
import com.example.studyflow.ui.theme.InkSoft
import com.example.studyflow.ui.theme.Jade
import com.example.studyflow.ui.theme.JadeSoft
import com.example.studyflow.ui.theme.Paper
import com.example.studyflow.ui.theme.PaperDeep
import com.example.studyflow.ui.theme.Porcelain
import com.example.studyflow.ui.theme.SumiInk
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun LessonAudioPlayerBar(
  localAudioPath: String?,
  remoteAudioUrl: String?,
  apiUrl: String,
  seekRequest: Pair<Int, Long>?,
  onNotify: (String) -> Unit,
) {
  val localFileExists = remember(localAudioPath) {
    !localAudioPath.isNullOrBlank() && File(localAudioPath).exists()
  }
  val resolvedSource = remember(localAudioPath, localFileExists, remoteAudioUrl, apiUrl) {
    when {
      localFileExists -> localAudioPath
      !remoteAudioUrl.isNullOrBlank() -> {
        if (remoteAudioUrl.startsWith("http")) remoteAudioUrl
        else "${apiUrl.trimEnd('/')}/${remoteAudioUrl.trimStart('/')}"
      }
      else -> null
    }
  }

  val speedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
  var speedIdx by remember { mutableIntStateOf(1) }
  var isPrepared by remember(resolvedSource) { mutableStateOf(false) }
  var isPlaying by remember(resolvedSource) { mutableStateOf(false) }
  var positionMs by remember(resolvedSource) { mutableIntStateOf(0) }
  var durationMs by remember(resolvedSource) { mutableIntStateOf(0) }
  var playerHolder by remember(resolvedSource) { mutableStateOf<MediaPlayer?>(null) }

  DisposableEffect(resolvedSource) {
    if (resolvedSource == null) {
      onDispose {}
    } else {
      val mp = MediaPlayer()
      try {
        mp.setDataSource(resolvedSource)
        mp.setOnPreparedListener {
          durationMs = it.duration.coerceAtLeast(1000)
          isPrepared = true
        }
        mp.setOnCompletionListener {
          isPlaying = false
          positionMs = durationMs
        }
        mp.setOnErrorListener { _, _, _ ->
          isPlaying = false
          false
        }
        mp.prepareAsync()
        playerHolder = mp
      } catch (_: Exception) {
        mp.release()
      }
      onDispose {
        try {
          if (mp.isPlaying) mp.stop()
        } catch (_: Exception) {
        }
        mp.release()
        playerHolder = null
      }
    }
  }

  LaunchedEffect(isPlaying, playerHolder) {
    while (isPlaying) {
      val mp = playerHolder
      if (mp != null && isPrepared) {
        try {
          positionMs = mp.currentPosition
        } catch (_: Exception) {
        }
      }
      delay(250)
    }
  }

  LaunchedEffect(seekRequest) {
    val req = seekRequest ?: return@LaunchedEffect
    val targetMs = req.first * 1000
    val mp = playerHolder
    if (mp != null && isPrepared) {
      try {
        mp.seekTo(targetMs.coerceIn(0, durationMs))
        positionMs = targetMs.coerceIn(0, durationMs)
        if (!mp.isPlaying) {
          mp.start()
          isPlaying = true
        }
      } catch (_: Exception) {
        onNotify("Không thể tua âm thanh tới ${formatDuration(req.first)}.")
      }
    } else {
      onNotify("Bài giảng mẫu chưa có tệp âm thanh đính kèm (hãy ghi âm mới để nghe đồng bộ).")
    }
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = Paper,
    border = BorderStroke(1.dp, Hairline),
  ) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        EditorialBadge(
          text = if (resolvedSource != null) "PHÁT ĐỒNG BỘ MỐC GIỜ" else "CHƯA CÓ FILE AUDIO",
          containerColor = if (resolvedSource != null) JadeSoft else PaperDeep,
          contentColor = if (resolvedSource != null) Jade else InkSoft,
        )
        Text(
          "${formatDuration(positionMs / 1000)} / ${formatDuration(durationMs / 1000)}",
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp,
          color = InkSoft,
        )
      }

      if (resolvedSource != null) {
        var sliderVal by remember(positionMs, durationMs) {
          mutableFloatStateOf(if (durationMs > 0) positionMs.toFloat() / durationMs else 0f)
        }
        Slider(
          value = sliderVal.coerceIn(0f, 1f),
          onValueChange = { frac ->
            sliderVal = frac
            val target = (frac * durationMs).toInt()
            positionMs = target
            if (isPrepared) {
              try {
                playerHolder?.seekTo(target)
              } catch (_: Exception) {
              }
            }
          },
          colors = SliderDefaults.colors(
            thumbColor = Cinnabar,
            activeTrackColor = Cinnabar,
            inactiveTrackColor = PaperDeep,
          ),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = {
              val mp = playerHolder
              if (mp != null && isPrepared) {
                if (mp.isPlaying) {
                  mp.pause()
                  isPlaying = false
                } else {
                  mp.start()
                  isPlaying = true
                }
              }
            },
            enabled = isPrepared,
            colors = ButtonDefaults.buttonColors(containerColor = SumiInk),
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
          ) {
            Text(if (isPlaying) "❚❚ Tạm dừng" else "▶ Phát bài giảng", fontSize = 12.sp)
          }

          OutlinedButton(
            onClick = {
              speedIdx = (speedIdx + 1) % speedOptions.size
              val newSpeed = speedOptions[speedIdx]
              val mp = playerHolder
              if (mp != null && isPrepared) {
                try {
                  mp.playbackParams = mp.playbackParams.setSpeed(newSpeed)
                } catch (_: Exception) {
                }
              }
            },
            shape = CircleShape,
            border = BorderStroke(1.dp, Hairline),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
          ) {
            Text("${speedOptions[speedIdx]}x", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SumiInk)
          }
        }
      } else {
        Text(
          "Chạm vào bất kỳ mốc giờ nào trên bài giảng đã ghi âm để nhảy thẳng tới giây đó.",
          style = MaterialTheme.typography.bodySmall,
        )
      }
    }
  }
}

@Composable
fun InteractiveTranscriptEditor(
  transcript: String,
  onSeekSeconds: (Int) -> Unit,
  onSaveTranscript: (String) -> Unit,
) {
  val segments = remember(transcript) { parseTranscriptSegments(transcript) }
  var query by remember { mutableStateOf("") }
  var editingIdx by remember { mutableIntStateOf(-1) }
  var draftText by remember { mutableStateOf("") }

  val filtered = remember(segments, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) segments
    else segments.filter { it.text.lowercase().contains(q) || it.timestamp.contains(q) }
  }

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    OutlinedTextField(
      value = query,
      onValueChange = { query = it },
      label = { Text("Tìm trong transcript (từ khoá hoặc mốc giờ)...") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    if (filtered.isEmpty()) {
      Text("Không tìm thấy đoạn chép lời phù hợp.", style = MaterialTheme.typography.bodySmall)
    } else {
      filtered.forEach { seg ->
        val isEditing = editingIdx == seg.index
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = Paper,
          border = BorderStroke(1.dp, if (isEditing) Jade else Hairline),
        ) {
          Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                  modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSeekSeconds(seg.startSec) },
                  shape = CircleShape,
                  color = CinnabarSoft,
                ) {
                  Text(
                    "▶ ${seg.timestamp}",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Cinnabar,
                  )
                }
                if (!seg.speaker.isNullOrBlank()) {
                  EditorialBadge(seg.speaker, PaperDeep, InkSoft)
                }
              }

              TextButton(
                onClick = {
                  if (isEditing) {
                    editingIdx = -1
                  } else {
                    editingIdx = seg.index
                    draftText = seg.text
                  }
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
              ) {
                Text(if (isEditing) "Huỷ" else "Sửa", fontSize = 11.sp, color = Jade)
              }
            }

            if (isEditing) {
              OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
              )
              Button(
                onClick = {
                  val updated = segments.map { s ->
                    if (s.index == seg.index) s.copy(text = draftText.trim()) else s
                  }
                  onSaveTranscript(rebuildTranscriptFromSegments(updated))
                  editingIdx = -1
                },
                colors = ButtonDefaults.buttonColors(containerColor = Jade),
                shape = CircleShape,
                modifier = Modifier.align(Alignment.End),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
              ) {
                Text("Lưu đoạn này", fontSize = 11.sp)
              }
            } else {
              Text(seg.text, style = MaterialTheme.typography.bodyMedium, color = SumiInk)
            }
          }
        }
      }
    }
  }
}

@Composable
fun BilingualSegmentsCard(
  translation: BilingualTranslation,
  onSeekSeconds: (Int) -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = JadeSoft.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, Jade.copy(alpha = 0.45f)),
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      EditorialBadge(
        text = if (translation.targetLang == "en") "SONG NGỮ VIỆT ↔ ANH" else "SONG NGỮ ANH ↔ VIỆT",
        containerColor = Porcelain,
        contentColor = Jade,
      )
      translation.segments.forEach { seg ->
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = Porcelain,
        ) {
          Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (seg.timestamp.isNotBlank()) {
              Text(
                "[${seg.timestamp}]",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = Cinnabar,
                modifier = Modifier.clickable {
                  onSeekSeconds(com.example.studyflow.data.parseTimestampToSeconds(seg.timestamp))
                },
              )
            }
            Text(seg.original, style = MaterialTheme.typography.bodySmall, color = InkSoft)
            Text(seg.translated, style = MaterialTheme.typography.bodyMedium, color = SumiInk, fontWeight = FontWeight.Medium)
          }
        }
      }
    }
  }
}

@Composable
fun PomodoroFocusCard(
  courses: List<Course>,
  focusMinutesByCourse: Map<String, Int>,
  streakDays: Int,
  onRecordSession: (String, Int) -> Unit,
  onCelebrate: () -> Unit = {},
) {
  var selectedCourseId by remember { mutableStateOf(courses.firstOrNull()?.id ?: "general") }
  LaunchedEffect(courses) {
    if (courses.isNotEmpty() && courses.none { it.id == selectedCourseId }) {
      selectedCourseId = courses.first().id
    }
  }

  val presets = listOf(25 to "25p", 50 to "50p", 90 to "90p")
  var presetMinutes by remember { mutableIntStateOf(25) }
  var remainingSec by remember { mutableIntStateOf(25 * 60) }
  var isRunning by remember { mutableStateOf(false) }

  LaunchedEffect(isRunning, remainingSec) {
    if (isRunning && remainingSec > 0) {
      delay(1000)
      remainingSec -= 1
      if (remainingSec == 0) {
        isRunning = false
        onRecordSession(selectedCourseId, presetMinutes)
        onCelebrate()
        remainingSec = presetMinutes * 60
      }
    }
  }

  val totalSec = (presetMinutes * 60).coerceAtLeast(1)
  val progress = ((totalSec - remainingSec).toFloat() / totalSec).coerceIn(0f, 1f)
  val courseFocusMin = focusMinutesByCourse[selectedCourseId] ?: 0

  BorderBeamBox(
    modifier = Modifier.fillMaxWidth(),
    cornerRadius = 26.dp,
    active = isRunning,
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(26.dp),
      color = Porcelain,
    ) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          EditorialBadge("POMODORO TẬP TRUNG", JadeSoft, Jade)
          EditorialBadge("CHUỖI $streakDays NGÀY", CinnabarSoft, Cinnabar)
        }

        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
          shape = RoundedCornerShape(18.dp),
        ) {
          Image(
            painter = painterResource(R.drawable.art_pomodoro_desk),
            contentDescription = "Góc học tập tập trung",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        if (courses.isNotEmpty()) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(courses, key = { it.id }) { c ->
              FilterChip(
                selected = selectedCourseId == c.id,
                onClick = { selectedCourseId = c.id },
                label = {
                  Text(
                    c.code,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = courseAccentColor(c.code, c.name),
                  selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                ),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          TidalPomodoroRing(
            progress = if (progress == 0f) 0.18f else progress,
            timeText = formatDuration(remainingSec),
            running = isRunning,
          )

          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              "Đã học môn này: ${courseFocusMin}p",
              style = MaterialTheme.typography.bodySmall,
              color = Jade,
              maxLines = 1,
              softWrap = false,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              presets.forEach { (mins, label) ->
                val active = presetMinutes == mins
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .tactilePressScale {
                      isRunning = false
                      presetMinutes = mins
                      remainingSec = mins * 60
                    },
                  shape = CircleShape,
                  color = if (active) Cinnabar else PaperDeep,
                ) {
                  Box(
                    modifier = Modifier.padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      label,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = if (active) androidx.compose.ui.graphics.Color.White else InkSoft,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Button(
                onClick = { isRunning = !isRunning },
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isRunning) Cinnabar else SumiInk,
                  contentColor = if (isRunning) androidx.compose.ui.graphics.Color.White else Porcelain,
                ),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  if (isRunning) "Tạm dừng" else "Bắt đầu",
                  fontSize = 11.sp,
                  maxLines = 1,
                  softWrap = false,
                )
              }
              OutlinedButton(
                onClick = {
                  isRunning = false
                  val elapsedMin = ((totalSec - remainingSec) / 60).coerceAtLeast(1)
                  val logged = if (remainingSec == totalSec) presetMinutes else elapsedMin
                  onRecordSession(selectedCourseId, logged)
                  onCelebrate()
                  remainingSec = presetMinutes * 60
                },
                border = BorderStroke(1.dp, Jade),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  "Hoàn tất",
                  fontSize = 11.sp,
                  color = Jade,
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
  }
}
