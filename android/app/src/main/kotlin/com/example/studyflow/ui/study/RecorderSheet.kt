package com.example.studyflow.ui.study

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.studyflow.data.QueueItemStatus
import com.example.studyflow.data.TranscriptionMode
import com.example.studyflow.data.formatDuration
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecorderSheet(
  state: StudyUiState,
  onDismiss: () -> Unit,
  onStartRecording: () -> Unit,
  onStopRecording: () -> Unit,
  onMarkExamFocus: () -> Unit,
  onSelectMode: (TranscriptionMode) -> Unit,
  onVocabChange: (String) -> Unit,
  onSubmitAudio: (String) -> Unit,
  onSubmitText: (String, String) -> Unit,
  onImportAudioUri: (android.net.Uri) -> Unit,
  onAttachBoardPhoto: (android.net.Uri) -> Unit,
  onClearBoardPhoto: () -> Unit,
  onEnqueueBatchUris: (List<android.net.Uri>, String) -> Unit,
  onRunBatchQueue: () -> Unit,
  onRetryBatchItem: (String) -> Unit,
  onClearDoneBatch: () -> Unit,
  onIngestPdfUri: (android.net.Uri, String) -> Unit,
) {
  val context = LocalContext.current
  var selectedCourseId by remember(state.courses, state.recorderCourseId) {
    mutableStateOf(state.recorderCourseId ?: state.courses.firstOrNull()?.id ?: "general")
  }
  var useTextMode by remember { mutableStateOf(false) }
  var manualText by remember { mutableStateOf("") }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) onStartRecording()
  }
  val audioPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetContent(),
  ) { uri ->
    if (uri != null) onImportAudioUri(uri)
  }
  val boardPhotoLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetContent(),
  ) { uri ->
    if (uri != null) onAttachBoardPhoto(uri)
  }
  val batchAudioLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetMultipleContents(),
  ) { uris ->
    if (uris.isNotEmpty()) onEnqueueBatchUris(uris, selectedCourseId)
  }
  val pdfLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.GetContent(),
  ) { uri ->
    if (uri != null) onIngestPdfUri(uri, selectedCourseId)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = Porcelain,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column {
        Text(
          "GEMINI TRANSCRIBE 1 · INTERACTIONS API",
          style = MaterialTheme.typography.labelSmall,
          color = Cinnabar,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          "Phòng ghi âm bài giảng AI",
          style = MaterialTheme.typography.headlineMedium,
        )
      }

      // Source switch
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(Paper)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        listOf(false to "Ghi âm micro", true to "Dán ghi chú thô").forEach { (isText, label) ->
          val active = useTextMode == isText
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .background(if (active) Porcelain else Paper)
              .clickable { useTextMode = isText }
              .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              label,
              fontSize = 12.sp,
              fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
              color = if (active) SumiInk else InkSoft,
            )
          }
        }
      }

      // Scrollable course selector chips (all courses)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.courses, key = { it.id }) { course ->
          FilterChip(
            selected = selectedCourseId == course.id,
            onClick = { selectedCourseId = course.id },
            label = { Text("${course.code} · ${course.name}", fontSize = 11.sp, maxLines = 1) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = SumiInk,
              selectedLabelColor = Porcelain,
            ),
          )
        }
      }

      if (!useTextMode) {
        // Mutually exclusive mode chips per gemini-transcribe-1 rules
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          TranscriptionMode.entries.forEach { mode ->
            val selected = state.recorderMode == mode
            Surface(
              modifier = Modifier
                .weight(1f)
                .tactilePressScale { onSelectMode(mode) },
              shape = RoundedCornerShape(16.dp),
              color = if (selected) (if (mode == TranscriptionMode.Speakers) CinnabarSoft else JadeSoft) else Paper,
              border = BorderStroke(
                1.dp,
                if (selected) (if (mode == TranscriptionMode.Speakers) Cinnabar else Jade) else Hairline,
              ),
            ) {
              Column(Modifier.padding(12.dp)) {
                Text(
                  mode.label,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = SumiInk,
                )
                Text(
                  if (mode == TranscriptionMode.Speakers) "Tách giọng, ≤ 15 phút" else "Ưu tiên thuật ngữ",
                  fontSize = 11.sp,
                  color = InkSoft,
                )
              }
            }
          }
        }

        if (state.recorderMode == TranscriptionMode.Vocab) {
          OutlinedTextField(
            value = state.customVocab,
            onValueChange = onVocabChange,
            label = { Text("Thuật ngữ chuyên ngành (phẩy)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        // Recorder stage
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = Paper,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            WaveformBars(active = state.isRecording)
            Spacer(Modifier.height(10.dp))
            Text(
              formatDuration(state.recordingSeconds),
              fontFamily = FontFamily.Monospace,
              fontSize = 30.sp,
              fontWeight = FontWeight.SemiBold,
              color = SumiInk,
            )
            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (!state.isRecording) {
                Button(
                  onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) onStartRecording() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = Cinnabar),
                  shape = CircleShape,
                ) {
                  Text("Ghi âm", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                  onClick = { audioPickerLauncher.launch("audio/*") },
                  border = BorderStroke(1.dp, Hairline),
                  shape = CircleShape,
                ) {
                  Text("1 file", color = SumiInk, fontWeight = FontWeight.Medium)
                }
                OutlinedButton(
                  onClick = { batchAudioLauncher.launch("audio/*") },
                  border = BorderStroke(1.dp, Jade),
                  shape = CircleShape,
                ) {
                  Text("Nhiều file", color = Jade, fontWeight = FontWeight.SemiBold)
                }
              } else {
                OutlinedButton(
                  onClick = onMarkExamFocus,
                  border = BorderStroke(1.dp, Cinnabar),
                  shape = CircleShape,
                ) {
                  Text("Đánh dấu thi", color = Cinnabar, fontWeight = FontWeight.SemiBold)
                }
                Button(
                  onClick = onStopRecording,
                  colors = ButtonDefaults.buttonColors(containerColor = SumiInk),
                  shape = CircleShape,
                ) {
                  Text("Dừng ghi", fontWeight = FontWeight.SemiBold)
                }
              }
            }

            if (state.examFocusMarkers.isNotEmpty()) {
              Spacer(Modifier.height(10.dp))
              Text(
                "Mốc Trọng tâm thi: ${state.examFocusMarkers.joinToString(" · ")}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Cinnabar,
              )
            }

            if (state.recordedFile != null && !state.isRecording) {
              Spacer(Modifier.height(8.dp))
              Surface(shape = CircleShape, color = JadeSoft) {
                Text(
                  "Sẵn sàng gửi: ${state.recordedFile.name} (${state.recordedFile.length() / 1024} KB)",
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                  fontSize = 11.sp,
                  color = Jade,
                )
              }
            }
          }
        }

        // Buzz Upgrade 4: Resilient Multi-File Batch Queue
        if (state.batchQueue.isNotEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Paper,
            border = BorderStroke(1.dp, Jade.copy(alpha = 0.45f)),
          ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                EditorialBadge("HÀNG ĐỢI XỬ LÝ (${state.batchQueue.size} FILE)", JadeSoft, Jade)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  if (state.batchQueue.any { it.status == QueueItemStatus.Done }) {
                    TextButton(onClick = onClearDoneBatch, contentPadding = PaddingValues(horizontal = 6.dp)) {
                      Text("Xoá xong", fontSize = 11.sp, color = InkSoft)
                    }
                  }
                  Button(
                    onClick = onRunBatchQueue,
                    enabled = !state.isBatchRunning && state.batchQueue.any { it.status == QueueItemStatus.Pending },
                    colors = ButtonDefaults.buttonColors(containerColor = Jade),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  ) {
                    Text(if (state.isBatchRunning) "Đang chạy..." else "Chạy hàng đợi", fontSize = 11.sp)
                  }
                }
              }

              state.batchQueue.forEach { item ->
                val (stLabel, stBg, stFg) = when (item.status) {
                  QueueItemStatus.Pending -> Triple("CHỜ", PaperDeep, InkSoft)
                  QueueItemStatus.Processing -> Triple("ĐANG XỬ LÝ", CinnabarSoft, Cinnabar)
                  QueueItemStatus.Done -> Triple("HOÀN TẤT", JadeSoft, Jade)
                  QueueItemStatus.Error -> Triple("LỖI", CinnabarSoft, Cinnabar)
                }
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp),
                  color = Porcelain,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(Modifier.weight(1f)) {
                      Text(item.fileName, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                      Text(
                        item.errorMessage ?: "${item.sizeKb} KB",
                        fontSize = 10.sp,
                        color = if (item.status == QueueItemStatus.Error) Cinnabar else InkSoft,
                        maxLines = 1,
                      )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                      EditorialBadge(stLabel, stBg, stFg)
                      if (item.status == QueueItemStatus.Error) {
                        TextButton(
                          onClick = { onRetryBatchItem(item.id) },
                          contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                          Text("Thử lại", fontSize = 11.sp, color = Cinnabar, fontWeight = FontWeight.SemiBold)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      } else {
        OutlinedTextField(
          value = manualText,
          onValueChange = { manualText = it },
          label = { Text("Dán nội dung bài giảng / ghi chú thô") },
          minLines = 5,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Feature 3: Optional Whiteboard / Slide Photo Fusion picker
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (state.boardPhotoName != null) JadeSoft else Paper,
        border = BorderStroke(1.dp, if (state.boardPhotoName != null) Jade.copy(alpha = 0.5f) else Hairline),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text(
              if (state.boardPhotoName != null) "Đã ghép ảnh bảng/slide" else "Ảnh bảng / Slide bài giảng",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = if (state.boardPhotoName != null) Jade else SumiInk,
            )
            Text(
              if (state.boardPhotoName != null) {
                "${state.boardPhotoName} (${state.boardPhotoSizeKb} KB) · gemini-helium đa phương thức"
              } else {
                "Tuỳ chọn: trích xuất công thức & sơ đồ ghép vào ghi chú"
              },
              fontSize = 11.sp,
              color = InkSoft,
            )
          }
          if (state.boardPhotoName != null) {
            TextButton(onClick = onClearBoardPhoto) {
              Text("Gỡ", color = Cinnabar, fontSize = 12.sp)
            }
          } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { boardPhotoLauncher.launch("image/*") },
                shape = CircleShape,
                border = BorderStroke(1.dp, Jade),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text("Ảnh bảng", color = Jade, fontSize = 11.sp)
              }
              OutlinedButton(
                onClick = { pdfLauncher.launch("application/pdf") },
                enabled = !state.isProcessingAi,
                shape = CircleShape,
                border = BorderStroke(1.dp, Cinnabar),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text("Nhập PDF", color = Cinnabar, fontSize = 11.sp)
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(onClick = onDismiss) {
          Text("Đóng", color = InkSoft)
        }
        Button(
          onClick = {
            if (useTextMode) onSubmitText(selectedCourseId, manualText)
            else onSubmitAudio(selectedCourseId)
          },
          enabled = !state.isProcessingAi && !state.isRecording,
          colors = ButtonDefaults.buttonColors(containerColor = SumiInk),
          shape = CircleShape,
        ) {
          if (state.isProcessingAi) {
            CircularProgressIndicator(
              modifier = Modifier
                .width(16.dp)
                .height(16.dp),
              color = Porcelain,
              strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(8.dp))
            Text("Đang xử lý AI...")
          } else {
            Text("Tạo ghi chú thông minh", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}

@Composable
private fun WaveformBars(active: Boolean) {
  val transition = rememberInfiniteTransition(label = "wave")
  val anim by transition.animateFloat(
    initialValue = 0.25f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 650),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "bar",
  )

  Row(
    modifier = Modifier.height(34.dp),
    horizontalArrangement = Arrangement.spacedBy(5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    repeat(16) { idx ->
      val factor = if (active) {
        (0.28f + ((idx * 37 % 10) / 10f) * anim).coerceIn(0.25f, 1f)
      } else {
        0.22f + (idx % 3) * 0.1f
      }
      Box(
        modifier = Modifier
          .width(4.dp)
          .height((32 * factor).dp)
          .clip(CircleShape)
          .background(if (active) Cinnabar else PaperDeep),
      )
    }
  }
}
