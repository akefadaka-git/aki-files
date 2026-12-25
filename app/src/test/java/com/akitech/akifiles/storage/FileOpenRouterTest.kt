package com.akitech.akifiles.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileOpenRouterTest {
    @Test
    fun routesDeclaredMimeTypesToBuiltInViewers() {
        assertEquals(BuiltInViewer.IMAGE, FileOpenRouter.resolve("image/png", "photo.bin").viewer)
        assertEquals(BuiltInViewer.PDF, FileOpenRouter.resolve("application/pdf", "report.bin").viewer)
        assertEquals(BuiltInViewer.TEXT, FileOpenRouter.resolve("text/plain", "notes.bin").viewer)
        assertEquals(BuiltInViewer.AUDIO, FileOpenRouter.resolve("audio/mpeg", "track.bin").viewer)
        assertEquals(BuiltInViewer.VIDEO, FileOpenRouter.resolve("video/mp4", "clip.bin").viewer)
    }

    @Test
    fun usesExtensionOnlyWhenMimeIsMissingOrGeneric() {
        assertEquals(BuiltInViewer.PDF, FileOpenRouter.resolve(null, "report.PDF").viewer)
        assertEquals(BuiltInViewer.IMAGE, FileOpenRouter.resolve("application/octet-stream", "photo.jpg").viewer)
        assertEquals(BuiltInViewer.TEXT, FileOpenRouter.resolve("*/*", "notes.txt").viewer)
    }

    @Test
    fun specificMimeTypeTakesPrecedenceOverMisleadingExtension() {
        assertEquals(BuiltInViewer.TEXT, FileOpenRouter.resolve("text/plain", "misleading.jpg").viewer)
    }

    @Test
    fun unknownAndOfficeFormatsUseExternalAppFallback() {
        assertEquals(BuiltInViewer.EXTERNAL_APP, FileOpenRouter.resolve(null, "archive.7z").viewer)
        assertEquals(BuiltInViewer.EXTERNAL_APP, FileOpenRouter.resolve("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "letter.docx").viewer)
    }

    @Test
    fun resolvesCommonOfficeAndArchiveMimeTypesForExternalApps() {
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            FileOpenRouter.resolve(null, "letter.docx").effectiveMimeType)
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            FileOpenRouter.resolve(null, "budget.xlsx").effectiveMimeType)
        assertEquals("application/vnd.openxmlformats-officedocument.presentationml.presentation",
            FileOpenRouter.resolve(null, "slides.pptx").effectiveMimeType)
        assertEquals("application/zip", FileOpenRouter.resolve(null, "backup.zip").effectiveMimeType)
        assertEquals(BuiltInViewer.EXTERNAL_APP, FileOpenRouter.resolve(null, "letter.docx").viewer)
    }

    @Test
    fun genericMimeUsesExtensionForAndroidExternalFallback() {
        val route = FileOpenRouter.resolve("application/octet-stream", "proposal.docx")
        assertEquals(BuiltInViewer.EXTERNAL_APP, route.viewer)
        assertEquals(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            route.effectiveMimeType
        )
    }

    @Test
    fun marksImagesAndVideosAsGalleryEligible() {
        assertTrue(FileOpenRouter.resolve("image/jpeg", "photo.jpg").galleryEligible)
        assertTrue(FileOpenRouter.resolve("video/mp4", "clip.mp4").galleryEligible)
        assertFalse(FileOpenRouter.resolve("application/pdf", "report.pdf").galleryEligible)
    }

    @Test
    fun normalizesMimeParametersAndWhitespace() {
        val route = FileOpenRouter.resolve(" Text/Plain ; charset=utf-8 ", "notes.dat")
        assertEquals(BuiltInViewer.TEXT, route.viewer)
        assertEquals("text/plain", route.effectiveMimeType)
    }
}
