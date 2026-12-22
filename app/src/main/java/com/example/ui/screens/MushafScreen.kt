package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRecitationPlayer
import com.example.data.AudioReciter
import com.example.data.AyahItem
import com.example.data.BookmarkEntity
import com.example.data.MushafLine
import com.example.data.MushafLineType
import com.example.data.MushafPageLayout
import com.example.data.MushafWord
import com.example.data.PageLoadState
import com.example.data.QuranCatalogData
import com.example.data.ReflectionEntity
import com.example.data.Riwayah
import com.example.data.TafsirBook
import com.example.data.UserPrefs
import com.example.data.toEasternArabicDigits
import com.example.ui.MushafUiState
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.MistakeRed
import com.example.ui.theme.WahyThemeExtras
import com.example.ui.theme.rememberDigitalKhattFont
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MushafScreen(
    uiState: MushafUiState,
    userPrefs: UserPrefs,
    audioState: AudioPlaybackState,
    bookmarks: List<BookmarkEntity>,
    reflections: List<ReflectionEntity>,
    weakAyahKeys: Set<String> = emptySet(),
    onToggleFullScreen: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleTajweed: () -> Unit,
    onCycleFontScale: () -> Unit,
    onPageChange: (Int) -> Unit,
    onWordTap: (String) -> Unit,
    onAyahTap: (AyahItem) -> Unit,
    onShowOverflowSheet: (Boolean) -> Unit,
    onShowQuickReviewSheet: (Boolean) -> Unit,
    onOpenIndex: () -> Unit,
    onOpenRiwayahPicker: () -> Unit,
    onSelectReciter: (AudioReciter) -> Unit,
    onDismissWordMeaning: () -> Unit,
    onDismissAyahActions: () -> Unit,
    onOpenMutashabihat: (AyahItem) -> Unit,
    onDismissMutashabihat: () -> Unit,
    onOpenMutashabihatDictionary: () -> Unit,
    onDismissMutashabihatDictionary: () -> Unit,
    onSearchMutashabihatDictionary: (String, Int?) -> Unit,
    onOpenTafsir: (AyahItem) -> Unit,
    onOpenTafsirWithBook: (AyahItem, TafsirBook) -> Unit,
    onDismissTafsir: () -> Unit,
    onOpenReflection: (AyahItem) -> Unit,
    onDismissReflection: () -> Unit,
    onSaveReflection: (AyahItem, String) -> Unit,
    onSaveLastRead: (AyahItem) -> Unit,
    onAddBookmark: (AyahItem) -> Unit,
    onDeleteBookmark: (Int) -> Unit,
    onDeleteReflection: (Int) -> Unit,
    onOpenShare: (AyahItem) -> Unit,
    onDismissShare: () -> Unit,
    onShareText: (AyahItem) -> Unit,
    onPlayAyah: (AyahItem, Int, Int, Int) -> Unit,
    onOpenRepeatDialog: (AyahItem) -> Unit,
    onDismissRepeatDialog: () -> Unit,
    onToggleAudioPause: () -> Unit,
    onStopAudio: () -> Unit,
    onSelectRiwayah: (Riwayah) -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onVoiceSearchStart: () -> Unit,
    onStartVoiceAutoJump: () -> Unit,
    onClearToast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }

    val activeRiwayah = remember(userPrefs.riwayahId) {
        Riwayah.entries.firstOrNull { it.id == userPrefs.riwayahId } ?: Riwayah.HAFS_1421
    }
    val surahInfo = remember(uiState.currentPage) { QuranCatalogData.surahForPage(uiState.currentPage) }
    val juzNum = remember(uiState.currentPage) { QuranCatalogData.juzForPage(uiState.currentPage) }
    val hizbNum = remember(uiState.currentPage) { QuranCatalogData.hizbForPage(uiState.currentPage) }
    val quarterNum = remember(uiState.currentPage) { QuranCatalogData.quarterForPage(uiState.currentPage) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onVoiceSearchStart()
    }
    val autoJumpPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceAutoJump()
    }

    var toastVisible by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.statusToast) {
        if (uiState.statusToast != null) {
            toastVisible = true
            delay(2600)
            toastVisible = false
            onClearToast()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onToggleFullScreen() }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Ultra-clean top bar with (⋮) overflow menu button
            AnimatedVisibility(
                visible = !uiState.fullScreenReading,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = "سورة ${surahInfo.nameArabic} • ص ${uiState.currentPage.toEasternArabicDigits()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = "ج ${juzNum.toEasternArabicDigits()} • ح ${hizbNum.toEasternArabicDigits()} • ر ${quarterNum.toEasternArabicDigits()} • ${activeRiwayah.shortName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (uiState.currentPage > 1) onPageChange(uiState.currentPage - 1) },
                                enabled = uiState.currentPage > 1,
                                modifier = Modifier.testTag("mushaf_prev_page")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "الصفحة السابقة",
                                    tint = if (uiState.currentPage > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                            IconButton(
                                onClick = { if (uiState.currentPage < 604) onPageChange(uiState.currentPage + 1) },
                                enabled = uiState.currentPage < 604,
                                modifier = Modifier.testTag("mushaf_next_page")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "الصفحة التالية",
                                    tint = if (uiState.currentPage < 604) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                            IconButton(
                                onClick = { onShowOverflowSheet(true) },
                                modifier = Modifier.testTag("mushaf_overflow_menu_button")
                            ) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "خيارات المصحف والقائمة",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Main 15-line non-scrolling Mushaf page canvas filling the entire remaining height
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                when (val state = uiState.pageLoadState) {
                    is PageLoadState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "جاري تحميل الصفحة ${uiState.currentPage.toEasternArabicDigits()}...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is PageLoadState.Error -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(24.dp)
                            )
                        }
                    }

                    is PageLoadState.Success -> {
                        Exact15LineMushafPage(
                            layout = state.layout,
                            mushafFont = mushafFont,
                            fontScale = userPrefs.fontScale,
                            mutashabihatAyahKeys = uiState.mutashabihatAyahKeys,
                            weakAyahKeys = weakAyahKeys,
                            highlightedAyahKey = uiState.highlightedAyahKey,
                            playingSurah = if (audioState.isPlaying) audioState.currentSurah else -1,
                            playingAyah = if (audioState.isPlaying) audioState.currentAyah else -1,
                            onWordTap = onWordTap,
                            onAyahTap = { surah, ayah ->
                                val item = state.layout.ayahs.firstOrNull {
                                    it.surahNumber == surah && it.ayahNumber == ayah
                                }
                                if (item != null) onAyahTap(item)
                            },
                            onMutashabihaDotTap = { surah, ayah ->
                                val item = state.layout.ayahs.firstOrNull {
                                    it.surahNumber == surah && it.ayahNumber == ayah
                                }
                                if (item != null) onOpenMutashabihat(item)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            // Floating Audio Mini-Player Bar (only visible when audio plays or errors)
            AnimatedVisibility(visible = audioState.isPlaying || audioState.isBuffering || audioState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (audioState.errorMessage != null) {
                                Text(
                                    text = audioState.errorMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                val sName = QuranCatalogData.surahByNumber(audioState.currentSurah).nameArabic
                                Text(
                                    text = if (audioState.isBuffering) "جاري تحميل التلاوة..." else "سورة $sName • آية ${audioState.currentAyah.toEasternArabicDigits()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val repeatLabel = when {
                                    audioState.remainingRepeats == AudioRecitationPlayer.CONTINUOUS_REPEAT -> " • تكرار مستمر"
                                    audioState.remainingRepeats > 1 -> " • تكرار متبقٍ: ${audioState.remainingRepeats.toEasternArabicDigits()}"
                                    else -> ""
                                }
                                Text(
                                    text = audioState.reciterName + repeatLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = onToggleAudioPause) {
                                Icon(
                                    if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) stringResource(R.string.content_desc_pause_audio) else stringResource(R.string.content_desc_play_audio),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            IconButton(onClick = onStopAudio) {
                                Icon(
                                    Icons.Default.Stop,
                                    contentDescription = stringResource(R.string.content_desc_stop_audio),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Transient Toast Feedback Banner
        AnimatedVisibility(
            visible = toastVisible && uiState.statusToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = uiState.statusToast.orEmpty(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }

    // ==================== OVERFLOW MENU BOTTOM SHEET (⋮) ====================
    if (uiState.showOverflowSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val lastRead = bookmarks.firstOrNull { it.isLastRead }
        val activeReciter = QuranCatalogData.reciterById(userPrefs.reciterId)

        ModalBottomSheet(
            onDismissRequest = { onShowOverflowSheet(false) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "خيارات المصحف • صفحة ${uiState.currentPage.toEasternArabicDigits()} من ٦٠٤",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Quick Visual Review Pages (1, 2, 4, 50, 562, 604)
                OverflowActionRow(
                    icon = Icons.Default.GridView,
                    title = "المراجعة السريعة لتخطيط ١٤٢١هـ",
                    subtitle = "الصفحات: ١، ٢، ٤، ٥٠، ٥٦٢، ٦٠٤",
                    tag = "overflow_quick_review_button",
                    onClick = { onShowQuickReviewSheet(true) }
                )

                // Mutashabihat Dictionary (from verified bundled index)
                OverflowActionRow(
                    icon = Icons.Default.CompareArrows,
                    title = "قاموس المتشابهات اللفظية",
                    subtitle = "${uiState.mutashabihatTotalCount.toEasternArabicDigits()} موضعاً موثقاً من ملفات الفهرس المرفقة",
                    tag = "overflow_mutashabihat_button",
                    onClick = onOpenMutashabihatDictionary
                )

                // Voice Auto-Jump by reciting 3+ words from any surah
                OverflowActionRow(
                    icon = Icons.Default.Mic,
                    title = "انتقال صوتي بالآية",
                    subtitle = "انطق ٣ كلمات من أي سورة للانتقال وتظليل الآية فوراً",
                    tag = "overflow_auto_jump_button",
                    onClick = { autoJumpPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )

                // Index & Search
                OverflowActionRow(
                    icon = Icons.Default.Search,
                    title = "الفهرس والبحث في القرآن",
                    subtitle = "١١٤ سورة • ٣٠ جزءاً • الفواصل والخواطر",
                    tag = "overflow_index_button",
                    onClick = onOpenIndex
                )

                // Riwayah Picker
                OverflowActionRow(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    title = "الرواية المعتمدة: ${activeRiwayah.shortName}",
                    subtitle = "حفص ١٤٢١هـ أو قالون عن نافع فقط",
                    tag = "overflow_riwayah_button",
                    onClick = onOpenRiwayahPicker
                )

                // Last Read jump if present
                if (lastRead != null) {
                    OverflowActionRow(
                        icon = Icons.Default.Bookmark,
                        title = "العودة لفاصل آخر قراءة",
                        subtitle = "سورة ${lastRead.surahName} • ص ${lastRead.pageNumber.toEasternArabicDigits()}",
                        tag = "overflow_last_read_button",
                        onClick = { onPageChange(lastRead.pageNumber) }
                    )
                }

                // Reciter selector (ONLY Husary, Minshawi, Dukali)
                Text(
                    text = "القارئ (${activeReciter.name})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuranCatalogData.allReciters.forEach { reciter ->
                        FilterChip(
                            selected = reciter.id == userPrefs.reciterId,
                            onClick = { onSelectReciter(reciter) },
                            leadingIcon = {
                                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(reciter.name, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("reciter_chip_${reciter.id}")
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Theme & Font Scale Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (userPrefs.darkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("الوضع الليلي", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = userPrefs.darkMode,
                        onCheckedChange = { onToggleDarkMode() },
                        modifier = Modifier.testTag("overflow_dark_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.ColorLens, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("تمييز خفيف لعلامات التجويد", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = userPrefs.tajweedEnabled,
                        onCheckedChange = { onToggleTajweed() },
                        modifier = Modifier.testTag("overflow_tajweed_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.FormatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("حجم خط الصفحة", style = MaterialTheme.typography.bodyMedium)
                    }
                    FilterChip(
                        selected = false,
                        onClick = onCycleFontScale,
                        label = { Text("${(userPrefs.fontScale * 100).toInt()}٪") },
                        modifier = Modifier.testTag("overflow_font_scale_chip")
                    )
                }
            }
        }
    }

    // ==================== QUICK VISUAL REVIEW SHEET (1, 2, 4, 50, 562, 604) ====================
    if (uiState.showQuickReviewSheet) {
        val reviewSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onShowQuickReviewSheet(false) },
            sheetState = reviewSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "المراجعة البصرية السريعة لتخطيط ١٤٢١هـ (١٥ سطراً)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "اختر إحدى الصفحات المرجعية للتحقق من السطر المركزي وإطار اسم السورة والبسملة وتوزيع الكلمات:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val descriptions = mapOf(
                        1 to "الفاتحة",
                        2 to "أول البقرة",
                        4 to "١٥ سطراً كاملاً",
                        50 to "آل عمران",
                        562 to "الملك",
                        604 to "الإخلاص والناس"
                    )
                    QuranCatalogData.quickReviewPages.forEach { pg ->
                        FilterChip(
                            selected = uiState.currentPage == pg,
                            onClick = {
                                onShowQuickReviewSheet(false)
                                onPageChange(pg)
                            },
                            label = {
                                Text("ص ${pg.toEasternArabicDigits()} — ${descriptions[pg].orEmpty()}")
                            },
                            modifier = Modifier.testTag("quick_review_page_$pg")
                        )
                    }
                }
            }
        }
    }

    // ==================== DIALOGS & SHEETS ====================
    uiState.selectedWordMeaning?.let { meaning ->
        WordMeaningDialog(meaning = meaning, onDismiss = onDismissWordMeaning)
    }
    uiState.selectedAyahForActions?.let { ayah ->
        AyahActionsDialog(
            ayah = ayah,
            reciterName = QuranCatalogData.reciterById(userPrefs.reciterId).name,
            hasMutashabihat = uiState.mutashabihatAyahKeys.contains("${ayah.surahNumber}:${ayah.ayahNumber}"),
            onDismiss = onDismissAyahActions,
            onMutashabihat = { onOpenMutashabihat(ayah) },
            onListen = { onPlayAyah(ayah, ayah.ayahNumber, ayah.ayahNumber, 1) },
            onRepeatRange = { onOpenRepeatDialog(ayah) },
            onTafsir = { onOpenTafsir(ayah) },
            onReflect = { onOpenReflection(ayah) },
            onLastRead = { onSaveLastRead(ayah) },
            onBookmark = { onAddBookmark(ayah) },
            onShare = { onOpenShare(ayah) }
        )
    }
    uiState.activeMutashabihat?.let { (ayah, list) ->
        MutashabihatDialog(
            ayah = ayah,
            entries = list,
            onJumpToPage = { p ->
                onDismissMutashabihat()
                onPageChange(p)
            },
            onDismiss = onDismissMutashabihat
        )
    }
    if (uiState.showMutashabihatDictionary) {
        MutashabihatDictionaryDialog(
            currentSurahNumber = surahInfo.number,
            totalPhraseCount = uiState.mutashabihatTotalCount,
            results = uiState.mutashabihatDictResults,
            loading = uiState.mutashabihatDictLoading,
            onSearch = onSearchMutashabihatDictionary,
            onJumpToPage = onPageChange,
            onDismiss = onDismissMutashabihatDictionary
        )
    }
    uiState.activeTafsirAyah?.let { ayah ->
        TafsirDialog(
            ayah = ayah,
            selectedBookId = userPrefs.selectedTafsirId,
            tafsirResult = uiState.activeTafsirResult,
            loading = uiState.activeTafsirLoading,
            onSelectBook = { book -> onOpenTafsirWithBook(ayah, book) },
            onDismiss = onDismissTafsir
        )
    }
    uiState.activeReflectionAyah?.let { ayah ->
        ReflectionNoteDialog(
            ayah = ayah,
            onSave = { text -> onSaveReflection(ayah, text) },
            onDismiss = onDismissReflection
        )
    }
    uiState.activeShareAyah?.let { ayah ->
        ShareAyahDialog(
            ayah = ayah,
            onShareText = { onShareText(ayah) },
            onDismiss = onDismissShare
        )
    }
    uiState.showRepeatRangeDialog?.let { ayah ->
        RepeatRangeDialog(
            ayah = ayah,
            onStartLoop = { start, end, count -> onPlayAyah(ayah, start, end, count) },
            onDismiss = onDismissRepeatDialog
        )
    }
    if (uiState.showRiwayahSheet) {
        RiwayahPickerDialog(
            activeRiwayah = activeRiwayah,
            onSelect = onSelectRiwayah,
            onDismiss = { onOpenRiwayahPicker() }
        )
    }
    if (uiState.showIndexSheet) {
        IndexAndSearchDialog(
            searchQuery = uiState.searchQuery,
            searchResults = uiState.searchResults,
            bookmarks = bookmarks,
            reflections = reflections,
            onSearchChange = onSearchQueryChange,
            onVoiceSearch = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onSelectSurah = onSelectSurah,
            onSelectJuz = onSelectJuz,
            onJumpToPage = { page ->
                onPageChange(page)
                onOpenIndex()
            },
            onDeleteBookmark = onDeleteBookmark,
            onDeleteReflection = onDeleteReflection,
            onDismiss = onOpenIndex
        )
    }
}

/**
 * Exact non-scrolling 15-line Madinah Mushaf (1421 AH) page renderer.
 * Every slot uses Modifier.weight(1f) so all 15 lines fill the entire screen height evenly
 * without vertical scrolling.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Exact15LineMushafPage(
    layout: MushafPageLayout,
    mushafFont: FontFamily,
    fontScale: Float,
    mutashabihatAyahKeys: Set<String>,
    weakAyahKeys: Set<String>,
    highlightedAyahKey: String?,
    playingSurah: Int,
    playingAyah: Int,
    onWordTap: (String) -> Unit,
    onAyahTap: (surah: Int, ayah: Int) -> Unit,
    onMutashabihaDotTap: (surah: Int, ayah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val frameColor = WahyThemeExtras.tajweed.ornamentFrame
    val goldText = WahyThemeExtras.tajweed.goldText
    val pageBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(pageBg)
    ) {
        // Ornamental double border frame
        Canvas(modifier = Modifier.matchParentSize()) {
            val outer = 1.6.dp.toPx()
            val inner = 0.8.dp.toPx()
            val pad = 4.dp.toPx()
            drawRoundRect(
                color = frameColor.copy(alpha = 0.78f),
                topLeft = Offset(outer / 2, outer / 2),
                size = Size(size.width - outer, size.height - outer),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = outer)
            )
            drawRoundRect(
                color = frameColor.copy(alpha = 0.42f),
                topLeft = Offset(pad, pad),
                size = Size(size.width - pad * 2, size.height - pad * 2),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = inner)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val totalRows = 15
            val rowHeightDp = maxHeight / totalRows
            val contentWidthDp = maxWidth
            val baseFontSp = (rowHeightDp.value * 0.56f).coerceIn(15f, 24f)

            // Pages 1 & 2 have 8 lines in the bundled 1421 AH layout; pad symmetrically to preserve 15 equal rows
            val lineCount = layout.lines.size.coerceAtMost(totalRows)
            val topPadRows = if (lineCount < totalRows) (totalRows - lineCount) / 2 else 0
            val bottomPadRows = (totalRows - lineCount - topPadRows).coerceAtLeast(0)

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(topPadRows) {
                    Spacer(modifier = Modifier.weight(1f).fillMaxWidth())
                }

                layout.lines.take(totalRows).forEach { line ->
                    when (line.lineType) {
                        MushafLineType.SURAH_NAME -> {
                            MushafSurahNameRow(
                                surahNumber = line.surahNumber ?: 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("mushaf_line_${layout.pageNumber}_${line.lineNumber}")
                            )
                        }

                        MushafLineType.BASMALLAH -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("mushaf_line_${layout.pageNumber}_${line.lineNumber}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                    fontFamily = mushafFont,
                                    fontSize = (baseFontSp * 0.96f).sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        MushafLineType.AYAH -> {
                            MushafAyahLineRow(
                                line = line,
                                mushafFont = mushafFont,
                                baseFontSp = baseFontSp,
                                fontScale = fontScale,
                                availableWidthDp = contentWidthDp.value,
                                mutashabihatAyahKeys = mutashabihatAyahKeys,
                                weakAyahKeys = weakAyahKeys,
                                highlightedAyahKey = highlightedAyahKey,
                                playingSurah = playingSurah,
                                playingAyah = playingAyah,
                                goldColor = goldText,
                                onWordTap = onWordTap,
                                onAyahTap = onAyahTap,
                                onMutashabihaDotTap = onMutashabihaDotTap,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .testTag("mushaf_line_${layout.pageNumber}_${line.lineNumber}")
                            )
                        }
                    }
                }

                repeat(bottomPadRows) {
                    Spacer(modifier = Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun MushafSurahNameRow(
    surahNumber: Int,
    modifier: Modifier = Modifier
) {
    val sInfo = remember(surahNumber) { QuranCatalogData.surahByNumber(surahNumber) }
    val frameColor = WahyThemeExtras.tajweed.ornamentFrame
    val goldText = WahyThemeExtras.tajweed.goldText

    Box(
        modifier = modifier.padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f))
                .border(1.2.dp, frameColor.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = sInfo.revelationType,
                style = MaterialTheme.typography.labelSmall,
                color = goldText,
                maxLines = 1
            )
            Text(
                text = "سُورَةُ ${sInfo.nameArabic}",
                fontFamily = AmiriFont,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = "${sInfo.ayahCount.toEasternArabicDigits()} آية",
                style = MaterialTheme.typography.labelSmall,
                color = goldText,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MushafAyahLineRow(
    line: MushafLine,
    mushafFont: FontFamily,
    baseFontSp: Float,
    fontScale: Float,
    availableWidthDp: Float,
    mutashabihatAyahKeys: Set<String>,
    weakAyahKeys: Set<String>,
    highlightedAyahKey: String?,
    playingSurah: Int,
    playingAyah: Int,
    goldColor: androidx.compose.ui.graphics.Color,
    onWordTap: (String) -> Unit,
    onAyahTap: (surah: Int, ayah: Int) -> Unit,
    onMutashabihaDotTap: (surah: Int, ayah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Estimate non-diacritic glyph count so long lines scale neatly onto a single row without wrapping
    val approxChars = remember(line.words) {
        val stripping = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06EC\\u0640]")
        line.words.sumOf { it.text.replace(stripping, "").length.coerceAtLeast(1) } +
            (line.words.size - 1).coerceAtLeast(0)
    }
    val widthConstrainedSp = (availableWidthDp / (approxChars.coerceAtLeast(1) * 0.56f))
        .coerceIn(11.5f, 25f)
    val lineFontSp = minOf(baseFontSp * fontScale, widthConstrainedSp).coerceIn(11.5f, 25f)

    Row(
        modifier = modifier,
        horizontalArrangement = if (line.isCentered) {
            Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        } else {
            Arrangement.SpaceBetween
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        line.words.forEach { word ->
            val ayahKey = "${word.surah}:${word.ayah}"
            MushafLineWordToken(
                word = word,
                mushafFont = mushafFont,
                fontSizeSp = lineFontSp,
                hasMutashabihat = word.isAyahMarker && mutashabihatAyahKeys.contains(ayahKey),
                isWeakAyah = weakAyahKeys.contains(ayahKey),
                isHighlighted = highlightedAyahKey == ayahKey,
                isPlaying = playingSurah == word.surah && playingAyah == word.ayah,
                goldColor = goldColor,
                onWordTap = { onWordTap(word.text) },
                onAyahTap = { onAyahTap(word.surah, word.ayah) },
                onMutashabihaDotTap = { onMutashabihaDotTap(word.surah, word.ayah) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MushafLineWordToken(
    word: MushafWord,
    mushafFont: FontFamily,
    fontSizeSp: Float,
    hasMutashabihat: Boolean,
    isWeakAyah: Boolean,
    isHighlighted: Boolean,
    isPlaying: Boolean,
    goldColor: androidx.compose.ui.graphics.Color,
    onWordTap: () -> Unit,
    onAyahTap: () -> Unit,
    onMutashabihaDotTap: () -> Unit
) {
    if (word.isAyahMarker) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = { if (hasMutashabihat) onMutashabihaDotTap() else onAyahTap() })
                .testTag("ayah_marker_${word.surah}_${word.ayah}")
        ) {
            Text(
                text = word.text,
                fontFamily = mushafFont,
                fontSize = (fontSizeSp * 0.92f).sp,
                color = goldColor,
                maxLines = 1,
                softWrap = false
            )
            // Small subtle dot next to the ayah number ONLY when ayah exists in phrases/phrase_verses index
            if (hasMutashabihat) {
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(goldColor)
                        .testTag("mutashabiha_dot_${word.surah}_${word.ayah}")
                )
            }
        }
    } else {
        val wordBg = when {
            isPlaying -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            isHighlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
            isWeakAyah -> MistakeRed.copy(alpha = 0.11f)
            else -> androidx.compose.ui.graphics.Color.Transparent
        }
        Text(
            text = word.text,
            fontFamily = mushafFont,
            fontSize = fontSizeSp.sp,
            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(wordBg)
                .combinedClickable(
                    onClick = onWordTap,
                    onLongClick = onAyahTap
                )
        )
    }
}

@Composable
private fun OverflowActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
