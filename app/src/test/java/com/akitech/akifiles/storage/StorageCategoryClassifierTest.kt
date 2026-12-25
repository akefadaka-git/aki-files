package com.akitech.akifiles.storage

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageCategoryClassifierTest {
    @Test fun classifiesPdfAndFdfDocuments() {
        assertEquals(StorageCategory.PDF, StorageStatisticsScanner.classifyFile("annual-report.pdf", "application/pdf"))
        assertEquals(StorageCategory.OTHER_DOCUMENTS, StorageStatisticsScanner.classifyFile("form.fdf", "application/vnd.fdf"))
    }

    @Test fun classifiesOfficeDocumentsByExtension() {
        assertEquals(StorageCategory.WORD, StorageStatisticsScanner.classifyFile("letter.docx", "application/octet-stream"))
        assertEquals(StorageCategory.SPREADSHEET, StorageStatisticsScanner.classifyFile("budget.xlsx", "application/octet-stream"))
        assertEquals(StorageCategory.PRESENTATION, StorageStatisticsScanner.classifyFile("briefing.pptx", "application/octet-stream"))
    }

    @Test fun classifiesMediaArchivesAndOtherFiles() {
        assertEquals(StorageCategory.IMAGE, StorageStatisticsScanner.classifyFile("photo.webp", ""))
        assertEquals(StorageCategory.VIDEO, StorageStatisticsScanner.classifyFile("clip.mp4", ""))
        assertEquals(StorageCategory.AUDIO, StorageStatisticsScanner.classifyFile("song.flac", ""))
        assertEquals(StorageCategory.ARCHIVE, StorageStatisticsScanner.classifyFile("backup.7z", ""))
        assertEquals(StorageCategory.OTHER, StorageStatisticsScanner.classifyFile("unknown.bin", ""))
    }
}
