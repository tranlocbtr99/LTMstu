package com.example.studyflow.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.studyflow.data.ThemeMode
import com.example.studyflow.ui.theme.Paper
import com.example.studyflow.ui.theme.StudyFlowTheme

private fun previewState(theme: ThemeMode = ThemeMode.Light): StudyUiState =
  StudyUiState(
    themeMode = theme,
    hasAcceptedPolicy = true,
    serverOnline = true,
    d1Configured = true,
    aiConfigured = true,
    streakDays = 4,
    focusMinutesByCourse = mapOf("fin-301" to 75, "eco-204" to 50, "mis-210" to 110, "ux-115" to 25),
  )

@Preview(name = "Overview Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun OverviewLightPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Light) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      OverviewScreen(
        state = previewState(ThemeMode.Light),
        dueFlashcardsCount = 3,
        onOpenRecorder = {},
        onGoCourses = {},
        onGoReview = {},
        onGoTimetable = {},
        onGenerateStudyPlan = {},
        onRecordFocusSession = { _, _ -> },
        onCelebrate = {},
      )
    }
  }
}

@Preview(name = "Overview Dark", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun OverviewDarkPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Dark) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      OverviewScreen(
        state = previewState(ThemeMode.Dark),
        dueFlashcardsCount = 3,
        onOpenRecorder = {},
        onGoCourses = {},
        onGoReview = {},
        onGoTimetable = {},
        onGenerateStudyPlan = {},
        onRecordFocusSession = { _, _ -> },
        onCelebrate = {},
      )
    }
  }
}

@Preview(name = "Timetable Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun TimetableLightPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Light) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      TimetableScreen(
        state = previewState(),
        onAddSlot = { _, _, _, _, _, _ -> },
        onUpdateSlot = { _, _, _, _, _, _, _ -> },
        onDeleteSlot = {},
        onScanImage = {},
        onExportIcs = {},
      )
    }
  }
}

@Preview(name = "Courses Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun CoursesLightPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Light) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      CoursesScreen(
        state = previewState(),
        onSelectLesson = {},
        onDeleteLesson = {},
        onAddCourse = { _, _, _, _, _, _ -> },
        onUpdateCourse = { _, _, _, _, _, _, _ -> },
        onDeleteCourse = {},
        onOpenRecorder = {},
        onAskTutor = { _, _ -> },
        onFuseBoardPhoto = { _, _ -> },
        onIngestPdf = { _, _ -> },
        onUpdateTranscript = { _, _ -> },
        onTranslateLesson = { _, _ -> },
        onNotify = {},
        onCopyTranscript = {},
      )
    }
  }
}

@Preview(name = "Review Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun ReviewLightPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Light) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      ReviewScreen(
        state = previewState(),
        onGenerate = { _, _ -> },
        onRateCard = { _, _ -> },
        onResetFlashcards = {},
        onRecordQuizResult = { _, _ -> },
        onRemediateMistake = { _, _, _ -> },
        onSharePack = {},
        onImportSharedPack = {},
        onExportAnkiCsv = {},
      )
    }
  }
}

@Preview(name = "GPA Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun GpaLightPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Light) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      GpaScreen(
        state = previewState(),
        onUpdateGrade = { _, _ -> },
        onUpdateGoals = { _, _ -> },
      )
    }
  }
}

@Preview(name = "Settings Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
fun SettingsLightPreview() {
  StudyFlowTheme(themeMode = ThemeMode.Light) {
    Box(Modifier.fillMaxSize().background(Paper)) {
      SettingsScreen(
        state = previewState(),
        onSelectThemeMode = {},
        onLoginSync = { _, _ -> },
        onRegisterSync = { _, _ -> },
        onPushSync = {},
        onPullSync = {},
        onLogoutSync = {},
        onCheckOta = {},
        onDownloadOta = {},
        onNotify = {},
      )
    }
  }
}
