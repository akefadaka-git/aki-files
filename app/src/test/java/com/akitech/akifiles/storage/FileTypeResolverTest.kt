package com.akitech.akifiles.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class FileTypeResolverTest {
    @Test fun directoriesAlwaysUseDirectoryType() {
        assertEquals(FileType.DIRECTORY, FileTypeResolver.resolve("application/pdf", "folder.pdf", isDirectory = true))
    }

    @Test fun recognizesApkByMimeAndExtensionFallback() {
        assertEquals(FileType.APK, FileTypeResolver.resolve("application/vnd.android.package-archive", "app.apk"))
        assertEquals(FileType.APK, FileTypeResolver.resolve("application/octet-stream", "app.apk"))
        assertEquals(FileType.APK, FileTypeResolver.resolve(null, "APP.APK"))
    }

    @Test fun recognizesZipByCommonMimeTypesAndExtensionFallback() {
        assertEquals(FileType.ARCHIVE, FileTypeResolver.resolve("application/zip", "backup.zip"))
        assertEquals(FileType.ARCHIVE, FileTypeResolver.resolve("application/x-zip-compressed", "backup.zip"))
        assertEquals(FileType.ARCHIVE, FileTypeResolver.resolve("application/octet-stream", "backup.ZIP"))
        assertEquals(FileType.ARCHIVE, FileTypeResolver.resolve(null, "backup.7z"))
    }

    @Test fun recognizedSpecificMimeWinsOverConflictingExtension() {
        assertEquals(FileType.PDF, FileTypeResolver.resolve("application/pdf", "notes.txt"))
        assertEquals(FileType.IMAGE, FileTypeResolver.resolve("image/png", "report.pdf"))
        assertEquals(FileType.APK, FileTypeResolver.resolve("application/vnd.android.package-archive", "archive.zip"))
    }

    @Test fun genericMimeUsesExtensionFallbackForOfficeDocuments() {
        assertEquals(FileType.DOCUMENT, FileTypeResolver.resolve("application/octet-stream", "letter.docx"))
        assertEquals(FileType.SPREADSHEET, FileTypeResolver.resolve("application/octet-stream", "budget.xlsx"))
        assertEquals(FileType.PRESENTATION, FileTypeResolver.resolve("application/octet-stream", "briefing.pptx"))
    }

    @Test fun recognizesMediaByMimeAndExtension() {
        assertEquals(FileType.IMAGE, FileTypeResolver.resolve("image/jpeg", "photo.jpg"))
        assertEquals(FileType.AUDIO, FileTypeResolver.resolve("audio/mpeg", "song.mp3"))
        assertEquals(FileType.VIDEO, FileTypeResolver.resolve("video/mp4", "clip.mp4"))
        assertEquals(FileType.IMAGE, FileTypeResolver.resolve("application/octet-stream", "animation.gif"))
    }

    @Test fun recognizesCodeTextFontsAndEbooks() {
        assertEquals(FileType.CODE, FileTypeResolver.resolve(null, "Main.kt"))
        assertEquals(FileType.CODE, FileTypeResolver.resolve("application/octet-stream", "server.py"))
        assertEquals(FileType.TEXT, FileTypeResolver.resolve("text/plain", "readme.txt"))
        assertEquals(FileType.FONT, FileTypeResolver.resolve(null, "typeface.woff2"))
        assertEquals(FileType.EBOOK, FileTypeResolver.resolve(null, "book.epub"))
    }

    @Test fun unknownAndGenericFilesUseNeutralFallback() {
        assertEquals(FileType.UNKNOWN, FileTypeResolver.resolve("application/octet-stream", "payload.unknownext"))
        assertEquals(FileType.UNKNOWN, FileTypeResolver.resolve(null, "payload.bin"))
        assertEquals(FileType.UNKNOWN, FileTypeResolver.resolve("*/*", ""))
    }
}
