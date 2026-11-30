package com.propresenter.remote.data.remote

import com.propresenter.remote.data.remote.dto.IdentifierDto
import com.propresenter.remote.data.remote.dto.LibraryItemsResponseDto
import com.propresenter.remote.data.remote.dto.LookDetailResponseDto
import com.propresenter.remote.data.remote.dto.PlaylistDetailResponseDto
import com.propresenter.remote.data.remote.dto.PlaylistNodeDto
import com.propresenter.remote.data.remote.dto.PresentationResponseDto
import com.propresenter.remote.data.remote.dto.PresentationSlideIndexResponseDto
import com.propresenter.remote.data.remote.dto.VersionResponseDto
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ProPresenterApiService {

    @GET("version")
    suspend fun getVersion(): Response<VersionResponseDto>

    @GET("v1/libraries")
    suspend fun getLibraries(): List<IdentifierDto>

    @GET("v1/library/{library_id}")
    suspend fun getLibraryItems(
        @Path("library_id") libraryId: String
    ): LibraryItemsResponseDto

    @GET("v1/playlists")
    suspend fun getPlaylists(): List<PlaylistNodeDto>

    @GET("v1/playlist/{playlist_id}")
    suspend fun getPlaylistDetail(
        @Path("playlist_id") playlistId: String
    ): PlaylistDetailResponseDto

    @GET("v1/presentation/{presentation_id}")
    suspend fun getPresentation(
        @Path("presentation_id") presentationId: String
    ): PresentationResponseDto

    @GET("v1/presentation/active")
    suspend fun getActivePresentation(): Response<PresentationResponseDto>

    @Headers("Accept: image/jpeg")
    @GET("v1/presentation/{presentation_id}/thumbnail/{index}")
    suspend fun getSlideThumbnail(
        @Path("presentation_id") presentationId: String,
        @Path("index") slideIndex: Int,
        @Query("quality") quality: Int = 720
    ): Response<ResponseBody>

    @GET("v1/presentation/slide_index")
    suspend fun getActiveSlideIndex(): Response<PresentationSlideIndexResponseDto>

    @GET("v1/presentation/active/trigger")
    suspend fun triggerActivePresentation(): Response<Unit>

    @GET("v1/presentation/active/next/trigger")
    suspend fun triggerNextSlide(): Response<Unit>

    @GET("v1/presentation/active/previous/trigger")
    suspend fun triggerPreviousSlide(): Response<Unit>

    @GET("v1/presentation/{presentation_id}/{index}/trigger")
    suspend fun triggerSlide(
        @Path("presentation_id") presentationId: String,
        @Path("index") slideIndex: Int
    ): Response<Unit>

    @GET("v1/clear/all")
    suspend fun clearAll(): Response<Unit>

    @GET("v1/status/audience_screens")
    suspend fun getAudienceScreensStatus(): Response<Boolean>

    @PUT("v1/status/audience_screens")
    suspend fun setAudienceScreensStatus(
        @Body enabled: Boolean
    ): Response<Unit>

    @GET("v1/status/stage_screens")
    suspend fun getStageScreensStatus(): Response<Boolean>

    @PUT("v1/status/stage_screens")
    suspend fun setStageScreensStatus(
        @Body enabled: Boolean
    ): Response<Unit>

    @GET("v1/looks")
    suspend fun getAudienceLooks(): List<IdentifierDto>

    @GET("v1/look/current")
    suspend fun getCurrentAudienceLook(): Response<LookDetailResponseDto>

    @GET("v1/look/{look_id}/trigger")
    suspend fun triggerAudienceLook(
        @Path("look_id") lookId: String
    ): Response<Unit>
}
