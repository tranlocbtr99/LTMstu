package com.example.studyflow.ui.study

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import com.example.studyflow.R
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import java.util.Calendar
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyflow.data.NavTab
import com.example.studyflow.data.StudyExporters
import com.example.studyflow.data.grade10To4
import com.example.studyflow.data.grade10ToLetter
import com.example.studyflow.data.parseTimestampToSeconds
import com.example.studyflow.data.todayVietnameseDayOfWeek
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
import com.example.studyflow.ui.theme.StudyFlowTheme
import com.example.studyflow.ui.theme.SumiInk

private enum class AppLaunchStage {
  Splash,
  Consent,
  Main,
}

@Composable
fun StudyFlowApp(vm: StudyFlowViewModel = viewModel()) {
  val state by vm.state.collectAsState()
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showSplash by remember { mutableStateOf(true) }

  LaunchedEffect(Unit) {
    delay(1100)
    showSplash = false
  }

  val stage = when {
    showSplash -> AppLaunchStage.Splash
    !state.hasAcceptedPolicy -> AppLaunchStage.Consent
    else -> AppLaunchStage.Main
  }

  StudyFlowTheme(themeMode = state.themeMode) {
    AnimatedContent(
    targetState = stage,
    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
    label = "appLaunchStage",
  ) { currentStage ->
    when (currentStage) {
      AppLaunchStage.Splash -> SplashScreen()
      AppLaunchStage.Consent -> PolicyConsentScreen(onAccept = vm::acceptPolicy)
      AppLaunchStage.Main -> {
        val dueFlashcardsCount = state.examPack.flashcards.count { it.isDue() }
        val hazeState = remember { HazeState() }
        var confettiTrigger by remember { mutableIntStateOf(0) }
        val greeting = remember {
          when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Chào buổi sáng"
            in 12..17 -> "Chào buổi chiều"
            else -> "Chào buổi tối"
          }
        }

        LaunchedEffect(state.statusMessage) {
          state.statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
          }
        }

        // Silent startup OTA update check after policy acceptance
        LaunchedEffect(state.hasAcceptedPolicy) {
          if (state.hasAcceptedPolicy) {
            vm.checkOtaSilently(context)
          }
        }

        val pendingOta = state.otaInfo
        if (pendingOta != null && pendingOta.isUpdateAvailable && !state.otaDialogDismissed) {
          AutoOtaUpdateDialog(
            otaInfo = pendingOta,
            downloading = state.otaDownloading,
            progressPercent = state.otaProgressPercent,
            onDismiss = vm::dismissOtaDialog,
            onUpdateNow = { vm.downloadAndInstallOta(context) },
          )
        }

        Scaffold(
          containerColor = Paper,
          snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
              EditorialFloatingSnackbar(data)
            }
          },
          bottomBar = {
            FloatingPillNavBar(
              currentTab = state.tab,
              dueReviewCount = dueFlashcardsCount,
              hazeState = hazeState,
              onSelect = vm::selectTab,
            )
          },
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .hazeSource(state = hazeState),
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
              // Editorial Top Header with Official StudyFlow App Logo
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                  Surface(
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(13.dp),
                    shadowElevation = 3.dp,
                  ) {
                    Image(
                      painter = painterResource(R.drawable.ic_studyflow_logo),
                      contentDescription = "StudyFlow Logo",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  Column {
                    Text(
                      if (state.syncUsername != null) "$greeting, ${state.syncUsername}" else greeting,
                      style = MaterialTheme.typography.bodySmall,
                      color = InkSoft,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text("StudyFlow", style = MaterialTheme.typography.titleLarge)
                      Box(
                        modifier = Modifier
                          .size(7.dp)
                          .clip(CircleShape)
                          .background(if (state.serverOnline) Jade else Cinnabar.copy(alpha = 0.7f)),
                      )
                    }
                  }
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Surface(
                    modifier = Modifier.tactilePressScale(onClick = { vm.openRecorder() }),
                    shape = CircleShape,
                    color = Cinnabar,
                    shadowElevation = 6.dp,
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Ghi âm AI",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        "Ghi âm",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                  }

                  Surface(
                    modifier = Modifier
                      .size(38.dp)
                      .tactilePressScale(onClick = { vm.selectTab(NavTab.Settings) }),
                    shape = CircleShape,
                    color = if (state.tab == NavTab.Settings) SumiInk else Porcelain,
                    border = BorderStroke(1.dp, Hairline),
                    shadowElevation = 2.dp,
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Cài đặt",
                        tint = if (state.tab == NavTab.Settings) Porcelain else SumiInk,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }

              // Smooth directional AnimatedContent tab transitions
              AnimatedContent(
                targetState = state.tab,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                  val forward = targetState.ordinal >= initialState.ordinal
                  val offset: (Int) -> Int = { width -> if (forward) width / 8 else -width / 8 }
                  (slideInHorizontally(tween(280), initialOffsetX = offset) + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(220), targetOffsetX = { -offset(it) }) + fadeOut(tween(180)))
                },
                label = "mainTabTransition",
              ) { activeTab ->
                when (activeTab) {
                  NavTab.Overview -> OverviewScreen(
                    state = state,
                    dueFlashcardsCount = dueFlashcardsCount,
                    onOpenRecorder = { vm.openRecorder() },
                    onGoCourses = { vm.selectTab(NavTab.Courses) },
                    onGoReview = { vm.selectTab(NavTab.Review) },
                    onGoTimetable = { vm.selectTab(NavTab.Timetable) },
                    onGenerateStudyPlan = vm::generateExamSprintPlan,
                    onRecordFocusSession = { cid, mins ->
                      vm.recordFocusSession(cid, mins)
                      confettiTrigger += 1
                    },
                    onCelebrate = { confettiTrigger += 1 },
                  )
                  NavTab.Timetable -> TimetableScreen(
                    state = state,
                    onAddSlot = vm::addSlot,
                    onUpdateSlot = vm::updateSlot,
                    onDeleteSlot = vm::deleteSlot,
                    onScanImage = { uri -> vm.scanTimetableImage(context, uri) },
                    onExportIcs = { StudyExporters.exportScheduleIcs(context, state.slots, state.courses) },
                  )
                  NavTab.Courses -> CoursesScreen(
                    state = state,
                    onSelectLesson = vm::selectLesson,
                    onDeleteLesson = vm::deleteLesson,
                    onAddCourse = vm::addCourse,
                    onUpdateCourse = vm::updateCourse,
                    onDeleteCourse = vm::deleteCourse,
                    onOpenRecorder = { courseId -> vm.openRecorder(courseId) },
                    onAskTutor = vm::askCourseTutor,
                    onFuseBoardPhoto = { lessonId, uri -> vm.fuseBoardPhotoIntoLesson(context, lessonId, uri) },
                    onIngestPdf = { uri, courseId -> vm.ingestPdfUri(context, uri, courseId) },
                    onUpdateTranscript = vm::updateLessonTranscript,
                    onTranslateLesson = vm::translateLesson,
                    onNotify = vm::notifyMessage,
                    onCopyTranscript = { text ->
                      val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      cm?.setPrimaryClip(ClipData.newPlainText("StudyFlow Transcript", text))
                      vm.notifyMessage("Đã sao chép transcript gốc!")
                    },
                  )
                  NavTab.Review -> ReviewScreen(
                    state = state,
                    onGenerate = vm::generateExamPack,
                    onRateCard = vm::rateFlashcard,
                    onResetFlashcards = vm::resetFlashcardSchedule,
                    onRecordQuizResult = { score, total ->
                      vm.recordQuizResult(score, total)
                      if (total > 0 && score * 2 >= total) confettiTrigger += 1
                    },
                    onRemediateMistake = vm::remediateQuizMistake,
                    onSharePack = { vm.shareCurrentExamPack(context) },
                    onImportSharedPack = vm::importSharedPackByCode,
                    onExportAnkiCsv = {
                      val csv = StudyExporters.exportFlashcardsToAnkiCsv(state.examPack.flashcards)
                      StudyExporters.shareExportedFile(context, "studyflow-anki-cards.csv", csv, "text/csv")
                    },
                  )
                  NavTab.Gpa -> GpaScreen(
                    state = state,
                    onUpdateGrade = vm::updateCourseGrade,
                    onUpdateGoals = vm::updateGpaGoals,
                  )
                  NavTab.Settings -> SettingsScreen(
                    state = state,
                    onSelectThemeMode = vm::setThemeMode,
                    onLoginSync = vm::loginSync,
                    onRegisterSync = vm::registerSync,
                    onPushSync = vm::pushToCloud,
                    onPullSync = vm::pullFromCloud,
                    onLogoutSync = vm::logoutSync,
                    onCheckOta = { vm.checkOtaUpdate(context) },
                    onDownloadOta = { vm.downloadAndInstallOta(context) },
                    onNotify = vm::notifyMessage,
                  )
                }
              }
            }
            CelebrationConfettiOverlay(triggerKey = confettiTrigger)
          }
        }

        if (state.showRecorderSheet) {
          RecorderSheet(
            state = state,
            onDismiss = vm::closeRecorder,
            onStartRecording = { vm.startRecording(context) },
            onStopRecording = vm::stopRecording,
            onMarkExamFocus = vm::addExamFocusMarker,
            onSelectMode = vm::setRecorderMode,
            onVocabChange = vm::setCustomVocab,
            onSubmitAudio = vm::submitAudioToGemini,
            onSubmitText = vm::summarizeManualText,
            onImportAudioUri = { uri -> vm.importAudioUri(context, uri) },
            onAttachBoardPhoto = { uri -> vm.attachBoardPhoto(context, uri) },
            onClearBoardPhoto = vm::clearBoardPhoto,
            onEnqueueBatchUris = { uris, cid -> vm.enqueueBatchAudioUris(context, uris, cid) },
            onRunBatchQueue = vm::processBatchQueue,
            onRetryBatchItem = vm::retryBatchItem,
            onClearDoneBatch = vm::clearCompletedBatchItems,
            onIngestPdfUri = { uri, cid -> vm.ingestPdfUri(context, uri, cid) },
          )
        }
      }
    }
  }
  }
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun FloatingPillNavBar(
  currentTab: NavTab,
  dueReviewCount: Int,
  hazeState: HazeState,
  onSelect: (NavTab) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val primaryTabs = remember {
    listOf(
      Triple(NavTab.Overview, "Tổng quan", Icons.Rounded.Home),
      Triple(NavTab.Timetable, "TKB", Icons.Rounded.CalendarMonth),
      Triple(NavTab.Courses, "Môn học", Icons.Rounded.AutoStories),
      Triple(NavTab.Review, "Ôn tập", Icons.Rounded.AutoAwesome),
      Triple(NavTab.Gpa, "GPA", Icons.Rounded.Insights),
    )
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 14.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(28.dp))
        .border(1.dp, Hairline, RoundedCornerShape(28.dp))
        .hazeEffect(
          state = hazeState,
          style = HazeMaterials.ultraThin(),
        )
        .background(Porcelain.copy(alpha = 0.78f))
        .padding(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        primaryTabs.forEach { (tab, compactLabel, icon: ImageVector) ->
          val active = tab == currentTab
          val pillBg by animateColorAsState(
            targetValue = if (active) SumiInk else Color.Transparent,
            animationSpec = tween(260),
            label = "navBg",
          )
          val contentColor by animateColorAsState(
            targetValue = if (active) Porcelain else InkSoft,
            animationSpec = tween(260),
            label = "navFg",
          )
          val pillScale by animateFloatAsState(
            targetValue = if (active) 1.03f else 0.96f,
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessMediumLow,
            ),
            label = "navScale",
          )

          Box(
            modifier = Modifier
              .weight(1f)
              .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
              }
              .clip(RoundedCornerShape(22.dp))
              .background(pillBg)
              .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelect(tab)
              }
              .padding(vertical = 7.dp, horizontal = 2.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Box {
                Icon(
                  imageVector = icon,
                  contentDescription = compactLabel,
                  tint = contentColor,
                  modifier = Modifier.size(19.dp),
                )
                if (tab == NavTab.Review && dueReviewCount > 0) {
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .size(7.dp)
                      .clip(CircleShape)
                      .background(if (active) CinnabarSoft else Cinnabar),
                  )
                }
              }
              Text(
                compactLabel,
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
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
}

@Composable
internal fun OverviewScreen(
  state: StudyUiState,
  dueFlashcardsCount: Int,
  onOpenRecorder: () -> Unit,
  onGoCourses: () -> Unit,
  onGoReview: () -> Unit,
  onGoTimetable: () -> Unit,
  onGenerateStudyPlan: (Int) -> Unit,
  onRecordFocusSession: (String, Int) -> Unit,
  onCelebrate: () -> Unit,
) {
  var dailyHours by remember { mutableIntStateOf(3) }
  val totalCredits = state.courses.sumOf { it.credits }
  val gpa4 = if (totalCredits > 0) {
    state.courses.sumOf { (grade10To4(it.grade10) * it.credits).toDouble() }.toFloat() / totalCredits
  } else 0f
  val nextExam = state.courses
    .mapNotNull { c -> c.daysLeft?.takeIf { it >= 0 }?.let { c to it } }
    .minByOrNull { it.second }
  val todayDow = todayVietnameseDayOfWeek()
  val todaySlots = state.slots.filter { it.dayOfWeek == todayDow }.sortedBy { it.startTime }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      StaggeredReveal(0) {
        // Dramatic Illustrated Sumi-Ink Editorial Hero Card with Border Beam
        BorderBeamBox(
          modifier = Modifier.fillMaxWidth(),
          cornerRadius = 30.dp,
          active = true,
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(30.dp)),
          ) {
            Image(
              painter = painterResource(R.drawable.art_hero_studio),
              contentDescription = "StudyFlow AI Studio",
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier = Modifier
                .matchParentSize()
                .background(
                  Brush.horizontalGradient(
                    listOf(
                      Color(0xE8131A22),
                      Color(0xC8182029),
                      Color(0x78172421),
                    ),
                  ),
                ),
            )
            Column(
              modifier = Modifier.padding(20.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = Color(0x40E0654A),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFFFB4A2),
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    "GEMINI STUDIO · GHI ÂM & PDF",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFD6CC),
                    maxLines = 1,
                    softWrap = false,
                  )
                }
              }
              Text(
                "Biến buổi giảng thành ghi chú ôn thi có trích dẫn.",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF7F4EE),
              )
              Text(
                "Ghi âm tách giọng, gắn Trọng tâm thi, nhập Slide PDF & đồng bộ D1.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD0D8E0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = onOpenRecorder,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = Cinnabar,
                    contentColor = Color.White,
                  ),
                  shape = CircleShape,
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                ) {
                  Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Ghi âm ngay", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                  onClick = onGoCourses,
                  border = BorderStroke(1.dp, Color(0x66FFFFFF)),
                  shape = CircleShape,
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                ) {
                  Text("Ghi chú", color = Color(0xFFF7F4EE), maxLines = 1, softWrap = false)
                }
              }
            }
          }
        }
      }
    }

    item {
      StaggeredReveal(1) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = Porcelain,
            shadowElevation = 4.dp,
          ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(JadeSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.School, contentDescription = null, tint = Jade, modifier = Modifier.size(14.dp))
                }
                Text("GPA TÍCH LUỸ", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
              }
              NumberTickerText(
                targetValue = gpa4,
                format = { "%.2f".format(it) },
                style = MaterialTheme.typography.displaySmall,
                color = Jade,
              )
              Text(
                "$totalCredits TC · Mục tiêu ${"%.2f".format(state.targetGpa)}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = Porcelain,
            shadowElevation = 4.dp,
          ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(CinnabarSoft),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.EventAvailable, contentDescription = null, tint = Cinnabar, modifier = Modifier.size(14.dp))
                }
                Text("KỲ THI TỚI", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
              }
              val examDays = nextExam?.second
              if (examDays != null && examDays > 0) {
                NumberTickerText(
                  targetValue = examDays.toFloat(),
                  format = { "${it.toInt()} ngày" },
                  style = MaterialTheme.typography.displaySmall,
                  color = Cinnabar,
                )
              } else {
                Text(
                  if (examDays == 0) "Hôm nay" else "—",
                  style = MaterialTheme.typography.displaySmall,
                  color = Cinnabar,
                  maxLines = 1,
                  softWrap = false,
                )
              }
              Text(
                nextExam?.first?.name ?: "Chưa có lịch thi",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Today quick strip: equal-height Bento cards with strict single-line labels
    item {
      StaggeredReveal(2) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        ) {
          Surface(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .tactilePressScale(onClick = onGoTimetable),
            shape = RoundedCornerShape(22.dp),
            color = Porcelain,
            shadowElevation = 3.dp,
          ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = InkSoft, modifier = Modifier.size(14.dp))
                Text("HÔM NAY", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
              }
              Text("${todaySlots.size} ca học", style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false)
              Text(
                todaySlots.firstOrNull()?.let { "${it.startTime} · ${it.courseName}" } ?: "Không có lớp",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Surface(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .tactilePressScale(onClick = onGoReview),
            shape = RoundedCornerShape(22.dp),
            color = if (dueFlashcardsCount > 0) CinnabarSoft else JadeSoft,
            shadowElevation = 2.dp,
          ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                  Icons.Rounded.Style,
                  contentDescription = null,
                  tint = if (dueFlashcardsCount > 0) Cinnabar else Jade,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  "FLASHCARD SRS",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (dueFlashcardsCount > 0) Cinnabar else Jade,
                  maxLines = 1,
                  softWrap = false,
                )
              }
              Text(
                "$dueFlashcardsCount thẻ đến hạn",
                style = MaterialTheme.typography.titleLarge,
                color = SumiInk,
                maxLines = 1,
                softWrap = false,
              )
              Text(
                "Ôn tập ngay →",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // Next-Wave Feature 3: Course-Linked Tidal Pomodoro + 7-Day Streak + Focus Bar Chart
    item {
      StaggeredReveal(3) {
        PomodoroFocusCard(
          courses = state.courses,
          focusMinutesByCourse = state.focusMinutesByCourse,
          streakDays = state.streakDays,
          onRecordSession = onRecordFocusSession,
          onCelebrate = onCelebrate,
        )
      }
    }

    item {
      StaggeredReveal(4) {
        StreakAdventRow(streakDays = state.streakDays)
      }
    }

    // Feature 2: Smart Exam Sprint Planner (clean 0-wrap layout)
    item {
      StaggeredReveal(4) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialBadge("LỘ TRÌNH ÔN THI AI", CinnabarSoft, Cinnabar)

            Text(
              state.studyPlan?.title ?: "Xếp lịch ôn theo ngày thi, tín chỉ & điểm",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              state.studyPlan?.strategySummary?.takeIf { it.isNotBlank() }
                ?: "Tự động phân bổ thời gian theo lịch thi & $dueFlashcardsCount thẻ đến hạn.",
              style = MaterialTheme.typography.bodySmall,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(2, 3, 4).forEach { hrs ->
                  val active = dailyHours == hrs
                  Box(
                    modifier = Modifier
                      .clip(CircleShape)
                      .background(if (active) SumiInk else PaperDeep)
                      .clickable { dailyHours = hrs }
                      .padding(horizontal = 11.dp, vertical = 6.dp),
                  ) {
                    Text(
                      "${hrs}h",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = if (active) Porcelain else InkSoft,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }
              }

              Button(
                onClick = { onGenerateStudyPlan(dailyHours) },
                enabled = !state.isGeneratingPlan && state.courses.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = SumiInk, contentColor = Porcelain),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
              ) {
                Text(
                  when {
                    state.courses.isEmpty() -> "Thêm môn trước"
                    state.isGeneratingPlan -> "Đang lập..."
                    state.studyPlan == null -> "Tạo lộ trình"
                    else -> "Cập nhật"
                  },
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }

            state.studyPlan?.days?.forEach { day ->
              val (badgeBg, badgeFg) = when (day.priority) {
                "Cao" -> CinnabarSoft to Cinnabar
                "Ôn nhẹ" -> JadeSoft to Jade
                else -> GoldSoft to GoldOchre
              }
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Paper,
              ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${day.dayLabel} · ${day.focusCourse}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    EditorialBadge(day.priority.uppercase(), badgeBg, badgeFg)
                  }
                  Text("Sáng: ${day.morningTask}", style = MaterialTheme.typography.bodySmall, color = SumiInk)
                  Text("Tối: ${day.eveningTask}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
              }
            }
          }
        }
      }
    }

    // Removed redundant Cloud Sync box (accessible cleanly from top-right Settings icon)

    state.lessons.firstOrNull()?.let { latest ->
      item {
        StaggeredReveal(5) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .tactilePressScale(onClick = onGoCourses),
            shape = RoundedCornerShape(24.dp),
            color = Porcelain,
            border = BorderStroke(1.dp, Hairline),
          ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                EditorialBadge("BUỔI HỌC MỚI NHẤT", JadeSoft, Jade)
                Text("${latest.examFocusMarkers.size} mốc thi", style = MaterialTheme.typography.labelSmall, color = Cinnabar)
              }
              Text(latest.title, style = MaterialTheme.typography.titleLarge)
              latest.structuredNote.keyPoints.take(3).forEach { pt ->
                Text("• $pt", style = MaterialTheme.typography.bodyMedium)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun TimetableScreen(
  state: StudyUiState,
  onAddSlot: (String, Int, String, String, String, String) -> Unit,
  onUpdateSlot: (String, String, Int, String, String, String, String) -> Unit,
  onDeleteSlot: (String) -> Unit,
  onScanImage: (android.net.Uri) -> Unit,
  onExportIcs: () -> Unit,
) {
  val dayLabels = mapOf(
    2 to "Thứ 2",
    3 to "Thứ 3",
    4 to "Thứ 4",
    5 to "Thứ 5",
    6 to "Thứ 6",
    7 to "Thứ 7",
    8 to "Chủ nhật",
  )
  val todayDow = todayVietnameseDayOfWeek()

  var selectedDay by remember { mutableIntStateOf(todayDow) }
  var showAdd by remember { mutableStateOf(false) }
  var editingSlotId by remember { mutableStateOf<String?>(null) }

  var courseName by remember { mutableStateOf("") }
  var room by remember { mutableStateOf("") }
  var lecturer by remember { mutableStateOf("") }
  var startTime by remember { mutableStateOf("07:30") }
  var endTime by remember { mutableStateOf("09:50") }
  var dayOfWeek by remember { mutableIntStateOf(todayDow) }

  val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    if (uri != null) onScanImage(uri)
  }

  fun resetForm() {
    editingSlotId = null
    courseName = ""
    room = ""
    lecturer = ""
    startTime = "07:30"
    endTime = "09:50"
    dayOfWeek = todayDow
  }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      StaggeredReveal(0) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "Thời khoá biểu",
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              softWrap = false,
            )
            EditorialBadge(
              "HÔM NAY · ${if (todayDow == 8) "CN" else "T$todayDow"}",
              CinnabarSoft,
              Cinnabar,
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { imagePicker.launch("image/*") },
              enabled = !state.isProcessingAi,
              colors = ButtonDefaults.buttonColors(containerColor = SumiInk, contentColor = Porcelain),
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                if (state.isProcessingAi) "Đang quét" else "Quét AI",
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
              )
            }
            OutlinedButton(
              onClick = {
                if (showAdd) {
                  showAdd = false
                  resetForm()
                } else {
                  resetForm()
                  showAdd = true
                }
              },
              border = BorderStroke(1.dp, Cinnabar),
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                if (showAdd) "Đóng" else "+ Thêm ca",
                color = Cinnabar,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
              )
            }
            OutlinedButton(
              onClick = onExportIcs,
              border = BorderStroke(1.dp, Jade),
              shape = CircleShape,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Text(
                "Lịch .ics",
                color = Jade,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
        }
      }
    }

    if (showAdd) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = Porcelain,
          border = BorderStroke(1.2.dp, Cinnabar.copy(alpha = 0.45f)),
        ) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              if (editingSlotId != null) "CHỈNH SỬA CA HỌC" else "THÊM CA HỌC MỚI",
              style = MaterialTheme.typography.labelSmall,
              color = Cinnabar,
            )
            OutlinedTextField(
              value = courseName,
              onValueChange = { courseName = it },
              label = { Text("Tên môn học") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(listOf(2, 3, 4, 5, 6, 7, 8)) { d ->
                FilterChip(
                  selected = dayOfWeek == d,
                  onClick = { dayOfWeek = d },
                  label = { Text(if (d == 8) "CN" else "T$d", fontSize = 11.sp) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SumiInk,
                    selectedLabelColor = Porcelain,
                  ),
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Bắt đầu") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("Kết thúc") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Phòng") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = lecturer, onValueChange = { lecturer = it }, label = { Text("Giảng viên") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TextButton(onClick = {
                showAdd = false
                resetForm()
              }) { Text("Huỷ", color = InkSoft) }
              Button(
                onClick = {
                  val targetId = editingSlotId
                  if (targetId != null) {
                    onUpdateSlot(targetId, courseName, dayOfWeek, startTime, endTime, room, lecturer)
                  } else {
                    onAddSlot(courseName, dayOfWeek, startTime, endTime, room, lecturer)
                  }
                  showAdd = false
                  resetForm()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Cinnabar),
                shape = CircleShape,
              ) { Text(if (editingSlotId != null) "Lưu thay đổi" else "Lưu ca học") }
            }
          }
        }
      }
    }

    // Interactive 1-Line Day Selector Strip (T2..CN) + Visual Vertical Timeline Rail
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal 1-line Day Strip
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = Porcelain,
          shadowElevation = 3.dp,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            listOf(2, 3, 4, 5, 6, 7, 8).forEach { d ->
              val active = d == selectedDay
              val isToday = d == todayDow
              val count = state.slots.count { it.dayOfWeek == d }
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(16.dp))
                  .background(
                    when {
                      active -> SumiInk
                      isToday -> CinnabarSoft
                      else -> Color.Transparent
                    },
                  )
                  .clickable { selectedDay = d }
                  .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  if (d == 8) "CN" else "T$d",
                  fontSize = 11.sp,
                  fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Medium,
                  color = when {
                    active -> Porcelain
                    isToday -> Cinnabar
                    else -> InkSoft
                  },
                  maxLines = 1,
                  softWrap = false,
                )
                Box(
                  modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                      when {
                        count > 0 && active -> Cinnabar
                        count > 0 -> Jade
                        else -> Color.Transparent
                      },
                    ),
                )
              }
            }
          }
        }

        // Selected Day Visual Timeline
        AnimatedContent(
          targetState = selectedDay,
          transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
          label = "dayTimeline",
        ) { activeDay ->
          val slotsForDay = state.slots.filter { it.dayOfWeek == activeDay }.sortedBy { it.startTime }
          if (slotsForDay.isEmpty()) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(26.dp),
              color = Porcelain,
              shadowElevation = 2.dp,
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Image(
                  painter = painterResource(R.drawable.art_empty_zen),
                  contentDescription = "Ngày rảnh thư thái",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier
                    .size(124.dp)
                    .clip(RoundedCornerShape(24.dp)),
                )
                Text(
                  "${dayLabels[activeDay] ?: ""} không có ca học",
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  softWrap = false,
                )
                Text(
                  "Thời gian tuyệt vời để ôn Flashcard SRS hoặc bật Pomodoro!",
                  style = MaterialTheme.typography.bodySmall,
                  color = InkSoft,
                )
              }
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              slotsForDay.forEach { slot ->
                val accent = courseAccentColor("", slot.courseName)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  // Left Timeline Rail
                  Column(
                    modifier = Modifier.width(48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      slot.startTime,
                      fontFamily = FontFamily.Monospace,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = accent,
                      maxLines = 1,
                      softWrap = false,
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                      modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent),
                    )
                    Box(
                      modifier = Modifier
                        .width(2.dp)
                        .height(48.dp)
                        .background(accent.copy(alpha = 0.25f)),
                    )
                  }

                  // Right Color-Coded Class Card
                  Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = Porcelain,
                    shadowElevation = 3.dp,
                  ) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                      Box(
                        modifier = Modifier
                          .width(5.dp)
                          .fillMaxHeight()
                          .background(accent),
                      )
                      Row(
                        modifier = Modifier
                          .weight(1f)
                          .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                      ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                          Text(
                            slot.courseName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            "${slot.startTime}–${slot.endTime} · ${slot.room.ifBlank { "Chưa rõ phòng" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                          )
                          if (slot.lecturer.isNotBlank()) {
                            Text(
                              slot.lecturer,
                              style = MaterialTheme.typography.bodySmall,
                              maxLines = 1,
                              softWrap = false,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                        Row {
                          TextButton(
                            onClick = {
                              editingSlotId = slot.id
                              courseName = slot.courseName
                              dayOfWeek = slot.dayOfWeek
                              startTime = slot.startTime
                              endTime = slot.endTime
                              room = slot.room
                              lecturer = slot.lecturer
                              showAdd = true
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                          ) {
                            Text("Sửa", fontSize = 11.sp, color = Jade, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                          }
                          TextButton(
                            onClick = { onDeleteSlot(slot.id) },
                            contentPadding = PaddingValues(horizontal = 6.dp),
                          ) {
                            Text("Xoá", fontSize = 11.sp, color = InkSoft, maxLines = 1, softWrap = false)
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
  }
}

@Composable
internal fun CoursesScreen(
  state: StudyUiState,
  onSelectLesson: (String) -> Unit,
  onDeleteLesson: (String) -> Unit,
  onAddCourse: (String, String, Int, String, String, String?) -> Unit,
  onUpdateCourse: (String, String, String, Int, String, String, String?) -> Unit,
  onDeleteCourse: (String) -> Unit,
  onOpenRecorder: (String?) -> Unit,
  onAskTutor: (String, String) -> Unit,
  onFuseBoardPhoto: (String, android.net.Uri) -> Unit,
  onIngestPdf: (android.net.Uri, String) -> Unit,
  onUpdateTranscript: (String, String) -> Unit,
  onTranslateLesson: (String, String) -> Unit,
  onNotify: (String) -> Unit,
  onCopyTranscript: (String) -> Unit,
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var selectedCourseFilterId by remember { mutableStateOf<String?>(null) }
  var showTranscript by remember { mutableStateOf(false) }
  var seekRequest by remember { mutableStateOf<Pair<Int, Long>?>(null) }
  var showCourseForm by remember { mutableStateOf(false) }
  var editingCourseId by remember { mutableStateOf<String?>(null) }

  var tutorCourseId by remember { mutableStateOf(state.courses.firstOrNull()?.id ?: "") }
  var tutorQuestion by remember { mutableStateOf("") }

  LaunchedEffect(state.courses) {
    if (state.courses.none { it.id == tutorCourseId }) {
      tutorCourseId = state.courses.firstOrNull()?.id ?: ""
    }
    if (selectedCourseFilterId != null && state.courses.none { it.id == selectedCourseFilterId }) {
      selectedCourseFilterId = null
    }
  }

  var cCode by remember { mutableStateOf("") }
  var cName by remember { mutableStateOf("") }
  var cCredits by remember { mutableStateOf("3") }
  var cLecturer by remember { mutableStateOf("") }
  var cRoom by remember { mutableStateOf("") }
  var cExamDate by remember { mutableStateOf("") }

  fun resetCourseForm() {
    editingCourseId = null
    cCode = ""
    cName = ""
    cCredits = "3"
    cLecturer = ""
    cRoom = ""
    cExamDate = ""
  }

  val filteredLessons = remember(state.lessons, searchQuery, selectedCourseFilterId) {
    val q = searchQuery.trim().lowercase()
    state.lessons.filter { lesson ->
      val matchesCourse = selectedCourseFilterId == null || lesson.courseId == selectedCourseFilterId
      val matchesQuery = q.isEmpty() ||
        lesson.title.lowercase().contains(q) ||
        lesson.transcript.lowercase().contains(q) ||
        lesson.structuredNote.keyPoints.any { kp -> kp.lowercase().contains(q) } ||
        lesson.structuredNote.formulasAndExamples.any { f -> f.lowercase().contains(q) }
      matchesCourse && matchesQuery
    }
  }
  val activeLesson = filteredLessons.find { it.id == state.selectedLessonId } ?: filteredLessons.firstOrNull()
  val fusePhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    val targetId = activeLesson?.id
    if (uri != null && targetId != null) onFuseBoardPhoto(targetId, uri)
  }
  val pdfIngestLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    if (uri != null) {
      val targetCid = selectedCourseFilterId ?: state.courses.firstOrNull()?.id ?: "general"
      onIngestPdf(uri, targetCid)
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      StaggeredReveal(0) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "Môn học",
              style = MaterialTheme.typography.headlineMedium,
              maxLines = 1,
              softWrap = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = {
                  if (showCourseForm) {
                    showCourseForm = false
                    resetCourseForm()
                  } else {
                    resetCourseForm()
                    showCourseForm = true
                  }
                },
                border = BorderStroke(1.dp, Jade),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text(if (showCourseForm) "Đóng" else "+ Môn", color = Jade, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
              }
              OutlinedButton(
                onClick = { pdfIngestLauncher.launch("application/pdf") },
                enabled = !state.isProcessingAi,
                border = BorderStroke(1.dp, Hairline),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Text("+ PDF", color = SumiInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
              }
            }
          }
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
              Text(
                "Tìm ghi chú, công thức...",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                fontSize = 13.sp,
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }

    // Add / Edit Course Form with real examDate picker
    if (showCourseForm) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = Porcelain,
          border = BorderStroke(1.2.dp, Jade.copy(alpha = 0.5f)),
        ) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              if (editingCourseId != null) "CHỈNH SỬA MÔN HỌC" else "THÊM MÔN HỌC MỚI",
              style = MaterialTheme.typography.labelSmall,
              color = Jade,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = cCode, onValueChange = { cCode = it }, label = { Text("Mã môn") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = cCredits, onValueChange = { cCredits = it }, label = { Text("Số TC") }, singleLine = true, modifier = Modifier.weight(0.6f))
            }
            OutlinedTextField(value = cName, onValueChange = { cName = it }, label = { Text("Tên môn học") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = cLecturer, onValueChange = { cLecturer = it }, label = { Text("Giảng viên") }, singleLine = true, modifier = Modifier.weight(1f))
              OutlinedTextField(value = cRoom, onValueChange = { cRoom = it }, label = { Text("Phòng") }, singleLine = true, modifier = Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = cExamDate,
                onValueChange = { cExamDate = it },
                label = { Text("Ngày thi (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedButton(
                onClick = {
                  showNativeDatePicker(context, cExamDate) { picked -> cExamDate = picked }
                },
                shape = CircleShape,
                border = BorderStroke(1.dp, Jade),
              ) {
                Text("Chọn ngày", fontSize = 11.sp, color = Jade)
              }
            }
            Row(modifier = Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TextButton(onClick = {
                showCourseForm = false
                resetCourseForm()
              }) { Text("Huỷ", color = InkSoft) }
              Button(
                onClick = {
                  val targetId = editingCourseId
                  val cred = cCredits.toIntOrNull() ?: 3
                  val dateOrNull = cExamDate.trim().takeIf { it.isNotBlank() }
                  if (targetId != null) {
                    onUpdateCourse(targetId, cCode, cName, cred, cLecturer, cRoom, dateOrNull)
                  } else {
                    onAddCourse(cCode, cName, cred, cLecturer, cRoom, dateOrNull)
                  }
                  showCourseForm = false
                  resetCourseForm()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Jade),
                shape = CircleShape,
              ) { Text(if (editingCourseId != null) "Lưu môn học" else "Thêm môn học") }
            }
          }
        }
      }
    }

    // Horizontal Illustrated Course Cover Deck (Magazine-style visual cards!)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("BỘ SƯU TẬP MÔN HỌC (${state.courses.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          items(state.courses, key = { "cover_${it.id}" }) { course ->
            val dLeft = course.daysLeft
            val isFiltered = selectedCourseFilterId == course.id
            val countdownBadge = when {
              dLeft == null -> "${course.credits} TC"
              dLeft < 0 -> "Đã thi"
              dLeft == 0 -> "Thi hôm nay!"
              else -> "Còn ${dLeft}d"
            }
            Box(
              modifier = Modifier
                .width(196.dp)
                .height(132.dp)
                .clip(RoundedCornerShape(24.dp))
                .tactilePressScale {
                  selectedCourseFilterId = if (isFiltered) null else course.id
                },
            ) {
              Image(
                painter = painterResource(courseCoverDrawable(course.code, course.name)),
                contentDescription = course.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(
                        Color(0x33000000),
                        Color(0xD812171D),
                      ),
                    ),
                  ),
              )
              if (isFiltered) {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .border(2.dp, Jade, RoundedCornerShape(24.dp)),
                )
              }
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(shape = CircleShape, color = Color(0x45FFFFFF)) {
                    Text(
                      course.code,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      fontFamily = FontFamily.Monospace,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                  Surface(
                    shape = CircleShape,
                    color = if (isFiltered) Jade else Color(0x55000000),
                  ) {
                    Text(
                      if (isFiltered) "Đang lọc" else countdownBadge,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      fontSize = 10.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = Color.White,
                      maxLines = 1,
                      softWrap = false,
                    )
                  }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    course.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    "${course.lecturer.ifBlank { "Chưa rõ GV" }} · ${course.room.ifBlank { "—" }}",
                    fontSize = 11.sp,
                    color = Color(0xFFD6DCE2),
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
    }

    // Compact Action Bar for the active/selected course (replaces redundant vertical course list)
    val focusedCourse = state.courses.find { it.id == selectedCourseFilterId } ?: state.courses.firstOrNull()
    focusedCourse?.let { course ->
      item {
        val dLeft = course.daysLeft
        val examLabel = when {
          dLeft == null -> "Chưa đặt ngày thi"
          dLeft < 0 -> "Đã thi (${course.examDate})"
          dLeft == 0 -> "Thi hôm nay! (${course.examDate})"
          else -> "Còn $dLeft ngày · ${course.examDate}"
        }
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, if (selectedCourseFilterId == course.id) Jade else Hairline),
        ) {
          Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  "${course.code} · ${course.name}",
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  "$examLabel · Điểm: ${"%.1f".format(course.grade10)} (${grade10ToLetter(course.grade10)})",
                  style = MaterialTheme.typography.bodySmall,
                  color = InkSoft,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                onClick = { onOpenRecorder(course.id) },
                border = BorderStroke(1.dp, Cinnabar),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) { Text("Ghi", fontSize = 11.sp, color = Cinnabar, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
              OutlinedButton(
                onClick = {
                  editingCourseId = course.id
                  cCode = course.code
                  cName = course.name
                  cCredits = course.credits.toString()
                  cLecturer = course.lecturer
                  cRoom = course.room
                  cExamDate = course.examDate ?: ""
                  showCourseForm = true
                },
                border = BorderStroke(1.dp, Jade),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) { Text("Sửa", fontSize = 11.sp, color = Jade, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false) }
              OutlinedButton(
                onClick = { onDeleteCourse(course.id) },
                border = BorderStroke(1.dp, Hairline),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              ) { Text("Xoá", fontSize = 11.sp, color = InkSoft, maxLines = 1, softWrap = false) }
            }
          }
        }
      }
    }

    // AI Lesson Notes
    item {
      Spacer(Modifier.height(4.dp))
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("GHI CHÚ BÀI GIẢNG AI (${filteredLessons.size})", style = MaterialTheme.typography.labelSmall)
        if (selectedCourseFilterId != null) {
          val filteredCode = state.courses.find { it.id == selectedCourseFilterId }?.code ?: ""
          TextButton(onClick = { selectedCourseFilterId = null }, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("Đang lọc $filteredCode · Bỏ lọc", fontSize = 11.sp, color = Jade)
          }
        }
      }
    }

    items(filteredLessons, key = { it.id }) { lesson ->
      val selected = lesson.id == activeLesson?.id
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .tactilePressScale { onSelectLesson(lesson.id) },
        shape = RoundedCornerShape(18.dp),
        color = if (selected) CinnabarSoft else Porcelain,
        border = BorderStroke(1.dp, if (selected) Cinnabar else Hairline),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text("${lesson.modeUsed.label} · ${lesson.examFocusMarkers.size} mốc thi", style = MaterialTheme.typography.labelSmall, color = Cinnabar)
            Text(lesson.title, style = MaterialTheme.typography.titleMedium)
          }
          TextButton(onClick = { onDeleteLesson(lesson.id) }) {
            Text("Xoá", fontSize = 11.sp, color = InkSoft)
          }
        }
      }
    }

    activeLesson?.let { lesson ->
      val lessonTranslation = state.bilingualTranslations[lesson.id]
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(lesson.structuredNote.title, style = MaterialTheme.typography.titleLarge)

            // Buzz Upgrade 1: Native Audio Playback Sync Bar (0.75x - 2.0x)
            LessonAudioPlayerBar(
              localAudioPath = lesson.localAudioPath,
              remoteAudioUrl = lesson.audioUrl,
              apiUrl = state.apiUrl,
              seekRequest = seekRequest,
              onNotify = onNotify,
            )

            NoteBlock("Ý chính", lesson.structuredNote.keyPoints, JadeSoft, Jade)
            NoteBlock("Công thức & Ví dụ", lesson.structuredNote.formulasAndExamples, PaperDeep, SumiInk)
            NoteBlock("Dặn dò giảng viên", lesson.structuredNote.lecturerReminders, CinnabarSoft, Cinnabar)
            NoteBlock("Bài tập", lesson.structuredNote.assignments, Paper, InkSoft)

            if (lesson.structuredNote.examFocusClips.isNotEmpty()) {
              Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = CinnabarSoft) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text("TRÍCH ĐOẠN TRỌNG TÂM THI (CHẠM ĐỂ TUA)", style = MaterialTheme.typography.labelSmall, color = Cinnabar)
                  lesson.structuredNote.examFocusClips.forEach { clip ->
                    HighlighterCallout(
                      timestamp = clip.timestamp,
                      summary = clip.summary,
                      modifier = Modifier.clickable {
                        seekRequest = parseTimestampToSeconds(clip.timestamp) to System.currentTimeMillis()
                      },
                    )
                  }
                }
              }
            }

            // Buzz Upgrade 2: 1-Tap Multi-Format Export (MD / TXT / SRT / VTT)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("XUẤT TỆP NHANH (CHIA SẺ / LƯU MÁY)", style = MaterialTheme.typography.labelSmall)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                  OutlinedButton(
                    onClick = {
                      StudyExporters.shareExportedFile(
                        context,
                        "${lesson.id}.md",
                        StudyExporters.exportLessonToMarkdown(lesson),
                        "text/markdown",
                      )
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  ) { Text("MD", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SumiInk) }
                }
                item {
                  OutlinedButton(
                    onClick = {
                      StudyExporters.shareExportedFile(
                        context,
                        "${lesson.id}.txt",
                        StudyExporters.exportLessonToTxt(lesson),
                        "text/plain",
                      )
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  ) { Text("TXT", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = SumiInk) }
                }
                item {
                  OutlinedButton(
                    onClick = {
                      StudyExporters.shareExportedFile(
                        context,
                        "${lesson.id}.srt",
                        StudyExporters.exportLessonToSrt(lesson),
                        "application/x-subrip",
                      )
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  ) { Text("SRT", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Cinnabar) }
                }
                item {
                  OutlinedButton(
                    onClick = {
                      StudyExporters.shareExportedFile(
                        context,
                        "${lesson.id}.vtt",
                        StudyExporters.exportLessonToVtt(lesson),
                        "text/vtt",
                      )
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  ) { Text("VTT", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Jade) }
                }
              }
            }

            // Action bar: Transcript Editor, Copy, Fuse Board Photo, Bilingual Translation
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                OutlinedButton(
                  onClick = { showTranscript = !showTranscript },
                  shape = CircleShape,
                ) {
                  Text(if (showTranscript) "Ẩn biên tập" else "Biên tập transcript", color = SumiInk, fontSize = 12.sp)
                }
              }
              item {
                OutlinedButton(
                  onClick = { onCopyTranscript(lesson.transcript) },
                  shape = CircleShape,
                ) {
                  Text("Chép", color = InkSoft, fontSize = 12.sp)
                }
              }
              item {
                OutlinedButton(
                  onClick = { fusePhotoLauncher.launch("image/*") },
                  enabled = !state.isProcessingAi,
                  border = BorderStroke(1.dp, Jade),
                  shape = CircleShape,
                ) {
                  Text(if (state.isProcessingAi) "Đang ghép..." else "Ghép ảnh bảng", color = Jade, fontSize = 12.sp)
                }
              }
              item {
                OutlinedButton(
                  onClick = { onTranslateLesson(lesson.id, "en") },
                  enabled = !state.isTranslatingLesson,
                  border = BorderStroke(1.dp, Cinnabar),
                  shape = CircleShape,
                ) {
                  Text(if (state.isTranslatingLesson) "Đang dịch..." else "Dịch Việt→Anh", color = Cinnabar, fontSize = 12.sp)
                }
              }
              item {
                OutlinedButton(
                  onClick = { onTranslateLesson(lesson.id, "vi") },
                  enabled = !state.isTranslatingLesson,
                  border = BorderStroke(1.dp, Jade),
                  shape = CircleShape,
                ) {
                  Text("Dịch Anh→Việt", color = Jade, fontSize = 12.sp)
                }
              }
            }

            // Buzz Upgrade 3: Bilingual side-by-side translation cards
            if (lessonTranslation != null && lessonTranslation.segments.isNotEmpty()) {
              BilingualSegmentsCard(
                translation = lessonTranslation,
                onSeekSeconds = { sec -> seekRequest = sec to System.currentTimeMillis() },
              )
            }

            // Buzz Upgrade 1: Interactive Timestamped Transcript Editor
            AnimatedVisibility(visible = showTranscript) {
              InteractiveTranscriptEditor(
                transcript = lesson.transcript,
                onSeekSeconds = { sec -> seekRequest = sec to System.currentTimeMillis() },
                onSaveTranscript = { updated -> onUpdateTranscript(lesson.id, updated) },
              )
            }
          }
        }
      }
    }

    // Feature 1: AI Socratic Course Tutor Panel
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Porcelain,
        border = BorderStroke(1.dp, Jade.copy(alpha = 0.45f)),
      ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              modifier = Modifier.size(54.dp),
              shape = RoundedCornerShape(16.dp),
              shadowElevation = 3.dp,
            ) {
              Image(
                painter = painterResource(R.drawable.art_tutor_owl),
                contentDescription = "Gia sư Cú thông thái AI",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              EditorialBadge("GIA SƯ SOCRATIC AI", JadeSoft, Jade)
              Text("Hỏi đáp bám sát bài giảng", style = MaterialTheme.typography.titleMedium)
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.courses, key = { it.id }) { c ->
              FilterChip(
                selected = tutorCourseId == c.id,
                onClick = { tutorCourseId = c.id },
                label = { Text(c.code, fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SumiInk, selectedLabelColor = Porcelain),
              )
            }
          }
          OutlinedTextField(
            value = tutorQuestion,
            onValueChange = { tutorQuestion = it },
            label = { Text("VD: Vì sao lá chắn thuế làm giảm WACC?") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Button(
            onClick = {
              onAskTutor(tutorCourseId, tutorQuestion)
              tutorQuestion = ""
            },
            enabled = !state.isTutorThinking,
            colors = ButtonDefaults.buttonColors(containerColor = Jade),
            shape = CircleShape,
          ) {
            Text(if (state.isTutorThinking) "Gia sư đang tra cứu..." else "Hỏi Gia sư AI", fontSize = 12.sp)
          }

          state.tutorHistory.take(3).forEach { item ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(16.dp),
              color = Paper,
            ) {
              Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Hỏi: ${item.question}", style = MaterialTheme.typography.titleMedium, color = SumiInk)
                Text(item.answer, style = MaterialTheme.typography.bodyMedium)
                if (item.citations.isNotEmpty()) {
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(item.citations) { cit ->
                      EditorialBadge(cit, JadeSoft, Jade)
                    }
                  }
                }
                if (item.followUpQuestions.isNotEmpty()) {
                  Text("Gợi ý hỏi tiếp:", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                  item.followUpQuestions.forEach { fq ->
                    Surface(
                      modifier = Modifier.clickable { onAskTutor(tutorCourseId, fq) },
                      shape = RoundedCornerShape(10.dp),
                      color = Porcelain,
                      border = BorderStroke(1.dp, Hairline),
                    ) {
                      Text("→ $fq", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontSize = 12.sp, color = Jade)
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
private fun NoteBlock(title: String, items: List<String>, bg: Color, titleColor: Color) {
  if (items.isEmpty()) return
  Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = bg) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(title.uppercase(), style = MaterialTheme.typography.labelSmall, color = titleColor)
      items.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
    }
  }
}
