package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QuranCatalogData
import com.example.data.Riwayah
import com.example.data.toEasternArabicDigits
import com.example.ui.LibraryUiState
import com.example.ui.components.NativePdfReaderScreen
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.WahyThemeExtras

private data class LocalResourceCardItem(
    val id: String,
    val title: String,
    val description: String
)

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    totalMutashabihatPhrases: Int,
    onOpenExternalBook: (url: String, title: String) -> Unit,
    onOpenPdf: (Uri, String) -> Unit,
    onClosePdf: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.activePdfUri != null) {
        BackHandler { onClosePdf() }
        NativePdfReaderScreen(
            uri = uiState.activePdfUri,
            title = uiState.activePdfTitle ?: "قارئ الكتب",
            onClose = onClosePdf,
            modifier = modifier
        )
        return
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onOpenPdf(uri, "كتاب محلي")
        }
    }

    val localResources = remember(totalMutashabihatPhrases) {
        listOf(
            LocalResourceCardItem(
                id = "layout_1421",
                title = "تخطيط مصحف المدينة النبوية ١٤٢١هـ",
                description = "تخطيط كامل من ١٥ سطراً للصفحات (١–٦٠٤) مع تحديد السطر المركزي وإطار اسم السورة والبسملة."
            ),
            LocalResourceCardItem(
                id = "uthmani_text",
                title = "نص الرسم العثماني الموثق",
                description = "كلمات القرآن الكريم كاملة بالرسم العثماني دون أي تعديل أو جلب خارجي."
            ),
            LocalResourceCardItem(
                id = "mushaf_font",
                title = "خط مصحف المدينة المعتمد",
                description = "خط قرآني مخصص مطابق لتوزيع الأسطر والكلمات في الطبعة النبوية."
            ),
            LocalResourceCardItem(
                id = "tafsir_muyassar",
                title = "التفسير الميسر",
                description = "مرجع محلي موثق كامل ومتاح للقراءة دون إنترنت."
            ),
            LocalResourceCardItem(
                id = "tafsir_mukhtasar",
                title = "المختصر في تفسير القرآن الكريم",
                description = "مرجع محلي موثق كامل ومتاح للقراءة دون إنترنت."
            ),
            LocalResourceCardItem(
                id = "mutashabihat_index",
                title = "فهرس المتشابهات اللفظية",
                description = "يضم ${totalMutashabihatPhrases.toEasternArabicDigits()} عبارة متشابهة مربوطة بمواضعها الرسمية وأرقام الصفحات والآيات."
            ),
            LocalResourceCardItem(
                id = "mutashabihat_map",
                title = "دليل ربط الآيات بالمتشابهات",
                description = "يربط الآيات بمواضعها المتشابهة الموثقة فقط دون أي إضافات غير مسندة."
            )
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("المصادر المحلية", "القراء والتفاسير", "مراجع خارجية")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Editorial Library Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_library_header),
                    contentDescription = stringResource(R.string.content_desc_library_header),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x33000000), Color(0xCC121514))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "المكتبة المحلية والمصادر الموثقة",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFFAF6EE)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Storage,
                            contentDescription = null,
                            tint = Color(0xFFD7B66E),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "سبعة مصادر رسمية مدمجة تعمل دون إنترنت",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD7B66E)
                        )
                    }
                }
            }
        }

        if (uiState.libraryMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.libraryMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearMessage) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(title, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("library_tab_$idx")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Text(
                        text = "الروايات المعتمدة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(Riwayah.entries) { riwayah ->
                    InfoStatusCard(
                        title = riwayah.displayName,
                        subtitle = "${riwayah.scriptNote}\n${riwayah.officialReference}",
                        badge = "مفعّلة"
                    )
                }
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "المصادر الرسمية المدمجة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(localResources, key = { it.id }) { resource ->
                    InfoStatusCard(
                        title = resource.title,
                        subtitle = resource.description,
                        badge = "محلي"
                    )
                }
            }

            1 -> {
                item {
                    Text(
                        text = "القراء المعتمدون فقط (حفص + قالون)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(QuranCatalogData.allReciters, key = { it.id }) { reciter ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(reciter.name, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = "${reciter.riwayahLabel} • ${reciter.style}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WahyThemeExtras.tajweed.goldText
                                )
                                if (!reciter.note.isNullOrBlank()) {
                                    Text(
                                        text = reciter.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "التفاسير الموثقة المدمجة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(QuranCatalogData.tafsirBooks, key = { it.id }) { book ->
                    InfoStatusCard(
                        title = book.title,
                        subtitle = "${book.author}\n${book.description}",
                        badge = "مدمج"
                    )
                }
            }

            2 -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "تُفتح جميع الروابط الخارجية الموثقة عبر متصفح الجهاز الآمن فقط دون عرضها داخل التطبيق.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onOpenExternalBook("https://shamela.ws/", "المكتبة الشاملة") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("library_open_shamela_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح الشاملة")
                        }
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("library_open_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح كتاب محلي")
                        }
                    }
                }

                item {
                    Text(
                        text = "مراجع علوم القرآن والمتشابهات",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(QuranCatalogData.shamelaBooks, key = { it.id }) { book ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .clickable { onOpenExternalBook(book.externalHttpsUrl, book.title) }
                            .testTag("library_book_${book.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = WahyThemeExtras.tajweed.goldText
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(book.title, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "${book.author} • ${book.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    book.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "فتح في المتصفح الخارجي",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoStatusCard(
    title: String,
    subtitle: String,
    badge: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = badge,
                tint = CorrectGreen,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = CorrectGreen
            )
        }
    }
}
