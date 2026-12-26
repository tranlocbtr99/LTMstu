package com.example.studyflow.ui.study

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.studyflow.data.OtaUpdateManager
import com.example.studyflow.data.ThemeMode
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FULL_PRIVACY_POLICY_TEXT = """
1. Lưu trữ ưu tiên Offline (Local-First)
Toàn bộ môn học, thời khoá biểu, điểm GPA, flashcard SRS và ghi chú bài giảng của bạn được lưu trực tiếp trên thiết bị (SharedPreferences / LocalStorage). Bạn toàn quyền thêm, sửa hoặc xoá dữ liệu bất kỳ lúc nào.

2. Đồng bộ Cloud Cloudflare D1 (Tuỳ chọn)
Dữ liệu học tập chỉ được đẩy lên Cloudflare D1 khi bạn chủ động đăng ký/đăng nhập tài khoản đồng bộ và bấm "Đẩy lên". Mật khẩu được băm bằng PBKDF2-SHA256 kèm salt ngẫu nhiên.

3. Xử lý AI theo yêu cầu (Google Gemini API)
Âm thanh bài giảng, ảnh thời khoá biểu, ảnh bảng/slide hoặc câu hỏi Gia sư AI chỉ được gửi tới máy chủ Worker & Gemini API khi bạn chủ động kích hoạt tính năng tương ứng. StudyFlow không tự động ghi âm nền.

4. Không theo dõi quảng cáo bên thứ ba
StudyFlow v2 không tích hợp SDK quảng cáo, không bán dữ liệu cá nhân và không thu thập thông tin định danh ngoài mục đích đồng bộ học tập.

5. Bản quyền & Điều khoản sử dụng
StudyFlow v2 © 2026. Ứng dụng được xây dựng nhằm hỗ trợ sinh viên Việt Nam tối ưu hoá việc học đại học. Người dùng chịu trách nhiệm về nội dung bài giảng và tài liệu chia sẻ trong nhóm lớp.
"""

@Composable
fun SplashScreen() {
  val sealScale = remember { Animatable(0.76f) }
  val contentAlpha = remember { Animatable(0f) }
  val progress = remember { Animatable(0f) }

  LaunchedEffect(Unit) {
    sealScale.animateTo(
      targetValue = 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
    )
  }
  LaunchedEffect(Unit) {
    contentAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    progress.animateTo(1f, animationSpec = tween(920, easing = FastOutSlowInEasing))
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Paper),
    contentAlignment = Alignment.Center,
  ) {
    InkMistAmbientBackdrop(modifier = Modifier.fillMaxSize())

    Column(
      modifier = Modifier
        .padding(horizontal = 36.dp)
        .graphicsLayer { alpha = contentAlpha.value },
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(76.dp)
          .graphicsLayer {
            scaleX = sealScale.value
            scaleY = sealScale.value
          }
          .clip(RoundedCornerShape(24.dp))
          .background(SumiInk),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Cinnabar.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            "S",
            color = Paper,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
          )
        }
      }

      Text("StudyFlow v2", style = MaterialTheme.typography.displaySmall, color = SumiInk)
      Text(
        "Không gian Học tập & Ghi âm AI",
        style = MaterialTheme.typography.bodyMedium,
        color = InkSoft,
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(10.dp))

      LinearProgressIndicator(
        progress = { progress.value },
        modifier = Modifier
          .width(168.dp)
          .height(4.dp)
          .clip(CircleShape),
        color = Cinnabar,
        trackColor = PaperDeep,
      )
    }
  }
}

@Composable
fun PolicyConsentScreen(
  onAccept: () -> Unit,
) {
  var checked by remember { mutableStateOf(false) }
  var showFullPolicy by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Paper),
  ) {
    InkMistAmbientBackdrop(
      modifier = Modifier
        .fillMaxWidth()
        .height(240.dp),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
          modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(SumiInk),
          contentAlignment = Alignment.Center,
        ) {
          Text("S", color = Paper, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        }
        Column {
          EditorialBadge("CHÀO MỪNG LẦN ĐẦU", CinnabarSoft, Cinnabar)
          Spacer(Modifier.height(4.dp))
          Text("StudyFlow v2", style = MaterialTheme.typography.headlineMedium)
        }
      }

      Text(
        "Chính sách & Quyền riêng tư",
        style = MaterialTheme.typography.displaySmall,
        color = SumiInk,
      )
      Text(
        "Trước khi bắt đầu, vui lòng xem qua cách StudyFlow v2 bảo vệ dữ liệu học tập của bạn:",
        style = MaterialTheme.typography.bodyMedium,
        color = InkSoft,
      )

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Porcelain,
        border = BorderStroke(1.dp, Hairline),
      ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          PolicyBullet("Lưu trữ Offline-First", "Môn học, TKB, GPA, Flashcard SRS và ghi chú lưu trực tiếp trên máy của bạn.")
          PolicyBullet("Cloud Sync D1 tuỳ chọn", "Chỉ đồng bộ lên Cloudflare D1 khi bạn chủ động đăng nhập và bấm sao lưu.")
          PolicyBullet("Gemini AI theo yêu cầu", "Âm thanh bài giảng & ảnh bảng/TKB chỉ gửi lên AI khi bạn bấm nút xử lý.")
          PolicyBullet("Không quảng cáo & theo dõi", "Không thu thập dữ liệu quảng cáo bên thứ ba, tôn trọng quyền riêng tư sinh viên.")
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Porcelain,
        border = BorderStroke(1.dp, Hairline),
      ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showFullPolicy = !showFullPolicy },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Toàn văn Chính sách & Điều khoản bản quyền", style = MaterialTheme.typography.titleMedium)
            Text(
              if (showFullPolicy) "Thu gọn ▲" else "Đọc đầy đủ ▼",
              fontSize = 12.sp,
              color = Jade,
              fontWeight = FontWeight.SemiBold,
            )
          }
          AnimatedVisibility(visible = showFullPolicy) {
            Surface(shape = RoundedCornerShape(14.dp), color = Paper) {
              Text(
                FULL_PRIVACY_POLICY_TEXT.trim(),
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                color = SumiInk,
              )
            }
          }
        }
      }

      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { checked = !checked },
        shape = RoundedCornerShape(18.dp),
        color = if (checked) JadeSoft else Porcelain,
        border = BorderStroke(1.dp, if (checked) Jade else Hairline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Checkbox(
            checked = checked,
            onCheckedChange = { checked = it },
            colors = CheckboxDefaults.colors(checkedColor = Jade),
          )
          Text(
            "Tôi đã đọc và đồng ý với Chính sách bảo mật & Quyền riêng tư của StudyFlow v2",
            style = MaterialTheme.typography.bodyMedium,
            color = SumiInk,
          )
        }
      }

      Button(
        onClick = onAccept,
        enabled = checked,
        colors = ButtonDefaults.buttonColors(
          containerColor = SumiInk,
          disabledContainerColor = PaperDeep,
          disabledContentColor = InkSoft,
        ),
        shape = CircleShape,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Text("Bắt đầu sử dụng StudyFlow", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun PolicyBullet(title: String, detail: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text("• $title", style = MaterialTheme.typography.titleMedium, color = SumiInk)
    Text(detail, style = MaterialTheme.typography.bodySmall, color = InkSoft)
  }
}

@Composable
fun SettingsScreen(
  state: StudyUiState,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onUpdateApiUrl: (String) -> Unit,
  onLoginSync: (String, String) -> Unit,
  onRegisterSync: (String, String) -> Unit,
  onPushSync: () -> Unit,
  onPullSync: () -> Unit,
  onLogoutSync: () -> Unit,
  onCheckOta: () -> Unit,
  onDownloadOta: () -> Unit,
  onNotify: (String) -> Unit,
) {
  val context = LocalContext.current
  var draftUrl by remember(state.apiUrl) { mutableStateOf(state.apiUrl) }
  var syncUser by remember { mutableStateOf("") }
  var syncPass by remember { mutableStateOf("") }
  var showFullPolicy by remember { mutableStateOf(false) }

  var micGranted by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
    )
  }
  var installGranted by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls(),
    )
  }

  val micPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    micGranted = granted
    onNotify(if (granted) "Đã cấp quyền Micro ghi âm!" else "Chưa cấp quyền Micro.")
  }

  val installSettingsLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) {
    installGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
  }

  val currentVersion = remember { OtaUpdateManager.getCurrentVersionName(context) }
  val acceptedDateText = remember(state.policyAcceptedAt) {
    state.policyAcceptedAt?.let {
      SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(it))
    } ?: "Đã xác nhận"
  }

  fun copySupportText(label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    onNotify("Đã sao chép $label! Cảm ơn bạn đã ủng hộ StudyFlow v2.")
  }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      StaggeredReveal(0) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Cài đặt & Hệ thống", style = MaterialTheme.typography.headlineMedium)
          Text(
            "Giao diện Mực Đêm, đồng bộ đám mây D1, cập nhật OTA, quyền ứng dụng và thông tin StudyFlow v2.",
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    }

    // Giao diện: Hệ thống / Giấy ấm / Mực đêm
    item {
      StaggeredReveal(1) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialBadge("GIAO DIỆN ĐỌC ĐÊM (MỰC ĐÊM)", CinnabarSoft, Cinnabar)
            Text("Chế độ hiển thị", style = MaterialTheme.typography.titleMedium)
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
                ThemeMode.entries.forEach { mode ->
                  val active = state.themeMode == mode
                  Box(
                    modifier = Modifier
                      .weight(1f)
                      .clip(CircleShape)
                      .background(if (active) SumiInk else PaperDeep)
                      .clickable { onSelectThemeMode(mode) }
                      .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      mode.label,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = if (active) Porcelain else InkSoft,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // a. Tài khoản & Đồng bộ Cloud D1 + Worker URL
    item {
      StaggeredReveal(1) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialBadge("TÀI KHOẢN & ĐỒNG BỘ CLOUD D1", JadeSoft, Jade)

            // Live health pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              item {
                EditorialBadge(
                  text = if (state.serverOnline) "API ONLINE" else "API OFFLINE",
                  containerColor = if (state.serverOnline) JadeSoft else CinnabarSoft,
                  contentColor = if (state.serverOnline) Jade else Cinnabar,
                )
              }
              item {
                EditorialBadge(
                  text = if (state.aiConfigured) "GEMINI AI ✓" else "GEMINI AI ✕",
                  containerColor = if (state.aiConfigured) JadeSoft else PaperDeep,
                  contentColor = if (state.aiConfigured) Jade else InkSoft,
                )
              }
              item {
                EditorialBadge(
                  text = if (state.d1Configured) "D1 DB ✓" else "D1 DB ✕",
                  containerColor = if (state.d1Configured) JadeSoft else PaperDeep,
                  contentColor = if (state.d1Configured) Jade else InkSoft,
                )
              }
              item {
                EditorialBadge(
                  text = if (state.r2Configured) "R2 MEDIA ✓" else "R2 MEDIA ✕",
                  containerColor = if (state.r2Configured) JadeSoft else PaperDeep,
                  contentColor = if (state.r2Configured) Jade else InkSoft,
                )
              }
            }

            OutlinedTextField(
              value = draftUrl,
              onValueChange = { draftUrl = it },
              label = { Text("Cloudflare Worker URL") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Button(
              onClick = { onUpdateApiUrl(draftUrl) },
              colors = ButtonDefaults.buttonColors(containerColor = SumiInk),
              shape = CircleShape,
            ) { Text("Lưu URL & Kiểm tra kết nối", fontSize = 12.sp) }

            Spacer(Modifier.height(2.dp))

            if (state.syncToken == null) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = syncUser,
                  onValueChange = { syncUser = it },
                  label = { Text("Tài khoản") },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = syncPass,
                  onValueChange = { syncPass = it },
                  label = { Text("Mật khẩu") },
                  singleLine = true,
                  modifier = Modifier.weight(1f),
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { onLoginSync(syncUser, syncPass) },
                  enabled = !state.isSyncing,
                  colors = ButtonDefaults.buttonColors(containerColor = Jade),
                  shape = CircleShape,
                ) { Text("Đăng nhập", fontSize = 12.sp) }
                OutlinedButton(
                  onClick = { onRegisterSync(syncUser, syncPass) },
                  enabled = !state.isSyncing,
                  shape = CircleShape,
                ) { Text("Đăng ký mới", fontSize = 12.sp, color = SumiInk) }
              }
            } else {
              Surface(shape = RoundedCornerShape(14.dp), color = JadeSoft) {
                Text(
                  "Đang đăng nhập đồng bộ: ${state.syncUsername ?: "user"}",
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = Jade,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = onPushSync,
                  enabled = !state.isSyncing,
                  colors = ButtonDefaults.buttonColors(containerColor = Jade),
                  shape = CircleShape,
                ) { Text("Đẩy lên D1", fontSize = 12.sp) }
                OutlinedButton(
                  onClick = onPullSync,
                  enabled = !state.isSyncing,
                  shape = CircleShape,
                ) { Text("Tải về máy", fontSize = 12.sp, color = SumiInk) }
                TextButton(onClick = onLogoutSync) {
                  Text("Đăng xuất", fontSize = 12.sp, color = Cinnabar)
                }
              }
            }
          }
        }
      }
    }

    // b. Cập nhật OTA trong app
    item {
      StaggeredReveal(2) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              EditorialBadge("CẬP NHẬT OTA TRONG APP", CinnabarSoft, Cinnabar)
              Text("Hiện tại: v$currentVersion", style = MaterialTheme.typography.labelSmall)
            }
            Text(
              state.otaInfo?.releaseNotes ?: "Kiểm tra bản phát hành APK mới nhất trực tiếp từ Cloudflare Worker.",
              style = MaterialTheme.typography.bodySmall,
            )
            if (state.otaDownloading) {
              LinearProgressIndicator(
                progress = { (state.otaProgressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                  .fillMaxWidth()
                  .height(6.dp)
                  .clip(CircleShape),
                color = Cinnabar,
                trackColor = PaperDeep,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = onCheckOta,
                enabled = !state.otaChecking && !state.otaDownloading,
                shape = CircleShape,
              ) {
                Text(if (state.otaChecking) "Đang kiểm tra..." else "Kiểm tra bản mới", fontSize = 12.sp, color = SumiInk)
              }
              if (state.otaInfo?.isUpdateAvailable == true) {
                Button(
                  onClick = onDownloadOta,
                  enabled = !state.otaDownloading,
                  colors = ButtonDefaults.buttonColors(containerColor = Cinnabar),
                  shape = CircleShape,
                ) {
                  Text(
                    if (state.otaDownloading) "Đang tải ${state.otaProgressPercent}%" else "Tải & Cài v${state.otaInfo.latestVersion}",
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }
        }
      }
    }

    // c. Quản lý Quyền ứng dụng
    item {
      StaggeredReveal(3) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialBadge("QUẢN LÝ QUYỀN ỨNG DỤNG", PaperDeep, SumiInk)

            PermissionRow(
              title = "Micro ghi âm (RECORD_AUDIO)",
              desc = "Dùng để ghi âm bài giảng và tách giọng bằng Gemini.",
              granted = micGranted,
              actionLabel = "Cấp quyền",
              onAction = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            )
            PermissionRow(
              title = "Cài cập nhật OTA (INSTALL_PACKAGES)",
              desc = "Cho phép cài đặt gói APK mới ngay trong ứng dụng.",
              granted = installGranted,
              actionLabel = "Mở cài đặt",
              onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                  installSettingsLauncher.launch(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")),
                  )
                }
              },
            )
            PermissionRow(
              title = "Kết nối Internet (INTERNET)",
              desc = "Dùng cho Gemini AI, đồng bộ Cloudflare D1 và kiểm tra OTA.",
              granted = true,
              actionLabel = if (state.serverOnline) "Đang kết nối" else "Đã cấp",
              onAction = {},
            )
          }
        }
      }
    }

    // d. Chính sách & Quyền riêng tư
    item {
      StaggeredReveal(4) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              EditorialBadge("CHÍNH SÁCH & BẢO MẬT", JadeSoft, Jade)
              Text("Đã đồng ý · $acceptedDateText", style = MaterialTheme.typography.labelSmall, color = Jade)
            }
            Text("Quyền riêng tư & Xử lý dữ liệu AI", style = MaterialTheme.typography.titleMedium)
            Text(
              "Dữ liệu lưu cục bộ trên máy, chỉ đồng bộ D1 hoặc gửi Gemini AI khi bạn chủ động thao tác.",
              style = MaterialTheme.typography.bodySmall,
            )
            TextButton(
              onClick = { showFullPolicy = !showFullPolicy },
              contentPadding = PaddingValues(0.dp),
            ) {
              Text(if (showFullPolicy) "Thu gọn toàn văn ▲" else "Xem toàn văn chính sách ▼", color = Jade, fontSize = 12.sp)
            }
            AnimatedVisibility(visible = showFullPolicy) {
              Surface(shape = RoundedCornerShape(14.dp), color = Paper) {
                Text(
                  FULL_PRIVACY_POLICY_TEXT.trim(),
                  modifier = Modifier.padding(12.dp),
                  style = MaterialTheme.typography.bodySmall,
                  color = SumiInk,
                )
              }
            }
          }
        }
      }
    }

    // e. Bản quyền
    item {
      StaggeredReveal(5) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = Porcelain,
          border = BorderStroke(1.dp, Hairline),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialBadge("BẢN QUYỀN", PaperDeep, SumiInk)
            Text("StudyFlow v2 © 2026", style = MaterialTheme.typography.titleLarge)
            Text(
              "Thiết kế theo phong cách Warm Paper Editorial × Ink-Wash Studio dành riêng cho sinh viên đại học Việt Nam.",
              style = MaterialTheme.typography.bodySmall,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(listOf("Kotlin Jetpack Compose", "Cloudflare Workers & D1", "Google Gemini API")) { tech ->
                EditorialBadge(tech, Paper, InkSoft)
              }
            }
          }
        }
      }
    }

    // f. Ủng hộ tác giả
    item {
      StaggeredReveal(6) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(24.dp),
          color = GoldSoft,
          border = BorderStroke(1.dp, GoldOchre.copy(alpha = 0.45f)),
        ) {
          Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialBadge("ỦNG HỘ TÁC GIẢ", Porcelain, GoldOchre)
            Text("Mời tác giả một ly cà phê sữa đá ☕", style = MaterialTheme.typography.titleLarge, color = SumiInk)
            Text(
              "StudyFlow v2 hoàn toàn miễn phí và không quảng cáo. Bạn có thể tuỳ chỉnh thông tin dưới đây hoặc sao chép nhanh để ủng hộ phát triển dự án:",
              style = MaterialTheme.typography.bodySmall,
              color = SumiInk,
            )

            SupportCopyRow(
              label = "MoMo (Mẫu tuỳ chỉnh)",
              value = "0900 000 000 · StudyFlow Author",
              onCopy = { copySupportText("số MoMo", "0900000000") },
            )
            SupportCopyRow(
              label = "Ngân hàng (Mẫu tuỳ chỉnh)",
              value = "MB Bank · 0123456789 · STUDYFLOW",
              onCopy = { copySupportText("STK Ngân hàng", "0123456789") },
            )
            SupportCopyRow(
              label = "Buy Me a Coffee",
              value = "https://buymeacoffee.com/studyflow",
              onCopy = { copySupportText("liên kết Buy Me a Coffee", "https://buymeacoffee.com/studyflow") },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionRow(
  title: String,
  desc: String,
  granted: Boolean,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = Paper,
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 13.sp)
        Text(desc, style = MaterialTheme.typography.bodySmall)
      }
      Spacer(Modifier.width(8.dp))
      if (granted) {
        EditorialBadge("ĐÃ CẤP", JadeSoft, Jade)
      } else {
        OutlinedButton(
          onClick = onAction,
          shape = CircleShape,
          border = BorderStroke(1.dp, Cinnabar),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
          Text(actionLabel, fontSize = 11.sp, color = Cinnabar, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
private fun SupportCopyRow(
  label: String,
  value: String,
  onCopy: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = Porcelain,
    border = BorderStroke(1.dp, Hairline),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = GoldOchre)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
      }
      OutlinedButton(
        onClick = onCopy,
        shape = CircleShape,
        border = BorderStroke(1.dp, GoldOchre),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
      ) {
        Text("Chép", fontSize = 11.sp, color = GoldOchre, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}
