package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.ArabicFuzzyMatcher
import com.example.audio.SpeechEngineState
import com.example.data.QuranCatalogData
import com.example.data.RecitationErrorEntity
import com.example.data.toEasternArabicDigits
import com.example.ui.RecitationUiState
import com.example.ui.components.AyahNumberBadge
import com.example.ui.components.MushafOrnamentFrame
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.HintAmber
import com.example.ui.theme.MistakeRed
import com.example.ui.theme.WahyThemeExtras
import com.example.ui.theme.rememberDigitalKhattFont

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecitationScreen(
    uiState: RecitationUiState,
    speechState: SpeechEngineState,
    errors: List<RecitationErrorEntity>,
    onSelectPage: (Int) -> Unit,
    onStartMistakesReview: () -> Unit,
    onToggleAutoJump: () -> Unit,
    onStartVoiceAutoJump: () -> Unit,
    onToggleHideAyahs: () -> Unit,
    onPeekAyah: (Int?) -> Unit,
    onToggleVoiceRecitation: () -> Unit,
    onSimulateNextWord: () -> Unit,
    onToggleFirstLetterHint: () -> Unit,
    onRevealHint: () -> Unit,
    onManualCheckText: (String) -> Unit,
    onDismissMutashabihaAlert: () -> Unit,
    onShowMistakesReport: (Boolean) -> Unit,
    onStartDrill: (RecitationErrorEntity) -> Unit,
    onResolveMistake: (Int) -> Unit,
    onClearMistakes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }
    var showMicRationaleDialog by remember { mutableStateOf(false) }
    var micDeniedMessage by remember { mutableStateOf<String?>(null) }

    // Subtle haptic feedback pulse when a word is confirmed or smart backtrack occurs
    LaunchedEffect(uiState.hapticPulseId) {
        if (uiState.hapticPulseId > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    // Silent mistake alert vibration pulse when a word is skipped or paused
    LaunchedEffect(uiState.hapticErrorPulseId) {
        if (uiState.hapticErrorPulseId > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDeniedMessage = null
            onToggleVoiceRecitation()
        } else {
            micDeniedMessage = "تم رفض إذن الميكروفون. يمكنك تفعيله من إعدادات التطبيق أو استخدام المعاينة أدناه."
        }
    }

    fun handleMicButtonClick() {
        if (speechState.isListening) {
            onToggleVoiceRecitation()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micDeniedMessage = null
            onToggleVoiceRecitation()
        } else {
            showMicRationaleDialog = true
        }
    }

    val autoJumpPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceAutoJump()
    }

    val totalWords = uiState.words.size.coerceAtLeast(1)
    val revealedCount = uiState.words.count { it.revealed }
    val progress = (revealedCount.toFloat() / totalWords.toFloat()).coerceIn(0f, 1f)
    val surahInfo = remember(uiState.selectedPage) { QuranCatalogData.surahForPage(uiState.selectedPage) }
    val unresolvedCount = remember(errors) { errors.count { !it.resolved } }
    var testInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Clean calm Hero Header (zero technical terms or codes)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_recitation_sanctuary),
                    contentDescription = stringResource(R.string.content_desc_recitation_header),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x55121514), Color(0xCC121514))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.reviewMistakesMode) "مراجعة أخطائي" else "التسميع الذكي",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color(0xFFECE6D8)
                            )
                            Text(
                                text = if (uiState.reviewMistakesMode) {
                                    "آيات التثبيت والمراجعة المركّزة"
                                } else {
                                    "سورة ${surahInfo.nameArabic} • صفحة ${uiState.selectedPage.toEasternArabicDigits()}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD7B66E)
                            )
                        }
                        IconButton(
                            onClick = { onShowMistakesReport(true) },
                            modifier = Modifier.testTag("recitation_mistakes_report_button")
                        ) {
                            Icon(
                                Icons.Default.Analytics,
                                contentDescription = "سجل الأخطاء ومواضع النسيان",
                                tint = Color(0xFFD7B66E)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = speechState.modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFC2EEDC)
                        )
                        LinearProgressIndicator(
                            progress = { progress },
                            color = Color(0xFF5EC29E),
                            trackColor = Color(0x44FFFFFF),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        // Quick Page Selector Chips + Mistakes Review + Voice Auto-Jump
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = uiState.reviewMistakesMode,
                    onClick = onStartMistakesReview,
                    leadingIcon = {
                        Icon(Icons.Default.HistoryEdu, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = {
                        Text(
                            if (unresolvedCount > 0) "مراجعة أخطائي (${unresolvedCount.toEasternArabicDigits()})" else "مراجعة أخطائي",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.testTag("recitation_mistakes_review_chip")
                )
                FilterChip(
                    selected = uiState.autoJumpEnabled,
                    onClick = onToggleAutoJump,
                    leadingIcon = {
                        Icon(Icons.Default.FindInPage, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("انتقال تلقائي", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("recitation_auto_jump_chip")
                )
                listOf(
                    1 to "الفاتحة",
                    2 to "البقرة",
                    518 to "سورة ق",
                    562 to "الملك",
                    604 to "المعوذات"
                ).forEach { (p, label) ->
                    FilterChip(
                        selected = !uiState.reviewMistakesMode && uiState.selectedPage == p,
                        onClick = { onSelectPage(p) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("recitation_page_chip_$p")
                    )
                }
            }
        }

        // Verified Mutashabihat Alert Banner
        item {
            AnimatedVisibility(visible = uiState.activeMutashabihaAlert != null) {
                uiState.activeMutashabihaAlert?.let { alert ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, WahyThemeExtras.tajweed.ornamentFrame, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "تنبيه متشابهات",
                                tint = WahyThemeExtras.tajweed.goldText,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "تنبيه متشابهات • سورة ${alert.sourceSurahName} (آية ${alert.sourceAyah.toEasternArabicDigits()} • ص ${alert.sourcePage.toEasternArabicDigits()})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = WahyThemeExtras.tajweed.goldText
                                )
                                Text(
                                    text = "﴿${alert.sourceExcerpt}﴾ • تكررت في ${alert.totalCount.toEasternArabicDigits()} مواضع",
                                    fontFamily = mushafFont,
                                    fontSize = 18.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "المرجع: ${alert.referenceSource}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = onDismissMutashabihaAlert) {
                                Icon(Icons.Default.Close, contentDescription = "إخفاء التنبيه", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Calm Tarteel-style UI: live numeric accuracy % and stat pills are intentionally hidden during recitation

        // Interactive Hidden-Ayah Recitation Canvas
        item {
            val grouped = uiState.words.groupBy { it.ayahNumber }
            MushafOrnamentFrame {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.hideAyahs) "وضع إخفاء الآيات (اضغط مطولاً لكشف الآية)" else "وضع الإظهار الكامل",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row {
                            IconButton(
                                onClick = onToggleHideAyahs,
                                modifier = Modifier.testTag("recitation_toggle_hide_button")
                            ) {
                                Icon(
                                    if (uiState.hideAyahs) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "إظهار أو إخفاء الآيات",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { onSelectPage(uiState.selectedPage) },
                                modifier = Modifier.testTag("recitation_reset_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "إعادة الجلسة")
                            }
                        }
                    }

                    if (uiState.words.isEmpty()) {
                        Text(
                            text = "جارٍ تحميل كلمات الصفحة...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        grouped.forEach { (ayahNum, ayahWords) ->
                            val peeking = uiState.peekAyahNumber == ayahNum
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .pointerInput(ayahNum) {
                                        detectTapGestures(
                                            onPress = {
                                                onPeekAyah(ayahNum)
                                                tryAwaitRelease()
                                                onPeekAyah(null)
                                            }
                                        )
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ayahWords.forEach { w ->
                                    val showWord = !uiState.hideAyahs || w.revealed || peeking
                                    val showFirstLetter = !showWord && uiState.firstLetterHintIndex == w.globalIndex
                                    val bgColor = when {
                                        w.globalIndex == uiState.cursorIndex -> MaterialTheme.colorScheme.primaryContainer
                                        w.hinted -> HintAmber.copy(alpha = 0.16f)
                                        w.hadMistake -> MistakeRed.copy(alpha = 0.15f)
                                        w.revealed -> CorrectGreen.copy(alpha = 0.10f)
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                    }
                                    val textColor = when {
                                        w.hinted -> HintAmber
                                        w.hadMistake -> MistakeRed
                                        w.revealed -> MaterialTheme.colorScheme.onBackground
                                        else -> MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bgColor)
                                            .border(
                                                width = if (w.globalIndex == uiState.cursorIndex) 1.5.dp else 0.dp,
                                                color = if (w.globalIndex == uiState.cursorIndex) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = when {
                                                showWord -> w.word
                                                showFirstLetter -> "${ArabicFuzzyMatcher.firstLetterDisplay(w.word)}••"
                                                else -> "•••"
                                            },
                                            fontFamily = mushafFont,
                                            fontSize = 22.sp,
                                            color = when {
                                                showWord -> textColor
                                                showFirstLetter -> HintAmber.copy(alpha = 0.72f)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            }
                                        )
                                    }
                                }
                                AyahNumberBadge(number = ayahNum, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }

                    if (uiState.sessionCompleted && uiState.words.isNotEmpty()) {
                        Surface(
                            color = CorrectGreen.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "ما شاء الله! أتممت تسميع الصفحة بنجاح",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CorrectGreen
                                )
                                Text(
                                    text = "تم تسجيل الإنجاز في ورد اليوم وتحديث درجة الإتقان.",
                                    style = MaterialTheme.typography.labelMedium
                                )
                                if (uiState.selectedPage < 604) {
                                    Button(onClick = { onSelectPage(uiState.selectedPage + 1) }) {
                                        Text("الانتقال للصفحة التالية (${(uiState.selectedPage + 1).toEasternArabicDigits()})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Voice Control Dock (no live spoken transcript card)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (micDeniedMessage != null || speechState.errorMessage != null) {
                        Text(
                            text = micDeniedMessage ?: speechState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MistakeRed,
                            textAlign = TextAlign.Center
                        )
                    } else if (uiState.lastSpokenFeedback.isNotBlank()) {
                        Text(
                            text = uiState.lastSpokenFeedback,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onToggleFirstLetterHint,
                            enabled = !uiState.sessionCompleted && uiState.words.isNotEmpty(),
                            modifier = Modifier.testTag("recitation_first_letter_hint_button")
                        ) {
                            Icon(
                                Icons.Default.TextFields,
                                contentDescription = "إظهار أول حرف باهت",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("حرف أول")
                        }

                        OutlinedButton(
                            onClick = onRevealHint,
                            enabled = !uiState.sessionCompleted && uiState.words.isNotEmpty(),
                            modifier = Modifier.testTag("recitation_hint_button")
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = stringResource(R.string.content_desc_hint),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("تلميح")
                        }

                        Button(
                            onClick = { handleMicButtonClick() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (speechState.isListening) MistakeRed else MaterialTheme.colorScheme.primary
                            ),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("recitation_mic_button")
                        ) {
                            Icon(
                                if (speechState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = if (speechState.isListening) stringResource(R.string.content_desc_mic_stop) else stringResource(R.string.content_desc_mic_start)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (speechState.isListening) "إيقاف" else "ابدأ التسميع")
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { autoJumpPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier.testTag("recitation_voice_auto_jump_button")
                        ) {
                            Icon(Icons.Default.FindInPage, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("انتقال صوتي بالآية", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = onSimulateNextWord,
                            enabled = !uiState.sessionCompleted && uiState.words.isNotEmpty(),
                            modifier = Modifier.testTag("recitation_simulate_word_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("معاينة الكلمة التالية", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = testInput,
                            onValueChange = { testInput = it },
                            placeholder = { Text("اكتب كلمات للتحقق منها...", style = MaterialTheme.typography.labelMedium) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recitation_manual_input")
                        )
                        IconButton(
                            onClick = {
                                onManualCheckText(testInput)
                                testInput = ""
                            },
                            enabled = testInput.isNotBlank(),
                            modifier = Modifier.testTag("recitation_manual_submit")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "تحقق", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (uiState.showMistakesReport) {
        MistakesReportDialog(
            errors = errors,
            onStartDrill = onStartDrill,
            onResolve = onResolveMistake,
            onClearAll = onClearMistakes,
            onDismiss = { onShowMistakesReport(false) }
        )
    }

    if (showMicRationaleDialog) {
        MicPermissionRationaleDialog(
            onAllow = {
                showMicRationaleDialog = false
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = { showMicRationaleDialog = false }
        )
    }
}

@Composable
private fun MicPermissionRationaleDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = "إذن الميكروفون للتسميع الصوتي",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "يستخدم «وحي ترتيل» الميكروفون للاستماع إلى تلاوتك باللغة العربية وكشف الكلمات المخفية تلقائياً دون أي مفاتيح أو إعدادات يدوية.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("لاحقاً") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onAllow,
                        modifier = Modifier.testTag("mic_rationale_allow_button")
                    ) {
                        Text("السماح والبدء")
                    }
                }
            }
        }
    }
}

@Composable
private fun MistakesReportDialog(
    errors: List<RecitationErrorEntity>,
    onStartDrill: (RecitationErrorEntity) -> Unit,
    onResolve: (Int) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تقرير مواضع النسيان والتردد", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }

                if (errors.isEmpty()) {
                    Text(
                        "سجلك خالٍ من الأخطاء ومواضع التوقف حالياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CorrectGreen,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(errors) { err ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "«${err.wordText}» • سورة ${err.surahName} (${err.ayahNumber.toEasternArabicDigits()})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (err.resolved) CorrectGreen else MistakeRed
                                        )
                                        Text(
                                            text = err.errorType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { onStartDrill(err) }) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = "مراجعة الموضع", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        if (!err.resolved) {
                                            IconButton(onClick = { onResolve(err.id) }) {
                                                Icon(Icons.Default.CheckCircle, contentDescription = "تم الإتقان", tint = CorrectGreen)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onClearAll) { Text("مسح السجل") }
                    }
                }
            }
        }
    }
}
