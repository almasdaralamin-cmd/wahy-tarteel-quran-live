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
import androidx.compose.material.icons.filled.AccountTree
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.ArabicFuzzyMatcher
import com.example.data.MutashabihaEntry
import com.example.data.QuranCatalogData
import com.example.data.QuranContentData
import com.example.data.SurahMindMap
import com.example.data.toEasternArabicDigits
import com.example.ui.theme.AmiriQuranFont
import com.example.ui.theme.WahyThemeExtras

/**
 * Reusable documented scholarly reference footer displayed cleanly at the bottom
 * of every Mind Map and Mutashabihat card.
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
                contentDescription = "مرجع شرعي موثق",
                tint = WahyThemeExtras.tajweed.goldText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "المرجع الشرعي المعتمد: $referenceSource",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = WahyThemeExtras.tajweed.goldText
            )
        }
    }
}

/**
 * Inline Surah Mind Map card placed right on the Mushaf reading screen
 * with interactive tree preview and documented scholarly reference footer.
 */
@Composable
fun InlineMindMapCard(
    mindMap: SurahMindMap,
    onOpenFullTree: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenFullTree)
            .testTag("inline_mind_map_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "الخريطة الذهنية للسورة",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "الخريطة الذهنية • ${mindMap.surahName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${mindMap.sections.size.toEasternArabicDigits()} محاور موضوعية مرتبة بالآيات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onOpenFullTree,
                    modifier = Modifier.testTag("expand_mind_map_button")
                ) {
                    Text("التشجير الكامل")
                }
            }

            // Main Purpose Highlight
            Text(
                text = mindMap.mainPurpose,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Compact Tree Preview Rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                mindMap.sections.take(3).forEach { sec ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = sec.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = sec.ayahRange,
                            style = MaterialTheme.typography.labelSmall,
                            color = WahyThemeExtras.tajweed.goldText
                        )
                    }
                }
            }

            // Explicit documented scholarly reference below the card content
            ScholarlyReferenceFooter(referenceSource = mindMap.referenceSource)
        }
    }
}

/**
 * Inline Mutashabihat Dictionary card placed right on the Mushaf reading screen
 * highlighting similar verses in the current Surah with rule + scholarly reference footer.
 */
@Composable
fun InlineMutashabihatCard(
    surahNumber: Int,
    onOpenDictionary: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val surahName = QuranCatalogData.surahByNumber(surahNumber).nameArabic
    val surahEntries = remember(surahNumber) {
        QuranContentData.findMutashabihatForSurah(surahNumber)
    }
    val featuredEntry = surahEntries.firstOrNull() ?: QuranContentData.mutashabihatEntries.first()
    val isCurrentSurahMatch = surahEntries.isNotEmpty()

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenDictionary)
            .testTag("inline_mutashabihat_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CompareArrows,
                            contentDescription = "قاموس المتشابهات اللفظية",
                            tint = WahyThemeExtras.tajweed.goldText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "قاموس المتشابهات اللفظية",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isCurrentSurahMatch) {
                                "${surahEntries.size.toEasternArabicDigits()} مواضع مرتبطة بسورة $surahName"
                            } else {
                                "مختارة من قاموس متشابهات القرآن (${QuranContentData.mutashabihatEntries.size.toEasternArabicDigits()} مواضع)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onOpenDictionary,
                    modifier = Modifier.testTag("open_mutashabihat_dictionary_button")
                ) {
                    Text("القاموس")
                }
            }

            MutashabihaEntryBox(
                entry = featuredEntry,
                onJumpToPage = onJumpToPage
            )

            // Explicit documented scholarly reference below the card content
            ScholarlyReferenceFooter(referenceSource = featuredEntry.referenceSource)
        }
    }
}

@Composable
private fun MutashabihaEntryBox(
    entry: MutashabihaEntry,
    onJumpToPage: (Int) -> Unit
) {
    val primarySurahInfo = QuranCatalogData.surahByNumber(entry.primarySurah)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "الموضع الأول: سورة ${primarySurahInfo.nameArabic} • الآية ${entry.primaryAyah.toEasternArabicDigits()}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        entry.similarVerses.forEach { sim ->
            val simStartPage = QuranCatalogData.surahByNumber(sim.surahNumber).startPage
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .clickable { onJumpToPage(simStartPage) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${sim.surahName} • آية ${sim.ayahNumber.toEasternArabicDigits()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = WahyThemeExtras.tajweed.goldText
                    )
                    Text(
                        text = "انتقل ص ${simStartPage.toEasternArabicDigits()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "﴿${sim.ayahText}﴾",
                    fontFamily = AmiriQuranFont,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = sim.highlightDiff,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = "الضابط والتوجيه العلمي: ${entry.ruleExplanation}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Full searchable Mutashabihat Dictionary Dialog accessible directly from the Mushaf screen.
 * Every card pins its documented scholarly reference at the bottom.
 */
@Composable
fun MutashabihatDictionaryDialog(
    currentSurahNumber: Int,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var filterBySurah by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val currentSurahName = QuranCatalogData.surahByNumber(currentSurahNumber).nameArabic

    val filteredEntries = remember(filterBySurah, searchQuery, currentSurahNumber) {
        val base = if (filterBySurah) {
            QuranContentData.findMutashabihatForSurah(currentSurahNumber)
        } else {
            QuranContentData.mutashabihatEntries
        }
        if (searchQuery.isBlank()) {
            base
        } else {
            val normQ = ArabicFuzzyMatcher.normalize(searchQuery)
            base.filter { entry ->
                val pName = ArabicFuzzyMatcher.normalize(QuranCatalogData.surahByNumber(entry.primarySurah).nameArabic)
                val ruleNorm = ArabicFuzzyMatcher.normalize(entry.ruleExplanation)
                val refNorm = ArabicFuzzyMatcher.normalize(entry.referenceSource)
                val versesMatch = entry.similarVerses.any {
                    ArabicFuzzyMatcher.normalize(it.ayahText).contains(normQ) ||
                        ArabicFuzzyMatcher.normalize(it.surahName).contains(normQ)
                }
                pName.contains(normQ) || ruleNorm.contains(normQ) || refNorm.contains(normQ) || versesMatch
            }
        }
    }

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
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث بلفظ الآية أو اسم السورة أو المرجع...") },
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
                        onClick = { filterBySurah = false },
                        label = {
                            Text("كامل القاموس (${QuranContentData.mutashabihatEntries.size.toEasternArabicDigits()})")
                        }
                    )
                    FilterChip(
                        selected = filterBySurah,
                        onClick = { filterBySurah = true },
                        label = {
                            Text("سورة $currentSurahName")
                        }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                if (filteredEntries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "لا توجد مواضع مطابقة للبحث أو لهذه السورة في الفهرس المحلي.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = { filterBySurah = false; searchQuery = "" }) {
                            Text("عرض كامل القاموس")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    MutashabihaEntryBox(
                                        entry = entry,
                                        onJumpToPage = { p ->
                                            onDismiss()
                                            onJumpToPage(p)
                                        }
                                    )
                                    // Explicit documented scholarly reference below EVERY card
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
