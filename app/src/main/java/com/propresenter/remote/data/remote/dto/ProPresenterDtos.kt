package com.propresenter.remote.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VersionResponseDto(
    val name: String = "ProPresenter",
    val platform: String = "macOS",
    @SerialName("os_version") val osVersion: String = "",
    @SerialName("host_description") val hostDescription: String = "",
    @SerialName("api_version") val apiVersion: String = "v1"
)

@Serializable
data class IdentifierDto(
    val uuid: String = "",
    val name: String = "",
    val index: Int = 0
)

@Serializable
data class LibraryItemsResponseDto(
    val id: IdentifierDto = IdentifierDto(),
    val items: List<IdentifierDto> = emptyList()
)

@Serializable
data class PlaylistNodeDto(
    val id: IdentifierDto = IdentifierDto(),
    @SerialName("field_type") val fieldType: String = "playlist",
    val children: List<PlaylistNodeDto> = emptyList()
)

@Serializable
data class PlaylistPresentationInfoDto(
    @SerialName("presentation_uuid") val presentationUuid: String = "",
    @SerialName("arrangement_name") val arrangementName: String? = null,
    @SerialName("arrangement_uuid") val arrangementUuid: String? = null
)

@Serializable
data class PlaylistItemDto(
    val id: IdentifierDto = IdentifierDto(),
    val type: String = "presentation",
    @SerialName("presentation_info") val presentationInfo: PlaylistPresentationInfoDto? = null
)

@Serializable
data class PlaylistDetailResponseDto(
    val id: IdentifierDto = IdentifierDto(),
    val items: List<PlaylistItemDto> = emptyList()
)

@Serializable
data class SlideColorDto(
    val red: Float = 0f,
    val green: Float = 0f,
    val blue: Float = 0f,
    val alpha: Float = 1f
)

@Serializable
data class SlideDto(
    val enabled: Boolean = true,
    val notes: String = "",
    val text: String = "",
    val label: String = ""
)

@Serializable
data class SlideGroupDto(
    val name: String = "",
    val color: SlideColorDto? = null,
    val slides: List<SlideDto> = emptyList()
)

@Serializable
data class PresentationBodyDto(
    val id: IdentifierDto = IdentifierDto(),
    val groups: List<SlideGroupDto> = emptyList(),
    @SerialName("presentation_path") val presentationPath: String? = null
)

@Serializable
data class PresentationResponseDto(
    val presentation: PresentationBodyDto = PresentationBodyDto()
)

@Serializable
data class PresentationSlideIndexInnerDto(
    val index: Int = 0,
    @SerialName("presentation_id") val presentationId: IdentifierDto = IdentifierDto()
)

@Serializable
data class PresentationSlideIndexResponseDto(
    @SerialName("presentation_index") val presentationIndex: PresentationSlideIndexInnerDto? = null
)

@Serializable
data class LookDetailResponseDto(
    val id: IdentifierDto = IdentifierDto()
)
