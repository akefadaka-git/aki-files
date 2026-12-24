package com.akitech.akifiles.storage

import java.util.Locale

/**
 * Semantic file classes used by the browser's icon and presentation layer.
 *
 * Resolution precedence:
 * 1. Directories always resolve to DIRECTORY.
 * 2. A recognized, non-generic MIME type wins.
 * 3. Filename extension is used when MIME is missing, generic, or unrecognized.
 * 4. UNKNOWN is the neutral fallback.
 *
 * Android providers frequently report application/octet-stream for APKs and archives,
 * so extension fallback is deliberately supported for those cases.
 */
enum class FileType {
    DIRECTORY, APK, ARCHIVE, PDF, DOCUMENT, SPREADSHEET, PRESENTATION,
    IMAGE, AUDIO, VIDEO, CODE, TEXT, FONT, EBOOK, UNKNOWN
}

object FileTypeResolver {
    private const val GENERIC_MIME = "application/octet-stream"

    fun resolve(mimeType: String?, fileName: String?, isDirectory: Boolean = false): FileType {
        if (isDirectory) return FileType.DIRECTORY

        val mime = mimeType.orEmpty().trim().lowercase(Locale.ROOT).substringBefore(';')
        resolveMime(mime)?.let { return it }

        val name = fileName.orEmpty()
        val extension = name.substringAfterLast('/').substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (extension) {
            "apk" -> FileType.APK
            "zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "zst", "cab", "iso" -> FileType.ARCHIVE
            "pdf" -> FileType.PDF
            "doc", "docx", "odt", "rtf", "pages" -> FileType.DOCUMENT
            "xls", "xlsx", "ods", "csv", "tsv" -> FileType.SPREADSHEET
            "ppt", "pptx", "odp", "key" -> FileType.PRESENTATION
            "png", "jpg", "jpeg", "gif", "webp", "heic", "heif", "bmp", "tif", "tiff", "svg", "avif" -> FileType.IMAGE
            "mp3", "wav", "aac", "flac", "ogg", "oga", "m4a", "wma", "opus", "mid", "midi" -> FileType.AUDIO
            "mp4", "mkv", "mov", "avi", "webm", "3gp", "mpeg", "mpg", "m4v", "wmv", "ts" -> FileType.VIDEO
            "kt", "kts", "java", "py", "js", "jsx", "ts", "tsx", "html", "htm", "css", "scss",
            "json", "xml", "yaml", "yml", "sql", "sh", "bash", "c", "h", "cpp", "hpp", "cs",
            "go", "rs", "php", "rb", "swift", "dart" -> FileType.CODE
            "txt", "md", "log", "ini", "cfg", "conf", "properties" -> FileType.TEXT
            "ttf", "otf", "woff", "woff2" -> FileType.FONT
            "epub", "mobi", "azw", "azw3", "fb2" -> FileType.EBOOK
            else -> FileType.UNKNOWN
        }
    }

    private fun resolveMime(mime: String): FileType? {
        if (mime.isBlank() || mime == GENERIC_MIME || mime == "*/*") return null
        return when {
            mime == "application/vnd.android.package-archive" -> FileType.APK
            mime in setOf(
                "application/zip", "application/x-zip-compressed", "application/x-7z-compressed",
                "application/vnd.rar", "application/x-rar-compressed", "application/x-tar",
                "application/gzip", "application/x-gzip", "application/x-bzip2",
                "application/x-xz", "application/zstd"
            ) -> FileType.ARCHIVE
            mime == "application/pdf" -> FileType.PDF
            mime in setOf(
                "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/vnd.oasis.opendocument.text", "application/rtf"
            ) -> FileType.DOCUMENT
            mime in setOf(
                "application/vnd.ms-excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "application/vnd.oasis.opendocument.spreadsheet", "text/csv", "text/tab-separated-values"
            ) -> FileType.SPREADSHEET
            mime in setOf(
                "application/vnd.ms-powerpoint", "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "application/vnd.oasis.opendocument.presentation"
            ) -> FileType.PRESENTATION
            mime.startsWith("image/") -> FileType.IMAGE
            mime.startsWith("audio/") -> FileType.AUDIO
            mime.startsWith("video/") -> FileType.VIDEO
            mime.startsWith("text/") -> FileType.TEXT
            mime in setOf("application/x-font-ttf", "font/ttf", "font/otf", "font/woff", "font/woff2") -> FileType.FONT
            mime in setOf("application/epub+zip", "application/x-mobipocket-ebook") -> FileType.EBOOK
            else -> null
        }
    }
}
