package com.craftworks.music.data.repository

import android.util.Log
import com.craftworks.music.data.model.LibraryType
import com.craftworks.music.managers.DataRefreshManager
import com.craftworks.music.managers.MediaProviderManager
import javax.inject.Inject
import javax.inject.Singleton


@Singleton
class StarredRepository @Inject constructor() {
    suspend fun starItem(ids: List<String>, type: LibraryType): Boolean {
        val provider = MediaProviderManager.currentProvider.value
        if (provider == null) {
            Log.e("FAVORITE_DEBUG", "starItem($type) sin proveedor activo, no se puede sincronizar")
            return false
        }

        val success = provider.createFavorite(ids, type)
        Log.d("FAVORITE_DEBUG", "starItem($type) $ids -> $success")
        if (!success) return false

        ids.forEach { DataRefreshManager.notifyFavoriteChanged(it, true) }
        return true
    }

    suspend fun unStarItem(ids: List<String>, type: LibraryType): Boolean {
        val provider = MediaProviderManager.currentProvider.value
        if (provider == null) {
            Log.e("FAVORITE_DEBUG", "unStarItem($type) sin proveedor activo, no se puede sincronizar")
            return false
        }

        val success = provider.deleteFavorite(ids, type)
        Log.d("FAVORITE_DEBUG", "unStarItem($type) $ids -> $success")
        if (!success) return false

        ids.forEach { DataRefreshManager.notifyFavoriteChanged(it, false) }
        return true
    }
}