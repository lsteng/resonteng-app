package com.example.data.repository

import com.example.data.local.dao.BookmarkDao
import com.example.data.local.dao.PlaybackProgressDao
import com.example.data.local.entity.BookmarkEntity
import com.example.data.local.entity.PlaybackProgressEntity
import com.example.data.model.ContinueListeningItem
import com.example.data.model.VideoItem
import com.example.data.remote.VideoItemDto
import com.example.data.remote.YouTubeApiService
import com.example.data.remote.YouTubeConfig
import com.example.data.util.ChapterParser
import com.example.data.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

class MissingApiKeyException : IllegalStateException("YOUTUBE_API_KEY is not configured")

class YouTubeApiException(message: String, cause: Throwable? = null) : Exception(message, cause)

data class VideoPageResult(
    val videos: List<VideoItem>,
    val nextPageToken: String?
)

class VideoRepository(
    private val apiService: YouTubeApiService,
    private val progressDao: PlaybackProgressDao,
    private val bookmarkDao: BookmarkDao
) {
    private var cachedUploadsPlaylistId: String? = null
    private val videoCache = ConcurrentHashMap<String, VideoItem>()

    val continueListeningFlow: Flow<List<ContinueListeningItem>> =
        progressDao.observeRecentProgress(limit = 12).map { entities ->
            entities.map { entity ->
                val video = entity.toVideoItem()
                videoCache.putIfAbsent(video.videoId, video)
                ContinueListeningItem(
                    video = video,
                    positionSeconds = entity.positionSeconds,
                    lastPlayedAt = entity.lastPlayedAt,
                    isCompleted = entity.isCompleted
                )
            }
        }

    val allProgressMapFlow: Flow<Map<String, PlaybackProgressEntity>> =
        progressDao.observeAllProgress().map { list ->
            list.associateBy { it.videoId }
        }

    val bookmarksFlow: Flow<List<VideoItem>> =
        bookmarkDao.observeAllBookmarks().map { entities ->
            entities.map { entity ->
                val video = entity.toVideoItem()
                videoCache.putIfAbsent(video.videoId, video)
                video
            }
        }

    val bookmarkedIdsFlow: Flow<Set<String>> =
        bookmarkDao.observeBookmarkedIds().map { it.toSet() }

    fun observeIsBookmarked(videoId: String): Flow<Boolean> =
        bookmarkDao.observeIsBookmarked(videoId)

    suspend fun fetchChannelVideos(pageToken: String? = null): VideoPageResult {
        ensureApiKeyConfigured()
        return try {
            val uploadsPlaylistId = resolveUploadsPlaylistId()
            val playlistResponse = apiService.getPlaylistItems(
                playlistId = uploadsPlaylistId,
                maxResults = 25,
                pageToken = pageToken
            )
            val orderedIds = playlistResponse.items
                .mapNotNull { it.contentDetails?.videoId }
                .distinct()

            if (orderedIds.isEmpty()) {
                return VideoPageResult(emptyList(), null)
            }

            val detailedVideos = fetchVideoDetailsByIds(orderedIds)
            detailedVideos.forEach { videoCache[it.videoId] = it }

            VideoPageResult(
                videos = detailedVideos,
                nextPageToken = playlistResponse.nextPageToken
            )
        } catch (e: MissingApiKeyException) {
            throw e
        } catch (e: HttpException) {
            throw mapHttpException(e)
        } catch (e: IOException) {
            throw YouTubeApiException("無法連線至網路，請確認網路狀態後下拉重試。", e)
        } catch (e: Exception) {
            throw YouTubeApiException("讀取頻道資料時發生錯誤：${e.localizedMessage ?: "請稍後重試"}", e)
        }
    }

    suspend fun searchChannelVideos(query: String): List<VideoItem> {
        ensureApiKeyConfigured()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return try {
            val searchResponse = apiService.searchChannelVideos(query = trimmed)
            val orderedIds = searchResponse.items
                .mapNotNull { it.id?.videoId }
                .distinct()
            if (orderedIds.isEmpty()) return emptyList()
            val detailedVideos = fetchVideoDetailsByIds(orderedIds)
            detailedVideos.forEach { videoCache[it.videoId] = it }
            detailedVideos
        } catch (e: MissingApiKeyException) {
            throw e
        } catch (e: HttpException) {
            throw mapHttpException(e)
        } catch (e: IOException) {
            throw YouTubeApiException("搜尋時無法連線至網路，請稍後再試。", e)
        } catch (e: Exception) {
            throw YouTubeApiException("搜尋頻道失敗：${e.localizedMessage ?: "請稍後再試"}", e)
        }
    }

    suspend fun getVideoById(videoId: String): VideoItem? {
        videoCache[videoId]?.let { return it }

        progressDao.getProgressByVideoId(videoId)?.let { entity ->
            val video = entity.toVideoItem()
            videoCache[videoId] = video
            return video
        }

        bookmarkDao.getBookmarkById(videoId)?.let { entity ->
            val video = entity.toVideoItem()
            videoCache[videoId] = video
            return video
        }

        if (!YouTubeConfig.hasConfiguredApiKey()) return null

        return try {
            val fetched = fetchVideoDetailsByIds(listOf(videoId)).firstOrNull()
            if (fetched != null) {
                videoCache[videoId] = fetched
            }
            fetched
        } catch (_: Exception) {
            null
        }
    }

    suspend fun getSavedPositionSeconds(videoId: String): Int {
        val saved = progressDao.getProgressByVideoId(videoId) ?: return 0
        // If user already finished the episode, start from the beginning next time
        return if (saved.isCompleted) 0 else saved.positionSeconds
    }

    suspend fun savePlaybackProgress(
        video: VideoItem,
        positionSeconds: Int,
        durationSecondsOverride: Int = 0
    ) {
        val effectiveDuration = when {
            durationSecondsOverride > 0 -> durationSecondsOverride
            video.durationSeconds > 0 -> video.durationSeconds
            else -> 0
        }
        val clampedPos = positionSeconds.coerceAtLeast(0)
        // Consider completed when within the last 10 seconds of a video > 30s
        val isCompleted = effectiveDuration > 30 && clampedPos >= effectiveDuration - 10

        progressDao.upsertProgress(
            PlaybackProgressEntity(
                videoId = video.videoId,
                title = video.title,
                description = video.description,
                thumbnailUrl = video.thumbnailUrl,
                publishedAt = video.publishedAt,
                viewCount = video.viewCount,
                durationSeconds = effectiveDuration,
                positionSeconds = clampedPos,
                lastPlayedAt = System.currentTimeMillis(),
                isCompleted = isCompleted
            )
        )
    }

    suspend fun toggleBookmark(video: VideoItem): Boolean {
        val existing = bookmarkDao.getBookmarkById(video.videoId)
        return if (existing != null) {
            bookmarkDao.deleteBookmark(video.videoId)
            false
        } else {
            bookmarkDao.insertBookmark(video.toBookmarkEntity())
            true
        }
    }

    suspend fun addBookmark(video: VideoItem) {
        bookmarkDao.insertBookmark(video.toBookmarkEntity())
    }

    suspend fun removeBookmark(videoId: String) {
        bookmarkDao.deleteBookmark(videoId)
    }

    private suspend fun resolveUploadsPlaylistId(): String {
        cachedUploadsPlaylistId?.let { return it }
        return try {
            val channelResponse = apiService.getChannelDetails()
            val uploadsId = channelResponse.items
                .firstOrNull()
                ?.contentDetails
                ?.relatedPlaylists
                ?.uploads
                ?.takeIf { it.isNotBlank() }
                ?: YouTubeConfig.FALLBACK_UPLOADS_PLAYLIST_ID
            cachedUploadsPlaylistId = uploadsId
            uploadsId
        } catch (e: HttpException) {
            if (e.code() == 400 || e.code() == 403) throw e
            YouTubeConfig.FALLBACK_UPLOADS_PLAYLIST_ID
        } catch (_: Exception) {
            YouTubeConfig.FALLBACK_UPLOADS_PLAYLIST_ID
        }
    }

    private suspend fun fetchVideoDetailsByIds(orderedIds: List<String>): List<VideoItem> {
        val idChunks = orderedIds.chunked(50)
        val detailsById = mutableMapOf<String, VideoItem>()

        for (chunk in idChunks) {
            val response = apiService.getVideos(videoIds = chunk.joinToString(","))
            response.items.forEach { dto ->
                val item = dto.toDomainModel()
                if (item.videoId.isNotBlank()) {
                    detailsById[item.videoId] = item
                }
            }
        }

        return orderedIds.mapNotNull { detailsById[it] }
    }

    private fun ensureApiKeyConfigured() {
        if (!YouTubeConfig.hasConfiguredApiKey()) {
            throw MissingApiKeyException()
        }
    }

    private fun mapHttpException(e: HttpException): YouTubeApiException {
        return when (e.code()) {
            400 -> YouTubeApiException("YouTube API 金鑰格式不正確，請檢查 YOUTUBE_API_KEY 設定。", e)
            403 -> YouTubeApiException("YouTube API 權限不足或今日配額已用完，請確認金鑰已啟用 YouTube Data API v3。", e)
            404 -> YouTubeApiException("找不到 ResonTeng 頻道資料，請確認頻道 ID 設定。", e)
            else -> YouTubeApiException("YouTube 伺服器回應異常（錯誤碼 ${e.code()}），請稍後再試。", e)
        }
    }
}

private fun VideoItemDto.toDomainModel(): VideoItem {
    val snippet = this.snippet
    val durationSec = Formatters.parseIso8601Duration(this.contentDetails?.duration)
    val description = snippet?.description.orEmpty()
    return VideoItem(
        videoId = id,
        title = snippet?.title.orEmpty(),
        description = description,
        thumbnailUrl = snippet?.thumbnails?.bestUrl()
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg",
        publishedAt = snippet?.publishedAt.orEmpty(),
        viewCount = statistics?.viewCount?.toLongOrNull() ?: 0L,
        durationSeconds = durationSec,
        chapters = ChapterParser.parse(description, durationSec)
    )
}

private fun PlaybackProgressEntity.toVideoItem(): VideoItem {
    return VideoItem(
        videoId = videoId,
        title = title,
        description = description,
        thumbnailUrl = thumbnailUrl,
        publishedAt = publishedAt,
        viewCount = viewCount,
        durationSeconds = durationSeconds,
        chapters = ChapterParser.parse(description, durationSeconds)
    )
}

private fun BookmarkEntity.toVideoItem(): VideoItem {
    return VideoItem(
        videoId = videoId,
        title = title,
        description = description,
        thumbnailUrl = thumbnailUrl,
        publishedAt = publishedAt,
        viewCount = viewCount,
        durationSeconds = durationSeconds,
        chapters = ChapterParser.parse(description, durationSeconds)
    )
}

private fun VideoItem.toBookmarkEntity(): BookmarkEntity {
    return BookmarkEntity(
        videoId = videoId,
        title = title,
        description = description,
        thumbnailUrl = thumbnailUrl,
        publishedAt = publishedAt,
        viewCount = viewCount,
        durationSeconds = durationSeconds,
        savedAt = System.currentTimeMillis()
    )
}
