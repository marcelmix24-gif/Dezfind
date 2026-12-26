package com.example.data

import com.squareup.moshi.Moshi
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

class DeezerApiException(message: String) : IOException(message)

interface DeezerRepository {
    suspend fun getPopularLatinPlaylists(): Result<List<PlaylistItem>>
    suspend fun searchPlaylists(query: String, index: Int): Result<PlaylistPage>
}

class DefaultDeezerRepository(
    private val api: DeezerApiService = createDefaultService(),
) : DeezerRepository {

    override suspend fun getPopularLatinPlaylists(): Result<List<PlaylistItem>> = try {
        val chartResponse = api.getChartPlaylists(
            genreId = DeezerApiService.LATIN_MUSIC_GENRE_ID,
            limit = DeezerApiService.POPULAR_LIMIT,
        )
        chartResponse.error?.let {
            throw DeezerApiException(it.message ?: "Error al consultar Deezer")
        }

        val chartItems = chartResponse.data.orEmpty().mapNotNull { it.toDomainOrNull() }
        if (chartItems.isNotEmpty()) {
            Result.success(chartItems)
        } else {
            // Fallback identical to Findeezer HTML when genre chart returns empty
            val fallbackResponse = api.searchPlaylists(
                query = DeezerApiService.POPULAR_FALLBACK_QUERY,
                limit = DeezerApiService.POPULAR_LIMIT,
                index = 0,
            )
            fallbackResponse.error?.let {
                throw DeezerApiException(it.message ?: "Error al consultar Deezer")
            }
            Result.success(fallbackResponse.data.orEmpty().mapNotNull { it.toDomainOrNull() })
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun searchPlaylists(query: String, index: Int): Result<PlaylistPage> = try {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            Result.success(PlaylistPage(items = emptyList(), total = 0, hasMore = false))
        } else {
            val response = api.searchPlaylists(
                query = trimmed,
                limit = DeezerApiService.SEARCH_LIMIT,
                index = index.coerceAtLeast(0),
            )
            response.error?.let {
                throw DeezerApiException(it.message ?: "Error al buscar en Deezer")
            }

            val items = response.data.orEmpty().mapNotNull { it.toDomainOrNull() }
            val total = response.total ?: (index + items.size)
            val hasMore = !response.next.isNullOrBlank() && items.isNotEmpty()
            Result.success(PlaylistPage(items = items, total = total, hasMore = hasMore))
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        fun createDefaultService(): DeezerApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder().build()

            return Retrofit.Builder()
                .baseUrl(DeezerApiService.BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(DeezerApiService::class.java)
        }
    }
}
