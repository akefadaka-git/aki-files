package com.akitech.akifiles.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.core.graphics.createBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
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
    var pageIndex by remember(document.uri) { mutableIntStateOf(0) }
    var pageBitmap by remember(document.uri) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(document.uri) { mutableStateOf(true) }
    var errorMessage by remember(document.uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(document.uri) {
        loading = true
        errorMessage = null
        try {
            cachedPdf = withContext(Dispatchers.IO) {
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
                    file
                } catch (exception: Exception) {
                    file.delete()
                    throw exception
                }
            }
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "This PDF could not be opened."
        } finally {
            loading = false
        }
    }

    DisposableEffect(cachedPdf) {
        val file = cachedPdf
        onDispose {
            file?.delete()
        }
    }
    DisposableEffect(pageBitmap) {
        val bitmap = pageBitmap
        onDispose { bitmap?.recycle() }
    }

    LaunchedEffect(cachedPdf, pageIndex) {
        val file = cachedPdf ?: return@LaunchedEffect
        loading = true
        try {
            val rendered = withContext(Dispatchers.IO) {
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                descriptor.use { parcelFile ->
                    PdfRenderer(parcelFile).use { renderer ->
                        require(renderer.pageCount > 0) { "This PDF contains no readable pages." }
                        val index = pageIndex.coerceIn(0, renderer.pageCount - 1)
                        renderer.openPage(index).use { page ->
                            val width = minOf(page.width, MAX_RENDER_WIDTH)
                            val height = (page.height.toFloat() * width / page.width).toInt().coerceAtLeast(1)
                            val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            Pair(bitmap, renderer.pageCount)
                        }
                    }
                }
            }
            pageBitmap?.recycle()
            pageBitmap = rendered.first
            pageCount = rendered.second
        } catch (exception: Exception) {
            errorMessage = exception.message ?: "This PDF page could not be rendered."
        } finally {
            loading = false
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(document.name ?: "PDF reader", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    if (pageCount > 0) Text("${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        loading -> CircularProgressIndicator()
                        errorMessage != null -> Text(errorMessage.orEmpty(), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(20.dp))
                        pageBitmap != null -> Image(
                            bitmap = pageBitmap!!.asImageBitmap(),
                            contentDescription = "PDF page ${pageIndex + 1}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0 && !loading) { Text("Previous") }
                    TextButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1 && !loading) { Text("Next") }
                }
                Text("Read-only PDF preview • Original file is unchanged", modifier = Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
