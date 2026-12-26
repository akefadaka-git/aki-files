package com.akitech.akifiles.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.graphics.Color
import android.graphics.ImageDecoder
import android.os.Build
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import com.akitech.akifiles.storage.BuiltInViewer
import com.akitech.akifiles.storage.FileOpenRouter
import com.akitech.akifiles.storage.FileType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val THUMBNAIL_MAX_EDGE = 512
private const val THUMBNAIL_MAX_PIXELS = 1_000_000L

@Composable
fun FileThumbnail(
    document: DocumentFile,
    fallback: FileType,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(document.uri) { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(bitmap) {
        val current = bitmap
        onDispose { current?.recycle() }
    }

    LaunchedEffect(document.uri) {
        bitmap = null
        val route = FileOpenRouter.resolve(document.type, document.name)
        if (route.viewer !in setOf(BuiltInViewer.IMAGE, BuiltInViewer.VIDEO, BuiltInViewer.AUDIO, BuiltInViewer.PDF)) return@LaunchedEffect
        try {
            bitmap = decodeThumbnailWithOwnership {
                when (route.viewer) {
                    BuiltInViewer.IMAGE -> decodeImageThumbnail(context, document.uri)
                    BuiltInViewer.PDF -> {
                        val descriptor = context.contentResolver.openFileDescriptor(document.uri, "r")
                        if (descriptor == null) {
                            null
                        } else {
                            descriptor.use { parcelFile ->
                                PdfRenderer(parcelFile).use { renderer ->
                                    if (renderer.pageCount <= 0) {
                                        null
                                    } else {
                                        renderer.openPage(0).use { page ->
                                            val scale = minOf(
                                                THUMBNAIL_MAX_EDGE.toFloat() / page.width,
                                                THUMBNAIL_MAX_EDGE.toFloat() / page.height,
                                                1f
                                            )
                                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                                            val pageBitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                            try {
                                                pageBitmap.eraseColor(Color.WHITE)
                                                page.render(pageBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                                pageBitmap
                                            } catch (failure: Throwable) {
                                                pageBitmap.recycle()
                                                throw failure
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    BuiltInViewer.VIDEO, BuiltInViewer.AUDIO -> {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(context, document.uri)
                            val bytes = if (route.viewer == BuiltInViewer.AUDIO) retriever.embeddedPicture else null
                            if (bytes != null) {
                                decodeBoundedThumbnail(bytes)
                            } else if (route.viewer == BuiltInViewer.VIDEO) {
                                retriever.getScaledFrameAtTime(
                                    0L,
                                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                                    THUMBNAIL_MAX_EDGE,
                                    THUMBNAIL_MAX_EDGE
                                )
                            } else null
                        } finally {
                            retriever.release()
                        }
                    }
                    else -> null
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            bitmap = null
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = document.name?.let { "$it thumbnail" } ?: "File thumbnail",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            FileTypeIcon(fallback, Modifier.fillMaxSize(0.62f))
        }
    }
}

/**
 * Keeps ownership of a decoded bitmap until it is safely returned to the
 * composable. withContext has prompt cancellation when dispatching its result
 * back to the caller; a bitmap completed just before cancellation must not be
 * abandoned without recycling.
 */
internal suspend fun decodeThumbnailWithOwnership(decode: () -> Bitmap?): Bitmap? {
    var pendingBitmap: Bitmap? = null
    try {
        val decoded = withContext(Dispatchers.IO) {
            decode().also { pendingBitmap = it }
        }
        // No suspension occurs between receiving the result and transferring
        // ownership to the caller.
        pendingBitmap = null
        return decoded
    } catch (cancelled: CancellationException) {
        pendingBitmap?.let { if (!it.isRecycled) it.recycle() }
        throw cancelled
    }
}

private fun decodeBoundedThumbnail(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > THUMBNAIL_MAX_EDGE ||
        bounds.outHeight / sample > THUMBNAIL_MAX_EDGE ||
        (bounds.outWidth.toLong() / sample) * (bounds.outHeight.toLong() / sample) > THUMBNAIL_MAX_PIXELS
    ) sample *= 2
    return BitmapFactory.decodeByteArray(
        bytes,
        0,
        bytes.size,
        BitmapFactory.Options().apply { inSampleSize = sample }
    )
}

private fun decodeImageThumbnail(context: android.content.Context, uri: android.net.Uri): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val width = info.size.width.coerceAtLeast(1)
            val height = info.size.height.coerceAtLeast(1)
            val scale = minOf(
                THUMBNAIL_MAX_EDGE.toFloat() / width,
                THUMBNAIL_MAX_EDGE.toFloat() / height,
                kotlin.math.sqrt(THUMBNAIL_MAX_PIXELS.toFloat() / (width.toFloat() * height))
            ).coerceAtMost(1f)
            decoder.setTargetSize(
                (width * scale).toInt().coerceAtLeast(1),
                (height * scale).toInt().coerceAtLeast(1)
            )
        }
    }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        ?: throw java.io.IOException("Image provider returned no stream.")
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > THUMBNAIL_MAX_EDGE ||
        bounds.outHeight / sample > THUMBNAIL_MAX_EDGE ||
        (bounds.outWidth.toLong() / sample) * (bounds.outHeight.toLong() / sample) > THUMBNAIL_MAX_PIXELS
    ) sample *= 2
    return context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}


@Composable
fun FileTypeIcon(type: FileType, modifier: Modifier = Modifier) {
    Icon(
        imageVector = fileTypeIcon(type),
        contentDescription = "${type.name.lowercase().replace('_', ' ')} file",
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

private fun fileTypeIcon(type: FileType): ImageVector = when (type) {
    FileType.DIRECTORY -> Icons.Filled.Folder
    FileType.APK -> Icons.Filled.Android
    FileType.ARCHIVE -> Icons.Filled.Archive
    FileType.PDF -> Icons.Filled.PictureAsPdf
    FileType.DOCUMENT -> Icons.Filled.Description
    FileType.SPREADSHEET -> Icons.Filled.TableChart
    FileType.PRESENTATION -> Icons.Filled.Slideshow
    FileType.IMAGE -> Icons.Filled.Image
    FileType.AUDIO -> Icons.Filled.MusicNote
    FileType.VIDEO -> Icons.Filled.Movie
    FileType.CODE -> Icons.Filled.Code
    FileType.TEXT -> Icons.Filled.TextFields
    FileType.FONT -> Icons.Filled.FontDownload
    FileType.EBOOK -> Icons.Filled.MenuBook
    FileType.UNKNOWN -> Icons.Filled.InsertDriveFile
}
