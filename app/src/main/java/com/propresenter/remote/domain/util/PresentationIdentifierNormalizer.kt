package com.propresenter.remote.domain.util

import java.util.Locale

object PresentationIdentifierNormalizer {

    private val KNOWN_EXTENSIONS = setOf(
        "pro", "pro7", "pro6", "pro5", "pro4", "pptx", "ppt", "key", "pdf"
    )

    data class NormalizedPresentationRef(
        val canonicalUuid: String?,
        val canonicalName: String?,
        val canonicalPath: String?
    )

    fun normalizeUuid(rawUuid: String?): String? {
        if (rawUuid.isNullOrBlank()) return null
        val cleaned = rawUuid
            .trim()
            .removePrefix("{")
            .removeSuffix("}")
            .replace("-", "")
            .replace(" ", "")
            .lowercase(Locale.ROOT)
        return cleaned.ifEmpty { null }
    }

    fun normalizeName(rawName: String?): String? {
        if (rawName.isNullOrBlank()) return null
        val unifiedSlash = rawName.trim().replace('\\', '/')
        val baseName = unifiedSlash.substringAfterLast('/').trim()
        if (baseName.isEmpty()) return null

        val strippedExt = stripKnownExtension(baseName)
        val collapsedWhitespace = strippedExt
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)

        return collapsedWhitespace.ifEmpty { null }
    }

    fun normalizePath(rawPath: String?): String? {
        if (rawPath.isNullOrBlank()) return null
        val unified = rawPath
            .trim()
            .replace('\\', '/')
            .replace(Regex("/+"), "/")
            .trimEnd('/')

        if (unified.isEmpty()) return null

        val lastSlashIndex = unified.lastIndexOf('/')
        val dirPart = if (lastSlashIndex >= 0) unified.substring(0, lastSlashIndex + 1) else ""
        val filePart = if (lastSlashIndex >= 0) unified.substring(lastSlashIndex + 1) else unified
        val cleanFile = stripKnownExtension(filePart).trim()

        val result = (dirPart + cleanFile).lowercase(Locale.ROOT)
        return result.ifEmpty { null }
    }

    fun buildRef(
        uuid: String?,
        name: String?,
        path: String?
    ): NormalizedPresentationRef {
        val normPath = normalizePath(path)
        val normName = normalizeName(name) ?: normalizeName(path)
        return NormalizedPresentationRef(
            canonicalUuid = normalizeUuid(uuid),
            canonicalName = normName,
            canonicalPath = normPath
        )
    }

    fun isSamePresentation(
        firstUuid: String?,
        firstName: String?,
        firstPath: String?,
        secondUuid: String?,
        secondName: String?,
        secondPath: String?
    ): Boolean {
        val a = buildRef(firstUuid, firstName, firstPath)
        val b = buildRef(secondUuid, secondName, secondPath)

        if (a.canonicalUuid != null && b.canonicalUuid != null) {
            return a.canonicalUuid == b.canonicalUuid
        }

        if (a.canonicalPath != null && b.canonicalPath != null && a.canonicalPath == b.canonicalPath) {
            return true
        }

        if (a.canonicalName != null && b.canonicalName != null) {
            return a.canonicalName == b.canonicalName
        }

        return false
    }

    private fun stripKnownExtension(fileName: String): String {
        val dotIndex = fileName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex == fileName.length - 1) return fileName
        val ext = fileName.substring(dotIndex + 1).lowercase(Locale.ROOT)
        return if (ext in KNOWN_EXTENSIONS) {
            fileName.substring(0, dotIndex)
        } else {
            fileName
        }
    }
}
