package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.ArabicFuzzyMatcher
import com.example.audio.AudioPlaybackState
import com.example.data.AyahItem
import com.example.data.BookmarkEntity
import com.example.data.PageLoadState
import com.example.data.QuranCatalogData
import com.example.data.QuranContentData
import com.example.data.ReflectionEntity
import com.example.data.Riwayah
import com.example.data.UserPrefs
import com.example.data.toEasternArabicDigits
import com.example.ui.MushafUiState
import com.example.ui.components.AyahNumberBadge
import com.example.ui.components.BismillahHeader
import com.example.ui.components.MushafOrnamentFrame
import com.example.ui.components.SurahHeaderBanner
import com.example.ui.components.TajweedLegendBar
import com.example.ui.components.tajweedColorFor
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.ScheherazadeFont
import com.example.ui.theme.WahyThemeExtras
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun MushafScreen(
    uiState: MushafUiState,
    userPrefs: UserPrefs,
    audioState: AudioPlaybackState,
    bookmarks: List<BookmarkEntity>,
    reflections: List<ReflectionEntity>,
    onToggleFullScreen: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleTajweed: () -> Unit,
    onCycleFontScale: () -> Unit,
    onPageChange: (Int) -> Unit,
    onWordTap: (String) -> Unit,
    onAyahTap: (AyahItem) -> Unit,
    onOpenMindMap: (Int) -> Unit,
    onOpenIndex: () -> Unit,
    onOpenRiwayahPicker: () -> Unit,
    onDismissWordMeaning: () -> Unit,
    onDismissAyahActions: () -> Unit,
    onDismissMindMap: () -> Unit,
    onOpenMutashabihat: (AyahItem) -> Unit,
    onDismissMutashabihat: () -> Unit,
    onOpenMutashabihatDictionary: () -> Unit,
    onDismissMutashabihatDictionary: () -> Unit,
    onOpenTafsir: (AyahItem) -> Unit,
    onOpenTafsirWithBook: (AyahItem, com.example.data.TafsirBook) -> Unit,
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
    onClearToast: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRiwayah = remember(userPrefs.riwayahId) {
        Riwayah.entries.firstOrNull { it.id == userPrefs.riwayahId } ?: Riwayah.HAFS_MADINAH
    }
    val surahInfo = remember(uiState.currentPage) { QuranCatalogData.surahForPage(uiState.currentPage) }
    val juzNum = remember(uiState.currentPage) { QuranCatalogData.juzForPage(uiState.currentPage) }
    val hizbNum = remember(uiState.currentPage) { QuranCatalogData.hizbForPage(uiState.currentPage) }
    val quarterNum = remember(uiState.currentPage) { QuranCatalogData.quarterForPage(uiState.currentPage) }
    val quranFont = if (activeRiwayah.useMaghrebiFont) ScheherazadeFont else AmiriQuranFont

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onVoiceSearchStart()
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
        // Subtle ornamental arabesque banner background in day mode
        if (!userPrefs.darkMode) {
            Image(
                painter = painterResource(id = R.drawable.img_islamic_pattern_banner),
                contentDescription = stringResource(R.string.content_desc_pattern_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .alpha(0.22f)
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Mushaf Header (auto-hides in Full-Screen Reading Mode)
            AnimatedVisibility(
                visible = !uiState.fullScreenReading,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "سورة ${surahInfo.nameArabic}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "الجزء ${juzNum.toEasternArabicDigits()} • الحزب ${hizbNum.toEasternArabicDigits()} • الربع ${quarterNum.toEasternArabicDigits()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onOpenMindMap(surahInfo.number) },
                                    modifier = Modifier.testTag("mushaf_mind_map_button")
                                ) {
                                    Icon(
                                        Icons.Default.AccountTree,
                                        contentDescription = stringResource(R.string.content_desc_mind_map),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = onToggleTajweed,
                                    modifier = Modifier.testTag("mushaf_tajweed_toggle")
                                ) {
                                    Icon(
                                        if (userPrefs.tajweedEnabled) Icons.Filled.ColorLens else Icons.Outlined.ColorLens,
                                        contentDescription = stringResource(R.string.content_desc_tajweed),
                                        tint = if (userPrefs.tajweedEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = onToggleDarkMode,
                                    modifier = Modifier.testTag("mushaf_theme_toggle")
                                ) {
                                    Icon(
                                        if (userPrefs.darkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = stringResource(R.string.content_desc_theme_toggle),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = onOpenIndex,
                                    modifier = Modifier.testTag("mushaf_index_button")
                                ) {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = stringResource(R.string.content_desc_index),
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Compact Riwayah + Font Size + Scholarly Mind Map / Mutashabihat bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = onOpenRiwayahPicker,
                                label = {
                                    Text(
                                        text = activeRiwayah.shortName,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = stringResource(R.string.content_desc_riwayah),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("mushaf_riwayah_chip")
                            )
                            FilterChip(
                                selected = false,
                                onClick = onCycleFontScale,
                                label = {
                                    Text(
                                        text = "الخط ${(userPrefs.fontScale * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.FormatSize,
                                        contentDescription = "تغيير حجم الخط",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("mushaf_font_scale_chip")
                            )
                            FilterChip(
                                selected = false,
                                onClick = { onOpenMindMap(surahInfo.number) },
                                label = {
                                    Text(
                                        text = "الخريطة الذهنية",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AccountTree,
                                        contentDescription = stringResource(R.string.content_desc_mind_map),
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("mushaf_mind_map_chip")
                            )
                            FilterChip(
                                selected = false,
                                onClick = onOpenMutashabihatDictionary,
                                label = {
                                    Text(
                                        text = "قاموس المتشابهات",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.CompareArrows,
                                        contentDescription = "قاموس المتشابهات اللفظية",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("mushaf_mutashabihat_chip")
                            )
                            val lastRead = bookmarks.firstOrNull { it.isLastRead }
                            if (lastRead != null) {
                                FilterChip(
                                    selected = false,
                                    onClick = { onPageChange(lastRead.pageNumber) },
                                    label = {
                                        Text(
                                            text = "فاصل ص ${lastRead.pageNumber.toEasternArabicDigits()}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = stringResource(R.string.content_desc_bookmark),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("mushaf_last_read_chip")
                                )
                            }
                        }
                    }
                }
            }

            // Main Mushaf Page Body
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    when (val state = uiState.pageLoadState) {
                        is PageLoadState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp),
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
                            MushafOrnamentFrame {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "اختر إحدى الصفحات المتوفرة محلياً للقراءة الفورية:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(1 to "الفاتحة", 2 to "البقرة", 42 to "آية الكرسي", 562 to "الملك", 604 to "الإخلاص والناس").forEach { (p, label) ->
                                            FilterChip(
                                                selected = false,
                                                onClick = { onPageChange(p) },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        is PageLoadState.Success -> {
                            val groupedBySurah = state.ayahs.groupBy { it.surahNumber }
                            MushafOrnamentFrame {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Riwayah script reference strip
                                    if (activeRiwayah.useMaghrebiFont) {
                                        Text(
                                            text = "ضبط مغاربي/ليبي • ${activeRiwayah.displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WahyThemeExtras.tajweed.goldText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f))
                                                .padding(vertical = 4.dp, horizontal = 8.dp)
                                        )
                                    }

                                    groupedBySurah.forEach { (sNum, ayahs) ->
                                        val sInfo = QuranCatalogData.surahByNumber(sNum)
                                        val isStartOfSurah = ayahs.firstOrNull()?.ayahNumber == 1
                                        if (isStartOfSurah) {
                                            SurahHeaderBanner(
                                                surahName = sInfo.nameArabic,
                                                revelationType = sInfo.revelationType,
                                                ayahCount = sInfo.ayahCount
                                            )
                                            if (sNum != 1 && sNum != 9) {
                                                BismillahHeader()
                                            }
                                        }

                                        ayahs.forEach { ayah ->
                                            val words = remember(ayah.textUthmani, ayah.tajweedHtml) {
                                                ArabicFuzzyMatcher.buildTajweedWords(ayah.textUthmani, ayah.tajweedHtml)
                                            }
                                            val hasMutashabiha = remember(ayah.surahNumber, ayah.ayahNumber) {
                                                QuranContentData.findMutashabihat(ayah.surahNumber, ayah.ayahNumber).isNotEmpty()
                                            }
                                            val isPlayingThis = audioState.isPlaying &&
                                                audioState.currentSurah == ayah.surahNumber &&
                                                audioState.currentAyah == ayah.ayahNumber

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isPlayingThis) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.01f)
                                                    )
                                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                            ) {
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.Start),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    words.forEach { w ->
                                                        val wordColor = tajweedColorFor(w.tajweedRule, userPrefs.tajweedEnabled)
                                                        Text(
                                                            text = w.text,
                                                            fontFamily = quranFont,
                                                            fontSize = (24 * userPrefs.fontScale).sp,
                                                            lineHeight = (40 * userPrefs.fontScale).sp,
                                                            color = wordColor,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .combinedClickable(
                                                                    onClick = { onWordTap(w.text) },
                                                                    onLongClick = { onAyahTap(ayah) }
                                                                )
                                                                .padding(horizontal = 2.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                    // Ayah rosette badge triggers 7-option Ayah action menu
                                                    Box(
                                                        modifier = Modifier
                                                            .padding(top = 6.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onAyahTap(ayah) }
                                                            .testTag("ayah_badge_${ayah.surahNumber}_${ayah.ayahNumber}")
                                                    ) {
                                                        AyahNumberBadge(number = ayah.ayahNumber)
                                                    }
                                                }

                                                // Subtle scholarly hint line for Mutashabihat or Riwayah difference
                                                if (hasMutashabiha || (activeRiwayah != Riwayah.HAFS_MADINAH && !ayah.riwayahNote.isNullOrBlank())) {
                                                    Row(
                                                        modifier = Modifier.padding(top = 2.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (hasMutashabiha) {
                                                            Text(
                                                                text = "• متشابهات",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = WahyThemeExtras.tajweed.goldText,
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .clickable { onOpenMutashabihat(ayah) }
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        if (activeRiwayah != Riwayah.HAFS_MADINAH && !ayah.riwayahNote.isNullOrBlank()) {
                                                            Text(
                                                                text = ayah.riwayahNote,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(6.dp))
                                    // Centered Mushaf page number footer
                                    Text(
                                        text = "— ${uiState.currentPage.toEasternArabicDigits()} —",
                                        fontFamily = AmiriQuranFont,
                                        fontSize = 18.sp,
                                        color = WahyThemeExtras.tajweed.goldText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Tajweed Color Legend + Page Navigation Bar
                if (!uiState.fullScreenReading) {
                    if (userPrefs.tajweedEnabled) {
                        item { TajweedLegendBar() }
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { if (uiState.currentPage > 1) onPageChange(uiState.currentPage - 1) },
                                    enabled = uiState.currentPage > 1,
                                    modifier = Modifier.testTag("mushaf_prev_page")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "الصفحة السابقة")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "صفحة ${uiState.currentPage.toEasternArabicDigits()} من ٦٠٤",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "اضغط على أي كلمة للمعنى • المس الشاشة للقراءة الخاشعة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { if (uiState.currentPage < 604) onPageChange(uiState.currentPage + 1) },
                                    enabled = uiState.currentPage < 604,
                                    modifier = Modifier.testTag("mushaf_next_page")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "الصفحة التالية")
                                }
                            }
                        }
                    }
                    item {
                        val surahMindMap = remember(surahInfo.number) {
                            QuranContentData.getMindMap(surahInfo.number)
                        }
                        InlineMindMapCard(
                            mindMap = surahMindMap,
                            onOpenFullTree = { onOpenMindMap(surahInfo.number) }
                        )
                    }
                    item {
                        InlineMutashabihatCard(
                            surahNumber = surahInfo.number,
                            onOpenDictionary = onOpenMutashabihatDictionary,
                            onJumpToPage = onPageChange
                        )
                    }
                }
            }

            // Floating Audio Mini-Player Bar
            AnimatedVisibility(visible = audioState.isPlaying || audioState.isBuffering || audioState.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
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
                                Text(
                                    text = audioState.reciterName + if (audioState.remainingRepeats > 1) " • تكرار متبقٍ: ${audioState.remainingRepeats}" else "",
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

    // ==================== DIALOGS & SHEETS ====================
    uiState.selectedWordMeaning?.let { meaning ->
        WordMeaningDialog(meaning = meaning, onDismiss = onDismissWordMeaning)
    }
    uiState.selectedAyahForActions?.let { ayah ->
        AyahActionsDialog(
            ayah = ayah,
            reciterName = QuranCatalogData.reciterById(userPrefs.reciterId).name,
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
    uiState.activeMindMap?.let { mindMap ->
        SurahMindMapDialog(mindMap = mindMap, onDismiss = onDismissMindMap)
    }
    uiState.activeMutashabihat?.let { (ayah, list) ->
        MutashabihatDialog(ayah = ayah, entries = list, onDismiss = onDismissMutashabihat)
    }
    if (uiState.showMutashabihatDictionary) {
        MutashabihatDictionaryDialog(
            currentSurahNumber = surahInfo.number,
            onJumpToPage = onPageChange,
            onDismiss = onDismissMutashabihatDictionary
        )
    }
    uiState.activeTafsirAyah?.let { ayah ->
        TafsirDialog(
            ayah = ayah,
            selectedBookId = userPrefs.selectedTafsirId,
            tafsirText = uiState.activeTafsirText,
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
            onDismiss = onOpenRiwayahPicker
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
