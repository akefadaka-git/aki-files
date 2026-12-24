package com.akitech.akifiles.storage

/**
 * Deterministic, provider-neutral classification for the built-in open experience.
 *
 * Declared MIME metadata wins when it is specific. File extensions are only a
 * fallback for missing or generic MIME metadata; unknown formats remain external.
 */
enum class BuiltInViewer {
    IMAGE,
    PDF,
    TEXT,
    AUDIO,
    VIDEO,
    EXTERNAL_APP
}

data class FileOpenRoute(
    val viewer: BuiltInViewer,
    val effectiveMimeType: String?,
    val galleryEligible: Boolean
)

object FileOpenRouter {
    fun resolve(declaredMimeType: String?, displayName: String?): FileOpenRoute {
        val normalizedMime = declaredMimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotBlank() && it != "*/*" && it != "application/octet-stream" }

        val viewer = normalizedMime?.let(::viewerForMime)
            ?: viewerForExtension(displayName)
            ?: BuiltInViewer.EXTERNAL_APP

        val fallbackMime = normalizedMime ?: mimeForExtension(displayName)
        return FileOpenRoute(
            viewer = viewer,
            effectiveMimeType = fallbackMime,
            galleryEligible = viewer == BuiltInViewer.IMAGE || viewer == BuiltInViewer.VIDEO
        )
    }

    private fun viewerForMime(mime: String): BuiltInViewer? = when {
        mime.startsWith("image/") -> BuiltInViewer.IMAGE
        mime == "application/pdf" -> BuiltInViewer.PDF
        mime.startsWith("text/") -> BuiltInViewer.TEXT
        mime.startsWith("audio/") -> BuiltInViewer.AUDIO
        mime.startsWith("video/") -> BuiltInViewer.VIDEO
        else -> null
    }

    private fun viewerForExtension(name: String?): BuiltInViewer? = when (extension(name)) {
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif" -> BuiltInViewer.IMAGE
        "pdf" -> BuiltInViewer.PDF
        "txt", "text", "log", "md", "markdown", "csv", "json", "xml", "yaml", "yml",
        "ini", "conf", "properties", "html", "htm", "css", "js", "kt", "java", "py",
        "sh", "sql" -> BuiltInViewer.TEXT
        "mp3", "m4a", "aac", "wav", "ogg", "opus", "flac", "mid", "midi" -> BuiltInViewer.AUDIO
        "mp4", "m4v", "webm", "mkv", "3gp", "mov", "avi", "mpeg", "mpg" -> BuiltInViewer.VIDEO
        else -> null
    }

    private fun mimeForExtension(name: String?): String? = when (extension(name)) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        "heic" -> "image/heic"
        "heif" -> "image/heif"
        "avif" -> "image/avif"
        "pdf" -> "application/pdf"
        "txt", "text", "log" -> "text/plain"
        "md", "markdown" -> "text/markdown"
        "csv" -> "text/csv"
        "json" -> "application/json"
        "xml" -> "application/xml"
        "yaml", "yml" -> "application/yaml"
        "html", "htm" -> "text/html"
        "css" -> "text/css"
        "js" -> "text/javascript"
        "mp3" -> "audio/mpeg"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "opus" -> "audio/opus"
        "flac" -> "audio/flac"
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "3gp" -> "video/3gpp"
        "mov" -> "video/quicktime"
        "avi" -> "video/x-msvideo"
        "rtf" -> "application/rtf"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "epub" -> "application/epub+zip"
        "zip" -> "application/zip"
        "rar" -> "application/vnd.rar"
        "7z" -> "application/x-7z-compressed"
        "tar" -> "application/x-tar"
        "gz" -> "application/gzip"
        "apk" -> "application/vnd.android.package-archive"
        "vcf" -> "text/vcard"
        "ics" -> "text/calendar"
        else -> null
    }

    private fun extension(name: String?): String? =
        name?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase()
            ?.takeIf { it.isNotBlank() }
}
