package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.IndexedMutashabihaEntry
import com.example.data.QuranCatalogData
import com.example.data.toEasternArabicDigits
import com.example.ui.theme.WahyThemeExtras
import com.example.ui.theme.rememberDigitalKhattFont

/**
 * Reusable documented scholarly reference footer displayed cleanly at the bottom
 * of every verified card (Tafsir / Mutashabihat from bundled official assets).
 */
@Composable
fun ScholarlyReferenceFooter(
    referenceSource: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.8.dp,
                color = WahyThemeExtras.tajweed.ornamentFrame.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = "مرجع موثق",
                tint = WahyThemeExtras.tajweed.goldText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "المرجع: $referenceSource",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = WahyThemeExtras.tajweed.goldText
            )
        }
    }
}

@Composable
fun IndexedMutashabihaCardBody(
    entry: IndexedMutashabihaEntry,
    onJumpToPage: (Int) -> Unit
) {
    val context = LocalContext.current
    val mushafFont = remember(context) { rememberDigitalKhattFont(context) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Source anchor verse with reference name, ayah number, and page number
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "الموضع المصدر: سورة ${entry.sourceSurahName} • آية ${entry.sourceAyah.toEasternArabicDigits()}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "ص ${entry.sourcePage.toEasternArabicDigits()}",
                style = MaterialTheme.typography.labelSmall,
                color = WahyThemeExtras.tajweed.goldText
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onJumpToPage(entry.sourcePage) }
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "﴿${entry.sourceExcerpt}﴾",
                    fontFamily = mushafFont,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تكرر في ${entry.totalSurahs.toEasternArabicDigits()} سورة • ${entry.totalAyahs.toEasternArabicDigits()} آية • ${entry.totalCount.toEasternArabicDigits()} مواضع",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (entry.occurrences.isNotEmpty()) {
            entry.occurrences.forEach { occ ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.7.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .clickable { onJumpToPage(occ.pageNumber) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "سورة ${occ.surahName} • آية ${occ.ayah.toEasternArabicDigits()} • ص ${occ.pageNumber.toEasternArabicDigits()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = WahyThemeExtras.tajweed.goldText
                        )
                        Text(
                            text = "﴿${occ.excerptText}﴾",
                            fontFamily = mushafFont,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        ScholarlyReferenceFooter(
            referenceSource = "${entry.referenceSource} • ${entry.sourceAyahKey} (ص ${entry.sourcePage.toEasternArabicDigits()})"
        )
    }
}

/**
 * Full searchable Mutashabihat Dictionary Dialog backed by the verified bundled index.
 */
@Composable
fun MutashabihatDictionaryDialog(
    currentSurahNumber: Int,
    totalPhraseCount: Int,
    results: List<IndexedMutashabihaEntry>,
    loading: Boolean,
    onSearch: (query: String, surahFilter: Int?) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var filterBySurah by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val currentSurahName = QuranCatalogData.surahByNumber(currentSurahNumber).nameArabic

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
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "قاموس المتشابهات اللفظية الموثّق",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        onSearch(it, if (filterBySurah) currentSurahNumber else null)
                    },
                    placeholder = { Text("ابحث بلفظ العبارة أو اسم السورة أو رقم الآية (مثال: 2:23)...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mutashabihat_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !filterBySurah,
                        onClick = {
                            filterBySurah = false
                            onSearch(searchQuery, null)
                        },
                        label = { Text("كامل الفهرس (${totalPhraseCount.toEasternArabicDigits()})") }
                    )
                    FilterChip(
                        selected = filterBySurah,
                        onClick = {
                            filterBySurah = true
                            onSearch(searchQuery, currentSurahNumber)
                        },
                        label = { Text("سورة $currentSurahName") }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                when {
                    loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.CircularProgressIndicator()
                        }
                    }

                    results.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "لا توجد مواضع مطابقة في ملفات المتشابهات الموثقة.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = {
                                filterBySurah = false
                                searchQuery = ""
                                onSearch("", null)
                            }) {
                                Text("عرض كامل الفهرس")
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(results, key = { it.phraseId }) { entry ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                ) {
                                    Box(modifier = Modifier.padding(14.dp)) {
                                        IndexedMutashabihaCardBody(
                                            entry = entry,
                                            onJumpToPage = { p ->
                                                onDismiss()
                                                onJumpToPage(p)
                                            }
                                        )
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
