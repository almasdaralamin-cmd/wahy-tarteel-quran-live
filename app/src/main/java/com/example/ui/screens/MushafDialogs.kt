package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.audio.AudioRecitationPlayer
import com.example.data.AyahItem
import com.example.data.BookmarkEntity
import com.example.data.IndexedMutashabihaEntry
import com.example.data.QuranCatalogData
import com.example.data.ReflectionEntity
import com.example.data.Riwayah
import com.example.data.TafsirBook
import com.example.data.TafsirLookupResult
import com.example.data.WordMeaning
import com.example.data.toEasternArabicDigits
import com.example.ui.theme.WahyThemeExtras
import com.example.ui.theme.rememberDigitalKhattFont

/**
 * Single-word meaning dialog.
 * Strictly renders ONLY "لا يوجد معنى موثق" with NO reference name underneath
 * when [WordMeaning.source] is null or blank.
 */
@Composable
fun WordMeaningDialog(
    meaning: WordMeaning,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "معنى الكلمة",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }
                Text(
                    text = meaning.displayWord,
                    fontFamily = mushafFont,
                    fontSize = 30.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    text = meaning.meaning,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("word_meaning_text")
                )
                if (!meaning.source.isNullOrBlank()) {
                    ScholarlyReferenceFooter(referenceSource = meaning.source)
                }
            }
        }
    }
}

@Composable
fun AyahActionsDialog(
    ayah: AyahItem,
    reciterName: String,
    hasMutashabihat: Boolean,
    onDismiss: () -> Unit,
    onMutashabihat: () -> Unit,
    onListen: () -> Unit,
    onRepeatRange: () -> Unit,
    onTafsir: () -> Unit,
    onReflect: () -> Unit,
    onLastRead: () -> Unit,
    onBookmark: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "سورة $surahName • الآية ${ayah.ayahNumber.toEasternArabicDigits()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }
                Text(
                    text = ayah.textUthmani.take(90) + if (ayah.textUthmani.length > 90) "..." else "",
                    fontFamily = mushafFont,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                if (hasMutashabihat) {
                    ActionRowItem(Icons.Default.CompareArrows, "المتشابهات اللفظية للآية", "من فهرس المتشابهات الموثق", onMutashabihat)
                }
                ActionRowItem(Icons.Default.PlayArrow, "الاستماع للآية", "بصوت: $reciterName", onListen)
                ActionRowItem(Icons.Default.Repeat, "تكرار الآية أو نطاق آيات", "للتلقين والحفظ المتقن", onRepeatRange)
                ActionRowItem(Icons.AutoMirrored.Filled.MenuBook, "التفسير المحلي", "التفسير الميسر • المختصر في التفسير", onTafsir)
                ActionRowItem(Icons.Default.EditNote, "تدوين خاطرة تدبرية", "تُحفظ في سجل الخواطر", onReflect)
                ActionRowItem(Icons.Default.Bookmark, "وضع فاصل «آخر قراءة»", "للعودة إليه بضغطة زر", onLastRead)
                ActionRowItem(Icons.Default.BookmarkAdd, "إضافة إلى الفواصل المحفوظة", "صفحة ${ayah.pageNumber.toEasternArabicDigits()}", onBookmark)
                ActionRowItem(Icons.Default.Share, "مشاركة الآية", "نص مشكول أو بطاقة", onShare)
            }
        }
    }
}

@Composable
private fun ActionRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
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
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.labelLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MutashabihatDialog(
    ayah: AyahItem,
    entries: List<IndexedMutashabihaEntry>,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المتشابهات • $surahName (${ayah.ayahNumber.toEasternArabicDigits()})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                if (entries.isEmpty()) {
                    Text(
                        text = "لا توجد مواضع متشابهة مسجلة لهذه الآية في ملفات الفهرس الموثقة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(entries, key = { it.phraseId }) { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            ) {
                                Box(modifier = Modifier.padding(12.dp)) {
                                    IndexedMutashabihaCardBody(entry = entry, onJumpToPage = onJumpToPage)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TafsirDialog(
    ayah: AyahItem,
    selectedBookId: String,
    tafsirResult: TafsirLookupResult?,
    loading: Boolean,
    onSelectBook: (TafsirBook) -> Unit,
    onDismiss: () -> Unit
) {
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 600.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تفسير سورة $surahName (${ayah.ayahNumber.toEasternArabicDigits()})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                // Strictly only the 2 bundled Tafsir databases
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuranCatalogData.tafsirBooks.forEach { book ->
                        FilterChip(
                            selected = book.id == selectedBookId,
                            onClick = { onSelectBook(book) },
                            label = { Text(book.title, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("tafsir_book_chip_${book.id}")
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                when {
                    loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }

                    tafsirResult == null -> {
                        Text(
                            text = "لم يُعثر على تفسير لهذه الآية في قاعدة البيانات المحلية.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text(
                                    text = tafsirResult.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            item {
                                val ayahRangeLabel = if (tafsirResult.fromAyahKey == tafsirResult.toAyahKey) {
                                    "آية ${ayah.ayahNumber.toEasternArabicDigits()}"
                                } else {
                                    "الآيات ${tafsirResult.fromAyahKey} إلى ${tafsirResult.toAyahKey}"
                                }
                                ScholarlyReferenceFooter(
                                    referenceSource = "${tafsirResult.referenceName} • سورة $surahName ($ayahRangeLabel)"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReflectionNoteDialog(
    ayah: AyahItem,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "خاطرة تدبرية • $surahName (${ayah.ayahNumber.toEasternArabicDigits()})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("دوّن تأملك أو فائدتك التدبرية...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reflection_note_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(note) },
                        enabled = note.isNotBlank(),
                        modifier = Modifier.testTag("save_reflection_button")
                    ) { Text("حفظ الخاطرة") }
                }
            }
        }
    }
}

@Composable
fun ShareAyahDialog(
    ayah: AyahItem,
    onShareText: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("معاينة بطاقة المشاركة", style = MaterialTheme.typography.titleMedium)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "﴿${ayah.textUthmani}﴾",
                            fontFamily = mushafFont,
                            fontSize = 22.sp,
                            lineHeight = 36.sp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "سورة $surahName • الآية ${ayah.ayahNumber.toEasternArabicDigits()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onShareText,
                        modifier = Modifier.testTag("confirm_share_ayah_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة النص")
                    }
                }
            }
        }
    }
}

@Composable
fun RepeatRangeDialog(
    ayah: AyahItem,
    onStartLoop: (start: Int, end: Int, count: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val maxAyah = QuranCatalogData.surahByNumber(ayah.surahNumber).ayahCount
    var startAyah by remember { mutableIntStateOf(ayah.ayahNumber) }
    var endAyah by remember { mutableIntStateOf(ayah.ayahNumber) }
    var repeatCount by remember { mutableIntStateOf(3) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("تكرار الآيات للتلقين والحفظ", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("من آية:")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (startAyah > 1) startAyah-- }) { Text("-") }
                        Text(startAyah.toEasternArabicDigits(), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { if (startAyah < maxAyah) startAyah++ }) { Text("+") }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("إلى آية:")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (endAyah > startAyah) endAyah-- }) { Text("-") }
                        Text(endAyah.toEasternArabicDigits(), style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { if (endAyah < maxAyah) endAyah++ }) { Text("+") }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("التكرار:")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            1 to "١",
                            3 to "٣",
                            5 to "٥",
                            AudioRecitationPlayer.CONTINUOUS_REPEAT to "مستمر"
                        ).forEach { (c, lbl) ->
                            FilterChip(
                                selected = repeatCount == c,
                                onClick = { repeatCount = c },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag(if (c == AudioRecitationPlayer.CONTINUOUS_REPEAT) "repeat_chip_continuous" else "repeat_chip_$c")
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Button(onClick = { onStartLoop(startAyah, endAyah.coerceAtLeast(startAyah), repeatCount) }) {
                        Text("بدء التكرار")
                    }
                }
            }
        }
    }
}

@Composable
fun RiwayahPickerDialog(
    activeRiwayah: Riwayah,
    onSelect: (Riwayah) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختيار الرواية المعتمدة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }
                Riwayah.entries.forEach { riwayah ->
                    val selected = riwayah == activeRiwayah
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(riwayah) }
                            .testTag("riwayah_option_${riwayah.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(riwayah.displayName, style = MaterialTheme.typography.labelLarge)
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(riwayah.scriptNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("المرجع: ${riwayah.officialReference}", style = MaterialTheme.typography.labelSmall, color = WahyThemeExtras.tajweed.goldText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IndexAndSearchDialog(
    searchQuery: String,
    searchResults: List<AyahItem>,
    bookmarks: List<BookmarkEntity>,
    reflections: List<ReflectionEntity>,
    onSearchChange: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onSelectSurah: (Int) -> Unit,
    onSelectJuz: (Int) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDeleteBookmark: (Int) -> Unit,
    onDeleteReflection: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("السور ١١٤", "الأجزاء ٣٠", "الفواصل", "الخواطر")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الفهرس والبحث في القرآن", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ابحث في آيات القرآن أو انطق جزءاً منها...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = onVoiceSearch,
                            modifier = Modifier.testTag("index_voice_search_button")
                        ) {
                            Icon(
                                Icons.Default.Mic,
                                contentDescription = stringResource(R.string.content_desc_voice_search),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("index_search_input")
                )

                if (searchQuery.length >= 2) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "نتائج البحث (${searchResults.size.toEasternArabicDigits()}):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (searchResults.isEmpty()) {
                            item {
                                Text(
                                    "لا توجد نتائج مطابقة.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(searchResults) { ayah ->
                                val sName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onJumpToPage(ayah.pageNumber) }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "سورة $sName • آية ${ayah.ayahNumber.toEasternArabicDigits()} • ص ${ayah.pageNumber.toEasternArabicDigits()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WahyThemeExtras.tajweed.goldText
                                        )
                                        Text(ayah.textUthmani, fontFamily = mushafFont, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        tabs.forEachIndexed { idx, title ->
                            Tab(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                text = { Text(title, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (selectedTab) {
                            0 -> items(QuranCatalogData.allSurahs) { surah ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { onSelectSurah(surah.number) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = surah.number.toEasternArabicDigits(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text("سورة ${surah.nameArabic}", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                "${surah.revelationType} • ${surah.ayahCount.toEasternArabicDigits()} آية • جزء ${surah.startJuz.toEasternArabicDigits()}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        "ص ${surah.startPage.toEasternArabicDigits()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WahyThemeExtras.tajweed.goldText
                                    )
                                }
                            }

                            1 -> items((1..30).toList()) { juz ->
                                val startPage = QuranCatalogData.juzStartPages[juz - 1]
                                val sInfo = QuranCatalogData.surahForPage(startPage)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { onSelectJuz(juz) }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("الجزء ${juz.toEasternArabicDigits()} • يبدأ بسورة ${sInfo.nameArabic}", style = MaterialTheme.typography.labelLarge)
                                    Text("ص ${startPage.toEasternArabicDigits()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            2 -> {
                                if (bookmarks.isEmpty()) {
                                    item { Text("لا توجد فواصل محفوظة بعد. اضغط مطولاً على أي آية لحفظ فاصل.", style = MaterialTheme.typography.bodyMedium) }
                                } else {
                                    items(bookmarks) { bm ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable { onJumpToPage(bm.pageNumber) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    (if (bm.isLastRead) "فاصل آخر قراءة • " else "") + "سورة ${bm.surahName} (${bm.ayahNumber.toEasternArabicDigits()})",
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                                Text("صفحة ${bm.pageNumber.toEasternArabicDigits()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف الفاصل", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }

                            3 -> {
                                if (reflections.isEmpty()) {
                                    item { Text("لا توجد خواطر تدبرية مدونة بعد.", style = MaterialTheme.typography.bodyMedium) }
                                } else {
                                    items(reflections) { ref ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Text("سورة ${ref.surahName} • آية ${ref.ayahNumber.toEasternArabicDigits()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                    IconButton(onClick = { onDeleteReflection(ref.id) }) {
                                                        Icon(Icons.Default.Delete, contentDescription = "حذف الخاطرة", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                Text(ref.noteText, style = MaterialTheme.typography.bodyMedium)
                                                Text("«${ref.ayahSnippet}»", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
