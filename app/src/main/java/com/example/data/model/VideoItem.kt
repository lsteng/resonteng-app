package com.example.data.model

data class Chapter(
    val index: Int,
    val title: String,
    val startSeconds: Int,
    val endSeconds: Int? = null
)

data class VideoItem(
    val videoId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val viewCount: Long,
    val durationSeconds: Int,
    val chapters: List<Chapter>
)

data class ContinueListeningItem(
    val video: VideoItem,
    val positionSeconds: Int,
    val lastPlayedAt: Long,
    val isCompleted: Boolean
) {
    val progressFraction: Float
        get() = if (video.durationSeconds > 0) {
            (positionSeconds.toFloat() / video.durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val remainingSeconds: Int
        get() = (video.durationSeconds - positionSeconds).coerceAtLeast(0)
}
