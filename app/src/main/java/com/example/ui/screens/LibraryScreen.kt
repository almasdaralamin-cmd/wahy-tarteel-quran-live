package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.DownloadedItemEntity
import com.example.data.QuranCatalogData
import com.example.data.Riwayah
import com.example.data.toEasternArabicDigits
import com.example.ui.LibraryUiState
import com.example.ui.components.NativePdfReaderScreen
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.WahyThemeExtras

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    downloadedItems: List<DownloadedItemEntity>,
    onDownloadItem: (key: String, category: String, title: String, sizeMb: Int) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenShamela: (url: String, title: String) -> Unit,
    onCloseShamela: () -> Unit,
    onOpenPdf: (Uri, String) -> Unit,
    onClosePdf: () -> Unit,
    onClearMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Handle secondary full-screen views (Built-in Shamela WebView or PDF Reader)
    if (uiState.activePdfUri != null) {
        BackHandler { onClosePdf() }
        NativePdfReaderScreen(
            uri = uiState.activePdfUri,
            title = uiState.activePdfTitle ?: "قارئ PDF",
            onClose = onClosePdf,
            modifier = modifier
        )
        return
    }

    if (uiState.activeWebUrl != null) {
        BackHandler { onCloseShamela() }
        ShamelaWebBrowserView(
            url = uiState.activeWebUrl,
            title = uiState.activeWebTitle ?: "المكتبة الشاملة",
            onClose = onCloseShamela,
            modifier = modifier
        )
        return
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onOpenPdf(uri, "كتاب PDF محلي")
        }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("المصاحف والتلاوات", "التفاسير المحلية", "الشاملة وPDF")
    val totalUsedMb = downloadedItems.sumOf { it.sizeMb }
    val downloadedMap = remember(downloadedItems) { downloadedItems.associateBy { it.itemKey } }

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
                        text = "المكتبة القرآنية والشرعية الشاملة",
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
                            text = "المساحة المستخدمة دون إنترنت: ${totalUsedMb.toEasternArabicDigits()} ميجابايت",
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
                        Text(uiState.libraryMessage, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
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
                        text = { Text(title, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        when (selectedTab) {
            // Tab 0: Mushaf Editions (604 pages) & Audio Reciters
            0 -> {
                item {
                    Text(
                        "طبعات المصاحف الكاملة (٦٠٤ صفحات دون إنترنت)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(Riwayah.entries) { riwayah ->
                    val key = "mushaf_${riwayah.id}"
                    val sizeMb = if (riwayah.useMaghrebiFont) 68 else 54
                    DownloadRowCard(
                        title = riwayah.displayName,
                        subtitle = riwayah.officialReference,
                        sizeMb = sizeMb,
                        itemKey = key,
                        isDownloaded = downloadedMap.containsKey(key),
                        downloadingProgress = uiState.downloadingKeys[key],
                        onDownload = { onDownloadItem(key, "mushaf", riwayah.shortName, sizeMb) },
                        onDelete = { onDeleteDownload(key) }
                    )
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "التلاوات الصوتية الكاملة (EveryAyah)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(QuranCatalogData.allReciters) { reciter ->
                    val key = "audio_${reciter.id}"
                    val sizeMb = 420
                    DownloadRowCard(
                        title = reciter.name,
                        subtitle = "${reciter.riwayahLabel} • ${reciter.style}",
                        sizeMb = sizeMb,
                        itemKey = key,
                        isDownloaded = downloadedMap.containsKey(key),
                        downloadingProgress = uiState.downloadingKeys[key],
                        onDownload = { onDownloadItem(key, "audio", reciter.name, sizeMb) },
                        onDelete = { onDeleteDownload(key) }
                    )
                }
            }

            // Tab 1: Offline Local Tafsir JSON Library
            1 -> {
                item {
                    Text(
                        "مكتبة التفاسير المحلية (JSON - بدون إنترنت)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(QuranCatalogData.tafsirBooks) { book ->
                    val key = "tafsir_${book.id}"
                    DownloadRowCard(
                        title = book.title,
                        subtitle = "${book.author}\n${book.description}",
                        sizeMb = book.sizeMb,
                        itemKey = key,
                        isDownloaded = downloadedMap.containsKey(key),
                        downloadingProgress = uiState.downloadingKeys[key],
                        onDownload = { onDownloadItem(key, "tafsir", book.title, book.sizeMb) },
                        onDelete = { onDeleteDownload(key) }
                    )
                }
            }

            // Tab 2: Al-Maktaba Al-Shamela WebView + Zero-permission PDF Reader
            2 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onOpenShamela("https://shamela.ws/", "المكتبة الشاملة") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("library_open_shamela_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تصفح الشاملة")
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
                            Text("فتح كتاب PDF")
                        }
                    }
                }

                item {
                    Text(
                        "أمهات كتب المتشابهات وعلوم القرآن في الشاملة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(QuranCatalogData.shamelaBooks) { book ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .clickable { onOpenShamela(book.shamelaUrl, book.title) }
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
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRowCard(
    title: String,
    subtitle: String,
    sizeMb: Int,
    itemKey: String,
    isDownloaded: Boolean,
    downloadingProgress: Int?,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "الحجم التقريبي: ${sizeMb.toEasternArabicDigits()} م.ب",
                        style = MaterialTheme.typography.labelSmall,
                        color = WahyThemeExtras.tajweed.goldText
                    )
                }

                when {
                    isDownloaded -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "تم التحميل", tint = CorrectGreen)
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف لتوفير المساحة", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    downloadingProgress != null -> Text(
                        text = "${downloadingProgress.toEasternArabicDigits()}٪",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    else -> IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("download_$itemKey")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "تحميل بدون إنترنت", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            if (downloadingProgress != null) {
                LinearProgressIndicator(
                    progress = { downloadingProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ShamelaWebBrowserView(
    url: String,
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("shamela_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق متصفح الشاملة")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text("المكتبة الشاملة (shamela.ws)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val scheme = request?.url?.scheme?.lowercase()
                            return scheme != "https" && scheme != "http"
                        }
                    }
                    loadUrl(url)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}
