package com.example.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface DeezerApiService {

    @GET("chart/{genreId}/playlists")
    suspend fun getChartPlaylists(
        @Path("genreId") genreId: Int = LATIN_MUSIC_GENRE_ID,
        @Query("limit") limit: Int = POPULAR_LIMIT,
    ): DeezerPlaylistResponse

    @GET("search/playlist")
    suspend fun searchPlaylists(
        @Query("q") query: String,
        @Query("limit") limit: Int = SEARCH_LIMIT,
        @Query("index") index: Int = 0,
    ): DeezerPlaylistResponse

    companion object {
        const val BASE_URL = "https://api.deezer.com/"
        const val LATIN_MUSIC_GENRE_ID = 197
        const val POPULAR_LIMIT = 12
        const val SEARCH_LIMIT = 24
        const val POPULAR_FALLBACK_QUERY = "top latino"
    }
}
