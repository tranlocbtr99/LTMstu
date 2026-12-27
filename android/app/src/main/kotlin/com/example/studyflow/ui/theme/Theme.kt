package com.example.studyflow.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.studyflow.data.ThemeMode

private fun buildLightScheme(p: StudyPalette) = lightColorScheme(
  primary = p.cinnabar,
  onPrimary = p.porcelain,
  primaryContainer = p.cinnabarSoft,
  onPrimaryContainer = p.cinnabar,
  secondary = p.jade,
  onSecondary = p.porcelain,
  secondaryContainer = p.jadeSoft,
  onSecondaryContainer = p.jade,
  tertiary = p.slateAccent,
  background = p.paper,
  onBackground = p.sumiInk,
  surface = p.porcelain,
  onSurface = p.sumiInk,
  surfaceVariant = p.paperDeep,
  onSurfaceVariant = p.inkSoft,
  outline = p.hairline,
)

private fun buildDarkScheme(p: StudyPalette) = darkColorScheme(
  primary = p.cinnabar,
  onPrimary = p.paper,
  primaryContainer = p.cinnabarSoft,
  onPrimaryContainer = p.cinnabar,
  secondary = p.jade,
  onSecondary = p.paper,
  secondaryContainer = p.jadeSoft,
  onSecondaryContainer = p.jade,
  tertiary = p.slateAccent,
  background = p.paper,
  onBackground = p.sumiInk,
  surface = p.porcelain,
  onSurface = p.sumiInk,
  surfaceVariant = p.paperDeep,
  onSurfaceVariant = p.inkSoft,
  outline = p.hairline,
)

@Composable
fun StudyFlowTheme(
  themeMode: ThemeMode = ThemeMode.System,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Dark -> true
    ThemeMode.Light -> false
  }
  val palette = if (useDark) DarkStudyPalette else LightStudyPalette
  if (activeStudyPalette != palette) {
    activeStudyPalette = palette
  }
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !useDark
        controller.isAppearanceLightNavigationBars = !useDark
      }
    }
  }
  MaterialTheme(
    colorScheme = if (useDark) buildDarkScheme(palette) else buildLightScheme(palette),
    typography = studyFlowTypography(palette),
    content = content,
  )
}
