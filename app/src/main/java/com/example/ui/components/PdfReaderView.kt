package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.toEasternArabicDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Built-in zero-permission PDF book reader powered by Android's native PdfRenderer API.
 */
@Composable
fun NativePdfReaderScreen(
    uri: Uri,
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pageIndex by remember(uri) { mutableIntStateOf(0) }
    var pageCount by remember(uri) { mutableIntStateOf(0) }
    var currentBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val holder = remember(uri) {
        runCatching {
            val fd: ParcelFileDescriptor? = context.contentResolver.openFileDescriptor(uri, "r")
            fd?.let { PdfRenderer(it) } to fd
        }.getOrElse { null to null }
    }

    DisposableEffect(uri) {
        val (renderer, fd) = holder
        pageCount = renderer?.pageCount ?: 0
        if (renderer == null) {
            errorMsg = "تعذر فتح ملف PDF المحدد."
        }
        onDispose {
            runCatching { renderer?.close() }
            runCatching { fd?.close() }
        }
    }

    LaunchedEffect(uri, pageIndex) {
        val renderer = holder.first ?: return@LaunchedEffect
        if (pageIndex in 0 until renderer.pageCount) {
            val bmp = withContext(Dispatchers.IO) {
                renderer.openPage(pageIndex).use { page ->
                    val width = 1080
                    val height = ((page.height.toFloat() / page.width.toFloat()) * width).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap
                }
            }
            currentBitmap = bmp
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("pdf_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق قارئ PDF")
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                if (pageCount > 0) {
                    Text(
                        text = "${(pageIndex + 1).toEasternArabicDigits()} / ${pageCount.toEasternArabicDigits()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFF222624))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                errorMsg != null -> Text(
                    text = errorMsg.orEmpty(),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                currentBitmap != null -> Image(
                    bitmap = currentBitmap!!.asImageBitmap(),
                    contentDescription = "صفحة الكتاب PDF",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                else -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (pageIndex > 0) pageIndex-- },
                    enabled = pageIndex > 0,
                    modifier = Modifier.testTag("pdf_prev_page")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "الصفحة السابقة")
                }
                Text(
                    text = "قارئ الكتب الداخلي (Offline PDF)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IconButton(
                    onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                    enabled = pageIndex < pageCount - 1,
                    modifier = Modifier.testTag("pdf_next_page")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "الصفحة التالية")
                }
            }
        }
    }
}
