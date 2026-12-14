package com.example.data.remote

import com.example.BuildConfig

object YouTubeConfig {
    const val BASE_URL = "https://www.googleapis.com/youtube/v3/"
    const val CHANNEL_NAME = "ResonTeng"
    const val CHANNEL_HANDLE = "@resonteng"
    const val CHANNEL_ID = "UCpbZZWv8RJ1Q1vzYHvR_Oug"
    const val CHANNEL_URL = "https://www.youtube.com/@resonteng"

    // Standard YouTube uploads playlist ID derived from Channel ID (UC -> UU)
    const val FALLBACK_UPLOADS_PLAYLIST_ID = "UUpbZZWv8RJ1Q1vzYHvR_Oug"

    private const val PLACEHOLDER_KEY = "YOUR_YOUTUBE_API_KEY_HERE"

    val apiKey: String
        get() = BuildConfig.YOUTUBE_API_KEY.trim()

    fun hasConfiguredApiKey(): Boolean {
        return apiKey.isNotBlank() && apiKey != PLACEHOLDER_KEY
    }
}
