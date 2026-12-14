package com.example.data.remote

import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface YouTubeApiService {

    @GET("channels")
    suspend fun getChannelDetails(
        @Query("part") part: String = "contentDetails",
        @Query("id") channelId: String = YouTubeConfig.CHANNEL_ID,
        @Query("key") apiKey: String = YouTubeConfig.apiKey
    ): ChannelListResponse

    @GET("playlistItems")
    suspend fun getPlaylistItems(
        @Query("part") part: String = "contentDetails,snippet",
        @Query("playlistId") playlistId: String,
        @Query("maxResults") maxResults: Int = 25,
        @Query("pageToken") pageToken: String? = null,
        @Query("key") apiKey: String = YouTubeConfig.apiKey
    ): PlaylistItemsResponse

    @GET("videos")
    suspend fun getVideos(
        @Query("part") part: String = "snippet,statistics,contentDetails",
        @Query("id") videoIds: String,
        @Query("key") apiKey: String = YouTubeConfig.apiKey
    ): VideoListResponse

    @GET("search")
    suspend fun searchChannelVideos(
        @Query("part") part: String = "snippet",
        @Query("channelId") channelId: String = YouTubeConfig.CHANNEL_ID,
        @Query("q") query: String,
        @Query("type") type: String = "video",
        @Query("order") order: String = "date",
        @Query("maxResults") maxResults: Int = 25,
        @Query("key") apiKey: String = YouTubeConfig.apiKey
    ): SearchListResponse

    companion object {
        fun create(): YouTubeApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder().build()

            return Retrofit.Builder()
                .baseUrl(YouTubeConfig.BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(YouTubeApiService::class.java)
        }
    }
}
