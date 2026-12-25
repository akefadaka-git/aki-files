package com.akitech.akifiles.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.TransformableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

private const val MAX_IMAGE_EDGE = 4096
private const val MAX_IMAGE_PIXELS = 12_000_000L
private const val IMAGE_SWIPE_THRESHOLD = 80f

@Composable
fun ImageViewerDialog(
    images: List<DocumentFile>,
    startIndex: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    if (images.isEmpty()) return
    var index by remember(images, startIndex) { mutableIntStateOf(startIndex.coerceIn(images.indices)) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var rotation by remember { mutableFloatStateOf(0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(bitmap) {
        val loadedBitmap = bitmap
        onDispose { loadedBitmap?.recycle() }
    }

    val transformState: TransformableState = rememberTransformableState { zoomChange, panChange, rotationChange ->
        scale = (scale * zoomChange).coerceIn(1f, 8f)
        rotation += rotationChange
        if (scale > 1f) {
            panX += panChange.x
            panY += panChange.y
        } else {
            panX = 0f
            panY = 0f
        }
    }

    LaunchedEffect(images.getOrNull(index)?.uri) {
        val document = images.getOrNull(index) ?: return@LaunchedEffect
        bitmap = null
        loadError = null
        loading = true
        scale = 1f
        rotation = 0f
        panX = 0f
        panY = 0f
        try {
            bitmap = withContext(Dispatchers.IO) {
                val resolver = context.contentResolver
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(resolver, document.uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val width = info.size.width.coerceAtLeast(1)
                        val height = info.size.height.coerceAtLeast(1)
                        val scaleFactor = minOf(
                            MAX_IMAGE_EDGE.toFloat() / width,
                            MAX_IMAGE_EDGE.toFloat() / height,
                            sqrt(MAX_IMAGE_PIXELS.toFloat() / (width.toFloat() * height))
                        ).coerceAtMost(1f)
                        decoder.setTargetSize(
                            (width * scaleFactor).toInt().coerceAtLeast(1),
                            (height * scaleFactor).toInt().coerceAtLeast(1)
                        )
                    }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    resolver.openInputStream(document.uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        ?: error("The selected provider could not open this image.")
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) error("This image format could not be decoded.")
                    var sample = 1
                    while (bounds.outWidth / sample > MAX_IMAGE_EDGE ||
                        bounds.outHeight / sample > MAX_IMAGE_EDGE ||
                        (bounds.outWidth.toLong() / sample) * (bounds.outHeight.toLong() / sample) > MAX_IMAGE_PIXELS
                    ) sample *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    resolver.openInputStream(document.uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                        ?: error("The selected provider could not reopen this image.")
                }
            }
        } catch (exception: Exception) {
            loadError = exception.message ?: "This image could not be displayed."
        } finally {
            loading = false
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(images.getOrNull(index)?.name ?: "Gallery", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text("${index + 1} / ${images.size}", style = MaterialTheme.typography.labelMedium)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close image viewer") }
                }
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .pointerInput(index, scale, images.size) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var totalX = 0f
                                var totalY = 0f
                                var swipeHandled = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.size > 1) {
                                        // Pinch and rotation gestures remain owned by the image transform handler.
                                        swipeHandled = true
                                    } else if (!swipeHandled && scale <= 1.05f) {
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change != null) {
                                            val delta = change.position - change.previousPosition
                                            totalX += delta.x
                                            totalY += delta.y
                                            if (kotlin.math.abs(totalX) > IMAGE_SWIPE_THRESHOLD &&
                                                kotlin.math.abs(totalX) > kotlin.math.abs(totalY) * 1.25f
                                            ) {
                                                when {
                                                    totalX < 0f && index < images.lastIndex -> index++
                                                    totalX > 0f && index > 0 -> index--
                                                }
                                                change.consume()
                                                swipeHandled = true
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loading -> CircularProgressIndicator()
                        loadError != null -> Text(loadError.orEmpty(), color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(20.dp))
                        bitmap != null -> Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = images[index].name,
                            modifier = Modifier.fillMaxSize()
                                .transformable(state = transformState)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    rotationZ = rotation
                                    translationX = panX
                                    translationY = panY
                                },
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (index > 0) index-- }, enabled = index > 0) {
                        Icon(Icons.Filled.NavigateBefore, contentDescription = "Previous image")
                    }
                    IconButton(onClick = { scale = 1f; rotation = 0f; panX = 0f; panY = 0f }) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset zoom and rotation")
                    }
                    IconButton(onClick = { if (index < images.lastIndex) index++ }, enabled = index < images.lastIndex) {
                        Icon(Icons.Filled.NavigateNext, contentDescription = "Next image")
                    }
                }
                Text("Swipe left or right for images • Pinch to zoom • Drag to pan • Rotate with two fingers",
                    modifier = Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
