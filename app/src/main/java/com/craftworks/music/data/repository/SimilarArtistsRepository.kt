package com.craftworks.music.data.repository

import androidx.media3.common.MediaItem
import com.craftworks.music.data.model.AlbumArtistListSort
import com.craftworks.music.data.model.MediaModel
import com.craftworks.music.data.model.MediaQuery
import com.craftworks.music.data.model.SortOrder
import com.craftworks.music.data.remote.deezer.DeezerApiService
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SimilarArtistsRepository @Inject constructor(
    private val deezerApiService: DeezerApiService,
    private val artistRepository: ArtistRepository
) {

    companion object {
        private const val MAX_RESULTS = 15
        private const val LOCAL_MATCH_LIMIT = 3
    }

    suspend fun getSimilarArtistsInLibrary(artistName: String): List<MediaModel.Artist> = coroutineScope {
        val name = artistName.trim()
        if (name.isBlank()) return@coroutineScope emptyList()

        val deezerArtistId = runCatching {
            deezerApiService.searchArtist(name).data.firstOrNull()?.id
        }.getOrNull() ?: return@coroutineScope emptyList()

        val relatedArtists = runCatching {
            deezerApiService.getRelatedArtists(deezerArtistId).data
        }.getOrDefault(emptyList())

        val results = LinkedHashMap<String, MediaModel.Artist>()

        for (candidate in relatedArtists) {
            if (results.size >= MAX_RESULTS) break

            val candidateName = candidate.name.trim()
            if (candidateName.isBlank() || candidateName.equals(name, ignoreCase = true)) continue

            val localMatches = runCatching {
                artistRepository.getArtists(
                    MediaQuery.AlbumArtistListQuery(
                        sortBy = AlbumArtistListSort.NAME,
                        sortOrder = SortOrder.ASC,
                        searchTerm = candidateName,
                        limit = LOCAL_MATCH_LIMIT,
                        startIndex = 0
                    )
                )
            }.getOrDefault(emptyList())

            val localArtist = localMatches.firstOrNull {
                it.name.equals(candidateName, ignoreCase = true)
            } ?: localMatches.firstOrNull {
                it.name.contains(candidateName, ignoreCase = true) ||
                        candidateName.contains(it.name, ignoreCase = true)
            } ?: continue

            results.putIfAbsent(localArtist.id, localArtist)
        }

        results.values.take(MAX_RESULTS)
    }

    suspend fun getSimilarArtistsInLibraryAsMediaItems(artistName: String): List<MediaItem> =
        getSimilarArtistsInLibrary(artistName).map { it.toMediaItem() }
}
