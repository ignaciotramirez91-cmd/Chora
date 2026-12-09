package com.craftworks.music.ui.viewmodels

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import com.craftworks.music.R
import com.craftworks.music.data.model.GenreListSort
import com.craftworks.music.data.model.MediaQuery
import com.craftworks.music.data.model.SongListSort
import com.craftworks.music.data.model.SortOrder
import com.craftworks.music.data.repository.SongRepository
import com.craftworks.music.managers.DataRefreshManager
import com.craftworks.music.managers.MediaProviderManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SmartPlaylist(
    val key: String,
    @StringRes val titleRes: Int = 0,
    @StringRes val subtitleRes: Int = 0,
    val query: MediaQuery.SongListQuery,
    val songs: List<MediaItem> = emptyList(),
    val titleText: String? = null,
    val subtitleText: String? = null
) {
    val coverUrl: String?
        get() = songs.firstOrNull()?.mediaMetadata?.artworkUri?.toString()

    fun resolvedTitle(context: android.content.Context): String =
        titleText ?: context.getString(titleRes)

    fun resolvedSubtitle(context: android.content.Context): String =
        subtitleText ?: context.getString(subtitleRes)
}

@HiltViewModel
class SmartPlaylistsViewModel @Inject constructor(
    private val songRepository: SongRepository
) : ViewModel() {

    companion object {
        const val FAVORITES_KEY = "favorites"
        const val GENRE_KEY_PREFIX = "genre_"
        private const val FAVORITES_LIMIT = 50
        private const val RECENT_LIMIT = 20
        private const val TOP_LIMIT = 100
        private const val RANDOM_LIMIT = 30
        private const val GENRE_LIMIT = 15
        private const val GENRE_SONGS_LIMIT = 100

        fun genreKey(genreName: String): String = GENRE_KEY_PREFIX + genreName
    }

    private val _playlists = MutableStateFlow(defaultSmartPlaylists())
    val playlists: StateFlow<List<SmartPlaylist>> = _playlists.asStateFlow()

    private val _genrePlaylists = MutableStateFlow<List<SmartPlaylist>>(emptyList())
    val genrePlaylists: StateFlow<List<SmartPlaylist>> = _genrePlaylists.asStateFlow()

    private val _isGenresLoading = MutableStateFlow(false)
    val isGenresLoading: StateFlow<Boolean> = _isGenresLoading.asStateFlow()

    private val _genreSongsPending = MutableStateFlow<Set<String>>(emptySet())
    val genreSongsPending: StateFlow<Set<String>> = _genreSongsPending.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var loadJob: Job? = null
    private var genresJob: Job? = null

    init {
        loadSmartPlaylists()
        loadGenres()

        viewModelScope.launch {
            DataRefreshManager.dataSourceChangedEvent.collect {
                loadSmartPlaylists()
                loadGenres()
            }
        }

        viewModelScope.launch {
            DataRefreshManager.favoriteChanges.collect {
                refreshFavorites()
            }
        }
    }

    fun findPlaylist(key: String): SmartPlaylist? =
        _playlists.value.firstOrNull { it.key == key }
            ?: _genrePlaylists.value.firstOrNull { it.key == key }

    fun loadGenres() {
        genresJob?.cancel()
        genresJob = viewModelScope.launch {
            _isGenresLoading.value = true
            try {
                val provider = MediaProviderManager.currentProvider.value
                if (provider == null) {
                    _genrePlaylists.value = emptyList()
                    return@launch
                }

                val genres = runCatching {
                    provider.getGenreList(
                        MediaQuery.GenreListQuery(
                            sortBy = GenreListSort.NAME,
                            sortOrder = SortOrder.ASC,
                            startIndex = 0
                        )
                    )
                }.getOrDefault(emptyList())
                    .take(GENRE_LIMIT)

                _genrePlaylists.value = genres.map { genre ->
                    SmartPlaylist(
                        key = genreKey(genre.name),
                        titleText = genre.name,
                        subtitleRes = R.string.smart_genre_subtitle,
                        query = MediaQuery.SongListQuery(
                            sortBy = SongListSort.NAME,
                            sortOrder = SortOrder.ASC,
                            genreIds = listOf(genre.id ?: genre.name),
                            limit = GENRE_SONGS_LIMIT,
                            startIndex = 0
                        )
                    )
                }
            } finally {
                _isGenresLoading.value = false
            }
        }
    }

    fun ensureSongsLoaded(key: String) {
        if (!key.startsWith(GENRE_KEY_PREFIX)) return

        val playlist = _genrePlaylists.value.firstOrNull { it.key == key } ?: return
        if (playlist.songs.isNotEmpty() || key in _genreSongsPending.value) return

        _genreSongsPending.value = _genreSongsPending.value + key

        viewModelScope.launch {
            try {
                val loaded = fetchSongs(playlist)
                _genrePlaylists.value = _genrePlaylists.value.map {
                    if (it.key == key) loaded else it
                }
            } finally {
                _genreSongsPending.value = _genreSongsPending.value - key
            }
        }
    }

    fun loadSmartPlaylists() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            try {
                val loaded = coroutineScope {
                    _playlists.value.map { playlist ->
                        async { fetchSongs(playlist) }
                    }.awaitAll()
                }
                _playlists.value = loaded
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun refreshFavorites() {
        viewModelScope.launch {
            val favorites = _playlists.value.firstOrNull { it.key == FAVORITES_KEY } ?: return@launch
            val refreshed = fetchSongs(favorites)
            _playlists.value = _playlists.value.map {
                if (it.key == FAVORITES_KEY) refreshed else it
            }
        }
    }

    private suspend fun fetchSongs(playlist: SmartPlaylist): SmartPlaylist {
        val songs = runCatching { songRepository.getSongs(playlist.query) }
            .getOrDefault(emptyList())
        return playlist.copy(songs = songs)
    }

    private fun defaultSmartPlaylists(): List<SmartPlaylist> = listOf(
        SmartPlaylist(
            key = FAVORITES_KEY,
            titleRes = R.string.smart_favorites_title,
            subtitleRes = R.string.smart_favorites_subtitle,
            query = MediaQuery.SongListQuery(
                sortBy = SongListSort.FAVORITE,
                sortOrder = SortOrder.DESC,
                favorite = true,
                limit = FAVORITES_LIMIT,
                startIndex = 0
            )
        ),
        SmartPlaylist(
            key = "recently_played",
            titleRes = R.string.smart_recently_played_title,
            subtitleRes = R.string.smart_recently_played_subtitle,
            query = MediaQuery.SongListQuery(
                sortBy = SongListSort.RECENTLY_PLAYED,
                sortOrder = SortOrder.DESC,
                limit = RECENT_LIMIT,
                startIndex = 0
            )
        ),
        SmartPlaylist(
            key = "most_played",
            titleRes = R.string.smart_most_played_title,
            subtitleRes = R.string.smart_most_played_subtitle,
            query = MediaQuery.SongListQuery(
                sortBy = SongListSort.PLAY_COUNT,
                sortOrder = SortOrder.DESC,
                limit = TOP_LIMIT,
                startIndex = 0
            )
        ),
        SmartPlaylist(
            key = "recently_added",
            titleRes = R.string.smart_recently_added_title,
            subtitleRes = R.string.smart_recently_added_subtitle,
            query = MediaQuery.SongListQuery(
                sortBy = SongListSort.RECENTLY_ADDED,
                sortOrder = SortOrder.DESC,
                limit = RECENT_LIMIT,
                startIndex = 0
            )
        ),
        SmartPlaylist(
            key = "random",
            titleRes = R.string.smart_random_title,
            subtitleRes = R.string.smart_random_subtitle,
            query = MediaQuery.SongListQuery(
                sortBy = SongListSort.RANDOM,
                sortOrder = SortOrder.ASC,
                limit = RANDOM_LIMIT,
                startIndex = 0
            )
        )
    )
}
