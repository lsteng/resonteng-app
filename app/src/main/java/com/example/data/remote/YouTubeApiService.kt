package com.example.data.remote

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.squareup.moshi.Moshi
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.security.MessageDigest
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
        private const val HEADER_ANDROID_PACKAGE = "X-Android-Package"
        private const val HEADER_ANDROID_CERT = "X-Android-Cert"

        fun create(context: Context): YouTubeApiService {
            val appContext = context.applicationContext
            val packageName = appContext.packageName
            val certSha1 = getSigningCertSha1(appContext)

            val androidHeaderInterceptor = Interceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                    .header(HEADER_ANDROID_PACKAGE, packageName)
                if (!certSha1.isNullOrBlank()) {
                    requestBuilder.header(HEADER_ANDROID_CERT, certSha1)
                }
                chain.proceed(requestBuilder.build())
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(androidHeaderInterceptor)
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

        private fun getSigningCertSha1(context: Context): String? {
            return try {
                val pm = context.packageManager
                val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(
                            context.packageName,
                            PackageManager.PackageInfoFlags.of(
                                PackageManager.GET_SIGNING_CERTIFICATES.toLong()
                            )
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(
                            context.packageName,
                            PackageManager.GET_SIGNING_CERTIFICATES
                        )
                    }
                    val signingInfo = packageInfo.signingInfo
                    val signatures = when {
                        signingInfo == null -> null
                        signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                        else -> signingInfo.signingCertificateHistory
                    }
                    signatures?.firstOrNull()?.toByteArray()
                } else {
                    @Suppress("DEPRECATION")
                    val packageInfo = pm.getPackageInfo(
                        context.packageName,
                        PackageManager.GET_SIGNATURES
                    )
                    @Suppress("DEPRECATION")
                    packageInfo.signatures?.firstOrNull()?.toByteArray()
                }

                if (certBytes == null) {
                    null
                } else {
                    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
                    digest.joinToString(separator = "") { byte -> "%02X".format(byte) }
                }
            } catch (_: Exception) {
                null
            }
        }
    }
}
