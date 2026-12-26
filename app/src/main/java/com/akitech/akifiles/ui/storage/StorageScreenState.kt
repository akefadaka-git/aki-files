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

    val entries = mutableStateListOf<DocumentFile>()
    val loading = mutableStateOf(false)
    val errorMessage = mutableStateOf<String?>(null)

    private var folderLoadGeneration = 0L

    /**
     * Starts a new folder listing and immediately detaches entries from the
     * previous folder so their thumbnail composables can leave composition.
     */
    fun beginFolderLoad(folderUri: Uri?): Long {
        val generation = ++folderLoadGeneration
        entries.clear()
        errorMessage.value = null
        loading.value = folderUri != null
        return generation
    }

    /** Publishes a listing only when it still belongs to the latest request. */
    fun publishFolderLoad(generation: Long, result: Result<List<DocumentFile>>) {
        if (generation != folderLoadGeneration) return
        result.onSuccess { entries.addAll(it) }
            .onFailure {
                errorMessage.value = "Unable to read this folder. Check that access is still available."
            }
    }

    /** A cancelled older request must not change the newer request's loading state. */
    fun finishFolderLoad(generation: Long) {
        if (generation == folderLoadGeneration) loading.value = false
    }
}
