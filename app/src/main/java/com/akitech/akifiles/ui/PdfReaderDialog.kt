package com.akitech.akifiles.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

private const val MAX_PDF_BYTES = 100L * 1024L * 1024L
private const val MAX_RENDER_WIDTH = 1800

@Composable
fun PdfReaderDialog(document: DocumentFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var cachedPdf by remember(document.uri) { mutableStateOf<File?>(null) }
    var pageCount by remember(document.uri) { mutableIntStateOf(0) }
    var loading by remember(document.uri) { mutableStateOf(true) }
    var errorMessage by remember(document.uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(document.uri) {
        loading = true
        errorMessage = null
        try {
            val cached = withContext(Dispatchers.IO) {
                val file = File.createTempFile("aki-pdf-", ".pdf", context.cacheDir)
                try {
                    context.contentResolver.openInputStream(document.uri)?.use { input ->
                        FileOutputStream(file).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= MAX_PDF_BYTES) { "This PDF exceeds the 100 MB reader limit." }
                                output.write(buffer, 0, count)
                            }
                        }
                    } ?: throw IOException("The selected provider could not open this PDF.")
                    require(file.length() > 0L) { "This PDF is empty." }
                    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    val count = descriptor.use { PdfRenderer(it).use { renderer -> renderer.pageCount } }
                    require(count > 0) { "This PDF contains no readable pages." }
                    file to count
                } catch (exception: Exception) {
                    file.delete()
                    throw exception
                }
            }
            cachedPdf = cached.first
            pageCount = cached.second
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "This PDF could not be opened."
        } finally {
            loading = false
        }
    }

    DisposableEffect(cachedPdf) {
        val file = cachedPdf
        onDispose { file?.delete() }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(document.name ?: "PDF reader", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    if (pageCount > 0) Text("$pageCount pages", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    errorMessage != null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(20.dp))
                    }
                    cachedPdf != null -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items((0 until pageCount).toList(), key = { it }) { pageIndex ->
                            PdfPage(
                                file = cachedPdf!!,
                                pageIndex = pageIndex,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPage(file: File, pageIndex: Int, modifier: Modifier = Modifier) {
    var bitmap by remember(file, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var error by remember(file, pageIndex) { mutableStateOf<String?>(null) }
    var loading by remember(file, pageIndex) { mutableStateOf(true) }

    DisposableEffect(bitmap) {
        val rendered = bitmap
        onDispose { rendered?.recycle() }
    }

    LaunchedEffect(file, pageIndex) {
        loading = true
        error = null
        try {
            bitmap = withContext(Dispatchers.IO) {
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                descriptor.use { parcelFile ->
                    PdfRenderer(parcelFile).use { renderer ->
                        require(pageIndex in 0 until renderer.pageCount) { "This PDF page is unavailable." }
                        renderer.openPage(pageIndex).use { page ->
                            val width = minOf(page.width, MAX_RENDER_WIDTH)
                            val height = (page.height.toFloat() * width / page.width).toInt().coerceAtLeast(1)
                            val pageBitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            pageBitmap.eraseColor(Color.WHITE)
                            page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            pageBitmap
                        }
                    }
                }
            }
        } catch (exception: Exception) {
            error = exception.message ?: "This PDF page could not be rendered."
        } finally {
            loading = false
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Page ${pageIndex + 1}", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                loading -> CircularProgressIndicator()
                error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                bitmap != null -> Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth
                )
            }
        }
    }
}
