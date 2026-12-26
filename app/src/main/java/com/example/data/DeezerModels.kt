package com.example.data

import android.net.Uri
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DeezerPlaylistResponse(
    val data: List<DeezerPlaylistDto>? = null,
    val total: Int? = null,
    val next: String? = null,
    val error: DeezerErrorDto? = null,
)

@JsonClass(generateAdapter = true)
data class DeezerErrorDto(
    val type: String? = null,
    val message: String? = null,
    val code: Int? = null,
)

@JsonClass(generateAdapter = true)
data class DeezerPlaylistDto(
    val id: Long? = null,
    val title: String? = null,
    @Json(name = "nb_tracks")
    val nbTracks: Int? = null,
    val link: String? = null,
    @Json(name = "picture_medium")
    val pictureMedium: String? = null,
    @Json(name = "picture_big")
    val pictureBig: String? = null,
    val user: DeezerUserDto? = null,
)

@JsonClass(generateAdapter = true)
data class DeezerUserDto(
    val name: String? = null,
)

data class PlaylistItem(
    val id: Long,
    val title: String,
    val nbTracks: Int,
    val link: String,
    val coverUrl: String,
    val creatorName: String?,
) {
    fun telegramBotUrl(): String =
        "https://t.me/DeezerMusicBot?text=${Uri.encode(link)}"
}

data class PlaylistPage(
    val items: List<PlaylistItem>,
    val total: Int,
    val hasMore: Boolean,
)

fun DeezerPlaylistDto.toDomainOrNull(): PlaylistItem? {
    val safeId = id ?: return null
    val safeLink = link?.trim().orEmpty()
    if (!safeLink.startsWith("https://") && !safeLink.startsWith("http://")) return null

    val safeTitle = title?.trim().orEmpty().ifEmpty { "Playlist" }
    val safeCover = pictureBig?.trim().takeUnless { it.isNullOrEmpty() }
        ?: pictureMedium?.trim().orEmpty()
    val safeCreator = user?.name?.trim().takeUnless { it.isNullOrEmpty() }

    return PlaylistItem(
        id = safeId,
        title = safeTitle,
        nbTracks = nbTracks ?: 0,
        link = safeLink,
        coverUrl = safeCover,
        creatorName = safeCreator,
    )
}
