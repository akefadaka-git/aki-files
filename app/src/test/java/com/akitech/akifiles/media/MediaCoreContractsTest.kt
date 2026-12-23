package com.akitech.akifiles.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCoreContractsTest {
    private fun source(id: String, scope: MediaSourceScope) = MediaSource(
        id = id,
        contentUri = "content://media/$id",
        displayName = "$id.mp3",
        mimeType = "audio/mpeg",
        scope = scope
    )

    @Test
    fun publicIndexExcludesSessionAndVaultSources() {
        val public = source("public", MediaSourceScope.PUBLIC_LIBRARY)
        val shared = source("shared", MediaSourceScope.SESSION_ONLY)
        val vault = source("vault", MediaSourceScope.PRIVATE_VAULT)

        assertEquals(listOf(public), MediaSourcePolicy.publicIndex(listOf(public, shared, vault)))
        assertTrue(MediaSourcePolicy.isPubliclyIndexable(public))
        assertFalse(MediaSourcePolicy.isPubliclyIndexable(shared))
        assertFalse(MediaSourcePolicy.isPubliclyIndexable(vault))
    }

    @Test
    fun persistedQueuesExcludeVaultAndSessionOnlySources() {
        val public = source("public", MediaSourceScope.PUBLIC_LIBRARY)
        val shared = source("shared", MediaSourceScope.SESSION_ONLY)
        val vault = source("vault", MediaSourceScope.PRIVATE_VAULT)

        assertEquals(listOf(public), MediaSourcePolicy.persistableQueue(listOf(public, shared, vault)))
        assertFalse(MediaSourcePolicy.isPersistable(vault))
        assertFalse(MediaSourcePolicy.isPersistable(shared))
    }

    @Test
    fun sourceRequiresStableIdentityAndGrantedContentUri() {
        val valid = source("photo", MediaSourceScope.PUBLIC_LIBRARY)
        assertEquals("photo", valid.id)
        assertTrue(valid.contentUri.startsWith("content://"))

        val blankId = runCatching {
            MediaSource(id = " ", contentUri = "content://media/1", displayName = "photo.jpg", mimeType = "image/jpeg")
        }
        assertTrue(blankId.isFailure)

        val blankUri = runCatching {
            MediaSource(id = "photo", contentUri = " ", displayName = "photo.jpg", mimeType = "image/jpeg")
        }
        assertTrue(blankUri.isFailure)
    }
}
