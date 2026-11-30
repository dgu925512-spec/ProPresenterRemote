package com.propresenter.remote.domain.model

data class ConnectionConfig(
    val host: String,
    val port: Int = 50001,
    val useTls: Boolean = false,
    val allowSelfSignedCerts: Boolean = true
) {
    val baseUrl: String
        get() {
            val scheme = if (useTls) "https" else "http"
            val trimmedHost = host.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
            return "$scheme://$trimmedHost:$port/"
        }
}

data class ServerInfo(
    val name: String,
    val platform: String,
    val osVersion: String,
    val hostDescription: String,
    val apiVersion: String
)

data class LibraryFolder(
    val uuid: String,
    val name: String,
    val index: Int
)

data class LibraryPresentationItem(
    val uuid: String,
    val name: String,
    val index: Int,
    val libraryUuid: String
)

data class PlaylistNode(
    val uuid: String,
    val name: String,
    val index: Int,
    val isGroup: Boolean,
    val children: List<PlaylistNode> = emptyList()
)

data class PlaylistEntry(
    val uuid: String,
    val name: String,
    val index: Int,
    val itemType: String,
    val presentationUuid: String?,
    val presentationName: String?
)

data class SlideItem(
    val index: Int,
    val label: String,
    val text: String,
    val notes: String,
    val groupName: String,
    val groupColorHex: String?,
    val enabled: Boolean
)

data class PresentationDetail(
    val uuid: String,
    val name: String,
    val presentationPath: String?,
    val slides: List<SlideItem>
)

data class AudienceLook(
    val uuid: String,
    val name: String,
    val index: Int
)

data class LivePlaybackStatus(
    val activePresentationUuid: String?,
    val activePresentationName: String?,
    val activePresentationPath: String?,
    val activeSlideIndex: Int?,
    val audienceScreensEnabled: Boolean,
    val stageScreensEnabled: Boolean,
    val currentLookUuid: String?
)
