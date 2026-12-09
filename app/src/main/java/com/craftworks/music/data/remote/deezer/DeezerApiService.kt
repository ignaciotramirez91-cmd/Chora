package com.craftworks.music.data.remote.deezer

import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

interface DeezerApiService {

    @GET("search/artist")
    suspend fun searchArtist(
        @Query("q") name: String
    ): DeezerSearchResponse

    @GET("artist/{id}/related")
    suspend fun getRelatedArtists(
        @Path("id") id: Long
    ): DeezerRelatedResponse
}

@Serializable
data class DeezerSearchResponse(
    val data: List<DeezerArtist> = emptyList(),
    val total: Int? = null
)

@Serializable
data class DeezerRelatedResponse(
    val data: List<DeezerArtist> = emptyList(),
    val total: Int? = null
)

@Serializable
data class DeezerArtist(
    val id: Long,
    val name: String,
    @SerialName("picture_medium")
    val pictureMedium: String? = null,
    @SerialName("nb_fan")
    val nbFan: Int? = null
)
