package com.craftworks.music.data.di

import com.craftworks.music.data.remote.deezer.DeezerApiService
import com.craftworks.music.data.remote.deezer.createDeezerApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.jensklingenberg.ktorfit.Ktorfit
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DeezerModule {

    private const val DEEZER_BASE_URL = "https://api.deezer.com/"

    @Singleton
    @Provides
    fun provideDeezerApiService(): DeezerApiService {
        val client = HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                })
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 15000
                connectTimeoutMillis = 15000
            }
        }

        return Ktorfit.Builder()
            .baseUrl(DEEZER_BASE_URL)
            .httpClient(client)
            .build()
            .createDeezerApiService()
    }
}
