package com.example.studyflow.ui.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyflow.R
import com.example.studyflow.data.grade10To4
import com.example.studyflow.data.grade10ToLetter
import com.example.studyflow.ui.theme.Cinnabar
import com.example.studyflow.ui.theme.CinnabarSoft
import com.example.studyflow.ui.theme.GoldOchre
import com.example.studyflow.ui.theme.GoldSoft
import com.example.studyflow.ui.theme.Hairline
import com.example.studyflow.ui.theme.InkSoft
import com.example.studyflow.ui.theme.Jade
import com.example.studyflow.ui.theme.JadeSoft
import com.example.studyflow.ui.theme.Paper
import com.example.studyflow.ui.theme.PaperDeep
import com.example.studyflow.ui.theme.Porcelain
import com.example.studyflow.ui.theme.SumiInk

private enum class ReviewMode(val label: String) {
  Flashcards("Flashcards"),
  Quiz("Kiểm tra"),
  Concepts("Cốt lõi"),
}

@Composable
fun ReviewScreen(
  state: StudyUiState,
  onGenerate: (String, String) -> Unit,
  onRateCard: (Int, Int) -> Unit,
  onResetFlashcards: () -> Unit,
  onRecordQuizResult: (Int, Int) -> Unit,
  onRemediateMistake: (String, String, String?) -> Unit,
  onSharePack: () -> Unit,
  onImportSharedPack: (String) -> Unit,
  onExportAnkiCsv: () -> Unit,
) {
  var selectedCourseId by remember(state.courses) {
    mutableStateOf(state.examPack.courseId.ifBlank { state.courses.firstOrNull()?.id ?: "" })
  }
  var hint by remember { mutableStateOf("") }
  var mode by remember { mutableStateOf(ReviewMode.Flashcards) }
  var showGenerator by remember { mutableStateOf(false) }
  var showSharePanel by remember { mutableStateOf(false) }
  var importCodeInput by remember { mutableStateOf("") }

  // SRS Flashcards state
  var onlyDue by remember { mutableStateOf(false) }
  var cardCursor by remember(state.examPack.flashcards) { mutableIntStateOf(0) }
  var flipped by remember { mutableStateOf(false) }

  // Interactive Quiz state
  var quizIndex by remember(state.examPack.practiceQuestions) { mutableIntStateOf(0) }
  var showHint by remember { mutableStateOf(false) }
  var answerRevealed by remember { mutableStateOf(false) }
  var userDraftAnswer by remember { mutableStateOf("") }
  val quizResults = remember(state.examPack.practiceQuestions) { mutableStateMapOf<Int, Boolean>() }
  var quizFinished by remember(state.examPack.practiceQuestions) { mutableStateOf(false) }

  val allCards = state.examPack.flashcards
  val nowMs = System.currentTimeMillis()
  val dueIndices = allCards.indices.filter { allCards[it].isDue(nowMs) }
  val visibleIndices = if (onlyDue) dueIndices else allCards.indices.toList()
  val currentActualIndex = visibleIndices.getOrNull(cardCursor % visibleIndices.size.coerceAtLeast(1))

  val questions = state.examPack.practiceQuestions
  val correctCount = quizResults.values.count { it }
  val answeredCount = quizResults.size

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      StaggeredReveal(0) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              EditorialBadge("ÔN THI CÓ TRÍCH DẪN", CinnabarSoft, Cinnabar)
              Row {
                TextButton(onClick = { showSharePanel = !showSharePanel }) {
                  Text(
                    if (showSharePanel) "Đóng mã" else "Mã lớp",
                    color = Jade,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                TextButton(onClick = { showGenerator = !showGenerator }) {
                  Text(
                    if (showGenerator) "Thu gọn" else "Tạo AI",
                    color = SumiInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                modifier = Modifier.size(68.dp),
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 3.dp,
              ) {
                Image(
                  painter = painterResource(R.drawable.art_flashcard_brain),
                  contentDescription = "Ôn tập thông minh",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  state.examPack.title,
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                if (state.examPack.overview.isNotBlank()) {
                  Text(
                    state.examPack.overview,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              EditorialBadge(
                text = "CẦN ÔN: ${dueIndices.size}/${allCards.size} THẺ",
                containerColor = if (dueIndices.isNotEmpty()) CinnabarSoft else JadeSoft,
                contentColor = if (dueIndices.isNotEmpty()) Cinnabar else Jade,
              )
              if (state.lastQuizTotal > 0) {
                EditorialBadge(
                  text = "QUIZ GẦN NHẤT: ${state.lastQuizScore}/${state.lastQuizTotal}",
                  containerColor = GoldSoft,
                  contentColor = GoldOchre,
                )
              }
            }

            AnimatedVisibility(visible = showSharePanel) {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = Paper,
                border = BorderStroke(1.dp, Jade.copy(alpha = 0.4f)),
              ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("CHIA SẺ & NHẬP MÃ ĐỀ CƯƠNG LỚP (6 KÝ TỰ)", style = MaterialTheme.typography.labelSmall, color = Jade)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                      onClick = onSharePack,
                      enabled = !state.isSharingPack,
                      colors = ButtonDefaults.buttonColors(containerColor = Jade),
                      shape = CircleShape,
                    ) {
                      Text(if (state.isSharingPack) "Đang xử lý..." else "Chia sẻ mã lớp", fontSize = 12.sp)
                    }
                    state.sharedPackCode?.let { code ->
                      Surface(shape = RoundedCornerShape(10.dp), color = JadeSoft, border = BorderStroke(1.dp, Jade)) {
                        Text(
                          code,
                          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                          fontFamily = FontFamily.Monospace,
                          fontWeight = FontWeight.Bold,
                          fontSize = 14.sp,
                          color = Jade,
                        )
                      }
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                      value = importCodeInput,
                      onValueChange = { importCodeInput = it.uppercase().take(8) },
                      label = { Text("Nhập mã lớp (VD: SF7K2M)") },
                      singleLine = true,
                      modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                      onClick = {
                        onImportSharedPack(importCodeInput)
                        importCodeInput = ""
                      },
                      enabled = !state.isSharingPack && importCodeInput.isNotBlank(),
                      shape = CircleShape,
                      border = BorderStroke(1.dp, SumiInk),
                    ) {
                      Text("Nhập", color = SumiInk, fontSize = 12.sp)
                    }
                  }
                }
              }
            }

            AnimatedVisibility(visible = showGenerator) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(state.courses, key = { it.id }) { course ->
                    FilterChip(
                      selected = selectedCourseId == course.id,
                      onClick = { selectedCourseId = course.id },
                      label = { Text(course.code, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                      colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SumiInk,
                        selectedLabelColor = Porcelain,
                      ),
                    )
                  }
                }
                OutlinedTextField(
                  value = hint,
                  onValueChange = { hint = it },
                  label = { Text("Gợi ý / trọng tâm từ giảng viên") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth(),
                )
                Button(
                  onClick = {
                    onGenerate(selectedCourseId, hint)
                    showGenerator = false
                  },
                  enabled = !state.isProcessingAi,
                  colors = ButtonDefaults.buttonColors(containerColor = SumiInk, contentColor = Porcelain),
                  shape = CircleShape,
                ) {
                  Text(if (state.isProcessingAi) "Đang tạo bằng Gemini..." else "Tạo bộ ôn thi AI")
                }
              }
            }
          }
        }
      }
    }

    // Mode Switcher
    item {
      StaggeredReveal(1) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = CircleShape,
          color = PaperDeep,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            ReviewMode.entries.forEach { tab ->
              val active = mode == tab
              val bg by animateColorAsState(if (active) SumiInk else PaperDeep, label = "reviewTabBg")
              val fg by animateColorAsState(if (active) Porcelain else InkSoft, label = "reviewTabFg")
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(CircleShape)
                  .background(bg)
                  .clickable { mode = tab }
                  .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg)
              }
            }
          }
        }
      }
    }

    item {
      AnimatedContent(
        targetState = mode,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
        label = "reviewModeContent",
      ) { activeMode ->
        when (activeMode) {
          ReviewMode.Flashcards -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                item {
                  FilterChip(
                    selected = !onlyDue,
                    onClick = { onlyDue = false; cardCursor = 0; flipped = false },
                    label = { Text("Tất cả (${allCards.size})", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SumiInk, selectedLabelColor = Porcelain),
                  )
                }
                item {
                  FilterChip(
                    selected = onlyDue,
                    onClick = { onlyDue = true; cardCursor = 0; flipped = false },
                    label = { Text("Cần ôn (${dueIndices.size})", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Cinnabar, selectedLabelColor = Porcelain),
                  )
                }
                if (allCards.isNotEmpty()) {
                  item {
                    TextButton(
                      onClick = onExportAnkiCsv,
                      contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                      Text("Anki CSV", fontSize = 11.sp, color = SumiInk, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                  }
                }
                if (dueIndices.isEmpty() && allCards.isNotEmpty()) {
                  item {
                    TextButton(
                      onClick = {
                        onResetFlashcards()
                        cardCursor = 0
                        flipped = false
                      },
                      contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                      Text("Ôn sớm lại", fontSize = 11.sp, color = Jade, maxLines = 1, softWrap = false)
                    }
                  }
                }
              }

                  if (currentActualIndex != null) {
                    val card = allCards[currentActualIndex]
                    val displayPos = (cardCursor % visibleIndices.size) + 1
                    Flip3DFlashcard(
                      card = card,
                      indexLabel = "$displayPos/${visibleIndices.size}",
                      flipped = flipped,
                      onToggleFlip = { flipped = !flipped },
                    )

                    Text(
                      "Đánh giá mức nhớ (lưu lịch lặp lại ngắt quãng SRS):",
                      style = MaterialTheme.typography.bodySmall,
                    )

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      OutlinedButton(
                        onClick = {
                          onRateCard(currentActualIndex, 1)
                          flipped = false
                          if (!onlyDue) cardCursor += 1
                        },
                        border = BorderStroke(1.dp, Cinnabar.copy(alpha = 0.7f)),
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                      ) {
                        Text("Quên · 1d", color = Cinnabar, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                      }
                      OutlinedButton(
                        onClick = {
                          onRateCard(currentActualIndex, 3)
                          flipped = false
                          if (!onlyDue) cardCursor += 1
                        },
                        border = BorderStroke(1.dp, GoldOchre.copy(alpha = 0.7f)),
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                      ) {
                        Text("Khó · 3d", color = GoldOchre, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                      }
                      Button(
                        onClick = {
                          onRateCard(currentActualIndex, 7)
                          flipped = false
                          if (!onlyDue) cardCursor += 1
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Jade),
                        shape = CircleShape,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp),
                      ) {
                        Text("Thuộc · 7d", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                      }
                    }
                  } else {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(22.dp),
                  color = JadeSoft,
                  border = BorderStroke(1.dp, Jade.copy(alpha = 0.35f)),
                ) {
                  Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text("Xuất sắc! Không còn thẻ đến hạn hôm nay.", style = MaterialTheme.typography.titleMedium, color = Jade)
                    Text("Tất cả thẻ đã được lên lịch ôn lại trong 1–7 ngày tới.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                      onClick = {
                        onResetFlashcards()
                        onlyDue = false
                        cardCursor = 0
                      },
                      shape = CircleShape,
                      border = BorderStroke(1.dp, Jade),
                    ) {
                      Text("Đặt lại lịch để ôn ngay", color = Jade, fontSize = 12.sp)
                    }
                  }
                }
              }
            }
          }

          ReviewMode.Quiz -> {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              if (questions.isEmpty()) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(20.dp),
                  color = Porcelain,
                  border = BorderStroke(1.dp, Hairline),
                ) {
                  Text(
                    "Chưa có câu hỏi luyện tập. Hãy tạo Bộ ôn thi AI từ ghi chú môn học.",
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              } else if (quizFinished) {
                val pct = ((correctCount * 100f) / questions.size).toInt()
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(24.dp),
                  color = if (pct >= 70) JadeSoft else CinnabarSoft,
                  border = BorderStroke(1.dp, if (pct >= 70) Jade else Cinnabar),
                ) {
                  Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    EditorialBadge(
                      text = "KẾT QUẢ KIỂM TRA",
                      containerColor = Porcelain,
                      contentColor = if (pct >= 70) Jade else Cinnabar,
                    )
                    Text(
                      "$correctCount / ${questions.size} câu đúng ($pct%)",
                      style = MaterialTheme.typography.displaySmall,
                      color = SumiInk,
                    )
                    Text(
                      when {
                        pct >= 85 -> "Nắm rất vững trọng tâm thi! Sẵn sàng bước vào phòng thi."
                        pct >= 60 -> "Khá ổn! Hãy ôn lại những câu chưa đúng bằng Flashcard SRS."
                        else -> "Cần xem lại phần Kiến thức cốt lõi và thử lại lần nữa nhé."
                      },
                      style = MaterialTheme.typography.bodyMedium,
                    )

                    // Per-question breakdown with 1-tap Mistake Clinic for wrong answers
                    Column(
                      modifier = Modifier.fillMaxWidth(),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      questions.forEachIndexed { idx, q ->
                        val isCorrect = quizResults[idx] == true
                        Surface(
                          modifier = Modifier.fillMaxWidth(),
                          shape = RoundedCornerShape(14.dp),
                          color = Porcelain,
                          border = BorderStroke(1.dp, if (isCorrect) Jade.copy(alpha = 0.4f) else Cinnabar.copy(alpha = 0.4f)),
                        ) {
                          Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                          ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                              Text(
                                "Câu ${idx + 1} · ${if (isCorrect) "Đúng" else "Chưa đúng"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCorrect) Jade else Cinnabar,
                              )
                              Text(q.question, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                            if (!isCorrect) {
                              TextButton(
                                onClick = { onRemediateMistake(q.question, q.answer, null) },
                                enabled = !state.isRemediating,
                              ) {
                                Text("Chữa lỗi", fontSize = 11.sp, color = Cinnabar, fontWeight = FontWeight.SemiBold)
                              }
                            }
                          }
                        }
                      }
                    }

                    Button(
                      onClick = {
                        quizResults.clear()
                        quizIndex = 0
                        showHint = false
                        answerRevealed = false
                        userDraftAnswer = ""
                        quizFinished = false
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = SumiInk, contentColor = Porcelain),
                      shape = CircleShape,
                    ) {
                      Text("Làm lại bài kiểm tra")
                    }
                  }
                }
              } else {
                val currentQ = questions[quizIndex.coerceIn(0, questions.lastIndex)]
                val progressTarget = (answeredCount.toFloat() / questions.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                  targetValue = progressTarget,
                  animationSpec = tween(400, easing = FastOutSlowInEasing),
                  label = "quizProgress",
                )

                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(20.dp),
                  color = Porcelain,
                  border = BorderStroke(1.dp, Hairline),
                ) {
                  Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text("CÂU ${quizIndex + 1} / ${questions.size}", style = MaterialTheme.typography.labelSmall)
                      Text(
                        "ĐIỂM HIỆN TẠI: $correctCount / $answeredCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = Jade,
                      )
                    }
                    LinearProgressIndicator(
                      progress = { animatedProgress },
                      modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                      color = Jade,
                      trackColor = PaperDeep,
                    )
                  }
                }

                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(24.dp),
                  color = Porcelain,
                  border = BorderStroke(1.dp, Hairline),
                  shadowElevation = 2.dp,
                ) {
                  Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      EditorialBadge("TỰ LUẬN / VẤN ĐÁP", PaperDeep, SumiInk)
                      EditorialBadge(currentQ.difficulty.uppercase(), CinnabarSoft, Cinnabar)
                    }

                    Text(currentQ.question, style = MaterialTheme.typography.titleLarge)

                    OutlinedTextField(
                      value = userDraftAnswer,
                      onValueChange = { userDraftAnswer = it },
                      label = { Text("Ghi nhanh câu trả lời của bạn để tự đối chiếu...") },
                      minLines = 2,
                      modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      OutlinedButton(
                        onClick = { showHint = !showHint },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Hairline),
                      ) {
                        Text(if (showHint) "Ẩn gợi ý" else "Xem gợi ý", color = InkSoft, fontSize = 12.sp)
                      }
                      if (!answerRevealed) {
                        Button(
                          onClick = { answerRevealed = true },
                          colors = ButtonDefaults.buttonColors(containerColor = SumiInk, contentColor = Porcelain),
                          shape = CircleShape,
                        ) {
                          Text("Kiểm tra đáp án", fontSize = 12.sp)
                        }
                      }
                    }

                    AnimatedVisibility(visible = showHint) {
                      Surface(shape = RoundedCornerShape(14.dp), color = GoldSoft) {
                        Text(
                          "Gợi ý: ${currentQ.hint}",
                          modifier = Modifier.padding(12.dp),
                          style = MaterialTheme.typography.bodySmall,
                          color = SumiInk,
                        )
                      }
                    }

                    AnimatedVisibility(visible = answerRevealed) {
                      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                          modifier = Modifier.fillMaxWidth(),
                          shape = RoundedCornerShape(16.dp),
                          color = JadeSoft,
                        ) {
                          Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("ĐÁP ÁN CHUẨN", style = MaterialTheme.typography.labelSmall, color = Jade)
                            Text(currentQ.answer, style = MaterialTheme.typography.bodyMedium, color = SumiInk)
                          }
                        }

                        Text("Bạn tự chấm câu này thế nào?", style = MaterialTheme.typography.bodySmall)
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          OutlinedButton(
                            onClick = {
                              quizResults[quizIndex] = false
                              if (quizIndex >= questions.lastIndex) {
                                quizFinished = true
                                onRecordQuizResult(quizResults.values.count { it }, questions.size)
                              } else {
                                quizIndex += 1
                                showHint = false
                                answerRevealed = false
                                userDraftAnswer = ""
                              }
                            },
                            border = BorderStroke(1.dp, Cinnabar),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                          ) {
                            Text("Chưa đúng (0)", color = Cinnabar, fontSize = 12.sp)
                          }
                          Button(
                            onClick = {
                              quizResults[quizIndex] = true
                              if (quizIndex >= questions.lastIndex) {
                                quizFinished = true
                                onRecordQuizResult(quizResults.values.count { it }, questions.size)
                              } else {
                                quizIndex += 1
                                showHint = false
                                answerRevealed = false
                                userDraftAnswer = ""
                              }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Jade),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                          ) {
                            Text("Đúng (+1)", fontSize = 12.sp)
                          }
                        }

                        // Feature 1: 1-tap Mistake Clinic Remedial Flashcards
                        OutlinedButton(
                          onClick = {
                            onRemediateMistake(currentQ.question, currentQ.answer, userDraftAnswer.takeIf { it.isNotBlank() })
                          },
                          enabled = !state.isRemediating,
                          border = BorderStroke(1.dp, Cinnabar.copy(alpha = 0.6f)),
                          shape = CircleShape,
                          modifier = Modifier.fillMaxWidth(),
                        ) {
                          Text(
                            if (state.isRemediating) "Đang tạo 2 flashcard chữa lỗi..." else "+ Tạo flashcard chữa lỗi câu này",
                            color = Cinnabar,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          ReviewMode.Concepts -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              if (state.examPack.mustKnowConcepts.isEmpty()) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(20.dp),
                  color = Porcelain,
                  border = BorderStroke(1.dp, Hairline),
                ) {
                  Text(
                    "Chưa có danh sách khái niệm cốt lõi. Hãy bấm 'Tạo bộ AI mới' để trích xuất.",
                    modifier = Modifier.padding(18.dp),
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              } else {
                state.examPack.mustKnowConcepts.forEachIndexed { idx, concept ->
                  StaggeredReveal(idx) {
                    Surface(
                      modifier = Modifier.fillMaxWidth(),
                      shape = RoundedCornerShape(20.dp),
                      color = Porcelain,
                      border = BorderStroke(1.dp, Hairline),
                    ) {
                      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                          Text(concept.topic, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                          if (concept.citation.isNotBlank()) {
                            EditorialBadge(concept.citation, JadeSoft, Jade)
                          }
                        }
                        Text(concept.explanation, style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun GpaScreen(
  state: StudyUiState,
  onUpdateGrade: (String, Float) -> Unit,
  onUpdateGoals: (Float, Int) -> Unit,
) {
  var targetInput by remember { mutableStateOf("%.2f".format(state.targetGpa)) }
  var totalInput by remember { mutableStateOf(state.totalCreditsGoal.toString()) }

  LaunchedEffect(state.targetGpa) {
    if (targetInput.toFloatOrNull() != state.targetGpa) {
      targetInput = "%.2f".format(state.targetGpa)
    }
  }
  LaunchedEffect(state.totalCreditsGoal) {
    if (totalInput.toIntOrNull() != state.totalCreditsGoal) {
      totalInput = state.totalCreditsGoal.toString()
    }
  }

  val totalCredits = state.courses.sumOf { it.credits }
  val gpa4 = if (totalCredits > 0) {
    state.courses.sumOf { (grade10To4(it.grade10) * it.credits).toDouble() }.toFloat() / totalCredits
  } else 0f
  val remaining = (state.totalCreditsGoal - totalCredits).coerceAtLeast(1)
  val neededGpa = (state.targetGpa * state.totalCreditsGoal - gpa4 * totalCredits) / remaining
  val feasible = neededGpa <= 4.0f
  val rank = when {
    gpa4 >= 3.6f -> "Xuất sắc"
    gpa4 >= 3.2f -> "Giỏi"
    gpa4 >= 2.5f -> "Khá"
    gpa4 >= 2.0f -> "Trung bình"
    else -> "Cần cải thiện"
  }

  val trajectory = remember(state.courses) {
    var runningCred = 0
    var runningSum = 0f
    state.courses.map { c ->
      runningCred += c.credits
      runningSum += grade10To4(c.grade10) * c.credits
      if (runningCred > 0) runningSum / runningCred else 0f
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      StaggeredReveal(0) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(26.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
          shadowElevation = 2.dp,
        ) {
          Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  modifier = Modifier.size(64.dp),
                  shape = RoundedCornerShape(18.dp),
                  shadowElevation = 3.dp,
                ) {
                  Image(
                    painter = painterResource(R.drawable.art_gpa_trophy),
                    contentDescription = "Mục tiêu học bổng GPA",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  EditorialBadge("GPA", JadeSoft, Jade)
                  Text(
                    "Học lực $rank",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    "$totalCredits / ${state.totalCreditsGoal} TC",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
              AnimatedGpaRing(
                gpa4 = gpa4,
                targetGpa = state.targetGpa,
                rank = rank,
                size = 108.dp,
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = targetInput,
                onValueChange = {
                  targetInput = it
                  it.toFloatOrNull()?.let { v -> onUpdateGoals(v, state.totalCreditsGoal) }
                },
                label = { Text("GPA mục tiêu") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = totalInput,
                onValueChange = {
                  totalInput = it
                  it.toIntOrNull()?.let { v -> onUpdateGoals(state.targetGpa, v) }
                },
                label = { Text("Tổng TC") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }

            if (trajectory.size >= 2) {
              SmoothGpaTrajectoryChart(points = trajectory, target = state.targetGpa)
            }

            Surface(shape = RoundedCornerShape(16.dp), color = if (feasible) JadeSoft else CinnabarSoft) {
              Text(
                if (feasible) {
                  "Để đạt %.2f/4.0 (${state.totalCreditsGoal} TC), cần TB %.2f/4.0 cho $remaining TC còn lại.".format(
                    state.targetGpa,
                    neededGpa.coerceAtLeast(0f),
                  )
                } else {
                  "Mục tiêu yêu cầu %.2f/4.0 (vượt trần 4.0). Nên học cải thiện môn điểm thấp.".format(neededGpa)
                },
                modifier = Modifier.padding(14.dp),
                color = if (feasible) Jade else Cinnabar,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }
    }

    // Feature 4: Vietnamese Scholarship Tier Progress & Retake ROI Optimizer
    item {
      val retakeCandidates = remember(state.courses, totalCredits) {
        if (totalCredits <= 0) emptyList()
        else state.courses
          .filter { it.grade10 < 8.5f }
          .map { c ->
            val gain = ((4.0f - grade10To4(c.grade10)) * c.credits) / totalCredits
            c to gain
          }
          .sortedByDescending { it.second }
      }
      val nextTierLabel = when {
        gpa4 < 2.5f -> "Khá (2.50) · cần +%.2f".format(2.5f - gpa4)
        gpa4 < 3.2f -> "Học bổng Giỏi (3.20) · cần +%.2f".format(3.2f - gpa4)
        gpa4 < 3.6f -> "Học bổng Xuất sắc (3.60) · cần +%.2f".format(3.6f - gpa4)
        else -> "Đã đạt ngưỡng Học bổng Xuất sắc (≥ 3.60)!"
      }

      StaggeredReveal(1) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, GoldOchre.copy(alpha = 0.45f)),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialBadge("HỌC BỔNG & TỐI ƯU HỌC CẢI THIỆN (ROI)", GoldSoft, GoldOchre)
            Text(nextTierLabel, style = MaterialTheme.typography.titleMedium, color = SumiInk)

            // Scholarship tier progress bar (0..4.0)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              LinearProgressIndicator(
                progress = { (gpa4 / 4.0f).coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(CircleShape),
                color = if (gpa4 >= 3.2f) Jade else GoldOchre,
                trackColor = PaperDeep,
              )
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Khá 2.5", style = MaterialTheme.typography.labelSmall, color = if (gpa4 >= 2.5f) Jade else InkSoft)
                Text("Giỏi 3.2", style = MaterialTheme.typography.labelSmall, color = if (gpa4 >= 3.2f) Jade else InkSoft)
                Text("Xuất sắc 3.6", style = MaterialTheme.typography.labelSmall, color = if (gpa4 >= 3.6f) Jade else InkSoft)
                Text("4.0", style = MaterialTheme.typography.labelSmall)
              }
            }

            if (retakeCandidates.isNotEmpty()) {
              Text("XẾP HẠNG MÔN HỌC CẢI THIỆN LÊN A (4.0)", style = MaterialTheme.typography.labelSmall)
              retakeCandidates.take(4).forEachIndexed { idx, (course, gain) ->
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = Paper,
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(Modifier.weight(1f)) {
                      Text("#${idx + 1} · ${course.code} (${course.credits} TC)", style = MaterialTheme.typography.labelSmall, color = Cinnabar, maxLines = 1, softWrap = false)
                      Text(course.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                      Text(
                        "${"%.1f".format(course.grade10)} (${grade10ToLetter(course.grade10)}) → A · Mới: ${"%.2f".format((gpa4 + gain).coerceAtMost(4.0f))}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      EditorialBadge("+%.2f GPA".format(gain), JadeSoft, Jade)
                      OutlinedButton(
                        onClick = { onUpdateGrade(course.id, 8.5f) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Jade),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                      ) {
                        Text("Thử A", fontSize = 11.sp, color = Jade, fontWeight = FontWeight.SemiBold)
                      }
                    }
                  }
                }
              }
            } else {
              Text("Tất cả các môn đều đã đạt A (≥ 8.5)! Không cần học cải thiện.", style = MaterialTheme.typography.bodySmall, color = Jade)
            }
          }
        }
      }
    }

    items(state.courses.size) { idx ->
      val course = state.courses[idx]
      StaggeredReveal(idx + 1) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f)) {
                Text("${course.code} · ${course.credits} TC", style = MaterialTheme.typography.labelSmall)
                Text(course.name, style = MaterialTheme.typography.titleMedium)
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  "%.1f (${grade10ToLetter(course.grade10)})".format(course.grade10),
                  fontFamily = FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                  color = Cinnabar,
                )
                Text(
                  "Hệ 4: %.1f".format(grade10To4(course.grade10)),
                  style = MaterialTheme.typography.labelSmall,
                  color = Jade,
                )
              }
            }
            Slider(
              value = course.grade10,
              onValueChange = { onUpdateGrade(course.id, (it * 10).toInt() / 10f) },
              valueRange = 0f..10f,
              colors = SliderDefaults.colors(
                thumbColor = Cinnabar,
                activeTrackColor = Cinnabar,
                inactiveTrackColor = PaperDeep,
              ),
            )
          }
        }
      }
    }
  }
}
