package com.example.studyflow.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

data class StudyPalette(
  val paper: Color,
  val paperDeep: Color,
  val porcelain: Color,
  val hairline: Color,
  val inkWashLight: Color,
  val sumiInk: Color,
  val inkSoft: Color,
  val cinnabar: Color,
  val cinnabarSoft: Color,
  val jade: Color,
  val jadeSoft: Color,
  val goldOchre: Color,
  val goldSoft: Color,
  val slateAccent: Color,
)

val LightStudyPalette = StudyPalette(
  paper = Color(0xFFF6F3EC),
  paperDeep = Color(0xFFEBE4D6),
  porcelain = Color(0xFFFFFDF9),
  hairline = Color(0x1A1B2127),
  inkWashLight = Color(0x121B2127),
  sumiInk = Color(0xFF1A2026),
  inkSoft = Color(0xFF55606C),
  cinnabar = Color(0xFFC2412D),
  cinnabarSoft = Color(0xFFF9EAE7),
  jade = Color(0xFF1E6B5A),
  jadeSoft = Color(0xFFE4F1ED),
  goldOchre = Color(0xFFB58027),
  goldSoft = Color(0xFFF8F1E1),
  slateAccent = Color(0xFF34495E),
)

// Curated Mực Đêm (Sumi Night) editorial palette
val DarkStudyPalette = StudyPalette(
  paper = Color(0xFF12161A),
  paperDeep = Color(0xFF252E36),
  porcelain = Color(0xFF1B2228),
  hairline = Color(0x28EDE7DC),
  inkWashLight = Color(0x18EDE7DC),
  sumiInk = Color(0xFFEDE7DC),
  inkSoft = Color(0xFFA6B0BA),
  cinnabar = Color(0xFFE26A56),
  cinnabarSoft = Color(0xFF311E1C),
  jade = Color(0xFF3CA88E),
  jadeSoft = Color(0xFF192D29),
  goldOchre = Color(0xFFD9A64A),
  goldSoft = Color(0xFF2D2618),
  slateAccent = Color(0xFF7B9AB8),
)

var activeStudyPalette by mutableStateOf(LightStudyPalette)

val Paper: Color get() = activeStudyPalette.paper
val PaperDeep: Color get() = activeStudyPalette.paperDeep
val Porcelain: Color get() = activeStudyPalette.porcelain
val Hairline: Color get() = activeStudyPalette.hairline
val InkWashLight: Color get() = activeStudyPalette.inkWashLight

val SumiInk: Color get() = activeStudyPalette.sumiInk
val InkSoft: Color get() = activeStudyPalette.inkSoft

val Cinnabar: Color get() = activeStudyPalette.cinnabar
val CinnabarSoft: Color get() = activeStudyPalette.cinnabarSoft

val Jade: Color get() = activeStudyPalette.jade
val JadeSoft: Color get() = activeStudyPalette.jadeSoft

val GoldOchre: Color get() = activeStudyPalette.goldOchre
val GoldSoft: Color get() = activeStudyPalette.goldSoft

val SlateAccent: Color get() = activeStudyPalette.slateAccent
