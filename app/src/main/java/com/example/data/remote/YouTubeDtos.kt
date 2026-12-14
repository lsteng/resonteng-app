package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ChannelListResponse(
    @Json(name = "items") val items: List<ChannelItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ChannelItemDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "contentDetails") val contentDetails: ChannelContentDetailsDto? = null
)

@JsonClass(generateAdapter = true)
data class ChannelContentDetailsDto(
    @Json(name = "relatedPlaylists") val relatedPlaylists: RelatedPlaylistsDto? = null
)

@JsonClass(generateAdapter = true)
data class RelatedPlaylistsDto(
    @Json(name = "uploads") val uploads: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistItemsResponse(
    @Json(name = "nextPageToken") val nextPageToken: String? = null,
    @Json(name = "items") val items: List<PlaylistItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class PlaylistItemDto(
    @Json(name = "contentDetails") val contentDetails: PlaylistItemContentDetailsDto? = null,
    @Json(name = "snippet") val snippet: VideoSnippetDto? = null
)

@JsonClass(generateAdapter = true)
data class PlaylistItemContentDetailsDto(
    @Json(name = "videoId") val videoId: String? = null,
    @Json(name = "videoPublishedAt") val videoPublishedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SearchListResponse(
    @Json(name = "nextPageToken") val nextPageToken: String? = null,
    @Json(name = "items") val items: List<SearchItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SearchItemDto(
    @Json(name = "id") val id: SearchItemIdDto? = null
)

@JsonClass(generateAdapter = true)
data class SearchItemIdDto(
    @Json(name = "videoId") val videoId: String? = null
)

@JsonClass(generateAdapter = true)
data class VideoListResponse(
    @Json(name = "items") val items: List<VideoItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VideoItemDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "snippet") val snippet: VideoSnippetDto? = null,
    @Json(name = "statistics") val statistics: VideoStatisticsDto? = null,
    @Json(name = "contentDetails") val contentDetails: VideoContentDetailsDto? = null
)

@JsonClass(generateAdapter = true)
data class VideoSnippetDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "description") val description: String = "",
    @Json(name = "publishedAt") val publishedAt: String = "",
    @Json(name = "thumbnails") val thumbnails: ThumbnailsDto? = null
)

@JsonClass(generateAdapter = true)
data class ThumbnailsDto(
    @Json(name = "maxres") val maxres: ThumbnailDto? = null,
    @Json(name = "standard") val standard: ThumbnailDto? = null,
    @Json(name = "high") val high: ThumbnailDto? = null,
    @Json(name = "medium") val medium: ThumbnailDto? = null,
    @Json(name = "default") val default: ThumbnailDto? = null
) {
    fun bestUrl(): String {
        return high?.url
            ?: standard?.url
            ?: maxres?.url
            ?: medium?.url
            ?: default?.url
            ?: ""
    }
}

@JsonClass(generateAdapter = true)
data class ThumbnailDto(
    @Json(name = "url") val url: String = ""
)

@JsonClass(generateAdapter = true)
data class VideoStatisticsDto(
    @Json(name = "viewCount") val viewCount: String? = null
)

@JsonClass(generateAdapter = true)
data class VideoContentDetailsDto(
    @Json(name = "duration") val duration: String? = null
)
