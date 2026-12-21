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
import androidx.compose.material.icons.filled.AccountTree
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AyahItem
import com.example.data.BookmarkEntity
import com.example.data.MutashabihaEntry
import com.example.data.QuranCatalogData
import com.example.data.ReflectionEntity
import com.example.data.Riwayah
import com.example.data.SurahMindMap
import com.example.data.TafsirBook
import com.example.data.WordMeaning
import com.example.data.toEasternArabicDigits
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.WahyThemeExtras

@Composable
fun WordMeaningDialog(
    meaning: WordMeaning,
    onDismiss: () -> Unit
) {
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
                        text = "معنى الكلمة (غريب القرآن)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }
                Text(
                    text = meaning.displayWord,
                    fontFamily = AmiriQuranFont,
                    fontSize = 30.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    text = meaning.meaning,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "المرجع: ${meaning.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = WahyThemeExtras.tajweed.goldText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AyahActionsDialog(
    ayah: AyahItem,
    reciterName: String,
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
                    fontFamily = AmiriQuranFont,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                ActionRowItem(Icons.Default.CompareArrows, "المتشابهات اللفظية للآية", "موثقة بالمرجع الشرعي", onMutashabihat)
                ActionRowItem(Icons.Default.PlayArrow, "الاستماع للآية", "بصوت: $reciterName", onListen)
                ActionRowItem(Icons.Default.Repeat, "تكرار الآية أو نطاق آيات", "للتلقين والحفظ المتقن", onRepeatRange)
                ActionRowItem(Icons.AutoMirrored.Filled.MenuBook, "التفسير الفوري", "من التفاسير المحلية المعتمدة", onTafsir)
                ActionRowItem(Icons.Default.EditNote, "تدوين خاطرة تدبرية", "تُحفظ في سجل الخواطر", onReflect)
                ActionRowItem(Icons.Default.Bookmark, "وضع فاصل «آخر قراءة»", "للعودة إليه بضغطة زر", onLastRead)
                ActionRowItem(Icons.Default.BookmarkAdd, "إضافة إلى الفواصل المحفوظة", "صفحة ${ayah.pageNumber.toEasternArabicDigits()}", onBookmark)
                ActionRowItem(Icons.Default.Share, "مشاركة الآية", "نص مشكول أو بطاقة مصورة", onShare)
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
fun SurahMindMapDialog(
    mindMap: SurahMindMap,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "الخريطة الذهنية • ${mindMap.surahName}",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "المقصد العام للسورة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = mindMap.mainPurpose,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    mindMap.revelationReason?.let { reason ->
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "سبب النزول ومناسبة السورة",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WahyThemeExtras.tajweed.goldText
                                    )
                                    Text(text = reason, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "تشجير المحاور الموضوعية للسورة",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(mindMap.sections) { sec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(54.dp)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = sec.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = sec.ayahRange,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WahyThemeExtras.tajweed.goldText
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = sec.summary,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ScholarlyReferenceFooter(referenceSource = mindMap.referenceSource)
                    }
                }
            }
        }
    }
}

@Composable
fun MutashabihatDialog(
    ayah: AyahItem,
    entries: List<MutashabihaEntry>,
    onDismiss: () -> Unit
) {
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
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
                        text = "المتشابهات اللفظية • $surahName (${ayah.ayahNumber.toEasternArabicDigits()})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                if (entries.isEmpty()) {
                    Text(
                        text = "لا توجد مواضع متشابهة مسجلة بكثرة التباس لهذه الآية في الفهرس المختصر.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(entries) { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    entry.similarVerses.forEach { sim ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = "${sim.surahName} • الآية ${sim.ayahNumber.toEasternArabicDigits()}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = WahyThemeExtras.tajweed.goldText
                                            )
                                            Text(
                                                text = "﴿${sim.ayahText}﴾",
                                                fontFamily = AmiriQuranFont,
                                                fontSize = 19.sp
                                            )
                                            Text(
                                                text = sim.highlightDiff,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "الضابط والتوجيه العلمي:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = entry.ruleExplanation,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    ScholarlyReferenceFooter(referenceSource = entry.referenceSource)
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
    tafsirText: String,
    loading: Boolean,
    onSelectBook: (TafsirBook) -> Unit,
    onDismiss: () -> Unit
) {
    val surahName = QuranCatalogData.surahByNumber(ayah.surahNumber).nameArabic
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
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
                        text = "تفسير $surahName (${ayah.ayahNumber.toEasternArabicDigits()})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    QuranCatalogData.tafsirBooks.forEach { book ->
                        FilterChip(
                            selected = book.id == selectedBookId,
                            onClick = { onSelectBook(book) },
                            label = { Text(book.title.substringBefore(" ("), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                if (loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        item {
                            Text(
                                text = tafsirText,
                                style = MaterialTheme.typography.bodyLarge
                            )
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
                // Styled Quran share card preview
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
                            fontFamily = AmiriQuranFont,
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
                    Text("عدد التكرار:")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 3, 5, 10).forEach { c ->
                            FilterChip(
                                selected = repeatCount == c,
                                onClick = { repeatCount = c },
                                label = { Text("${c.toEasternArabicDigits()}x") }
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
                .heightIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختيار الرواية وطبعة المصحف", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Riwayah.entries) { riwayah ->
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
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(riwayah.displayName, style = MaterialTheme.typography.labelLarge)
                                    if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
                    Text("الفهرس والبحث الصوتي والنصي", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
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
                                    "لا توجد نتائج مطابقة في الصفحات المحملة محلياً.",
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
                                        Text(ayah.textUthmani, fontFamily = AmiriQuranFont, fontSize = 18.sp)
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
                                    item { Text("لا توجد فواصل محفوظة بعد. اختر أي آية لحفظ فاصل القراءة.", style = MaterialTheme.typography.bodyMedium) }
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
