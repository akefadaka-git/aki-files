package com.akitech.akifiles.ui.storage

import android.net.Uri
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.documentfile.provider.DocumentFile

/**
 * Owns mutable navigation and selection state for the Storage workspace.
 * It contains UI state only; filesystem behaviour remains in the storage layer.
 */
internal class StorageScreenState {
    val rootUri = mutableStateOf<Uri?>(null)
    val currentDocument = mutableStateOf<DocumentFile?>(null)
    val parents = mutableStateOf(emptyList<DocumentFile>())
    val selectedUris = mutableStateListOf<Uri>()
}
