package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Stores local playback progress (resume timestamp) and display metadata only.
 * No audio or video streams are ever downloaded or cached.
 */
@Entity(tableName = "playback_progress")
data class PlaybackProgressEntity(
    @PrimaryKey val videoId: String,
    val title: String,
    val description: String,
    val thumbnailUrl: String,
    val publishedAt: String,
    val viewCount: Long,
    val durationSeconds: Int,
    val positionSeconds: Int,
    val lastPlayedAt: Long,
    val isCompleted: Boolean
)
