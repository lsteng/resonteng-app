package com.example

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.local.AppDatabase
import com.example.data.remote.YouTubeApiService
import com.example.data.repository.VideoRepository
import com.example.ui.navigation.ResonTengApp
import com.example.ui.theme.ResonTengTheme
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

class MainActivity : ComponentActivity() {

    private val repository: VideoRepository by lazy {
        val db = AppDatabase.getInstance(applicationContext)
        VideoRepository(
            apiService = YouTubeApiService.create(applicationContext),
            progressDao = db.playbackProgressDao(),
            bookmarkDao = db.bookmarkDao()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initializeFirebaseUserId()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            ResonTengTheme {
                ResonTengApp(repository = repository)
            }
        }
    }

    @SuppressLint("HardwareIds")
    private fun initializeFirebaseUserId() {
        runCatching {
            val androidId = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ANDROID_ID
            )
            if (!androidId.isNullOrBlank()) {
                FirebaseAnalytics.getInstance(applicationContext).setUserId(androidId)
                FirebaseCrashlytics.getInstance().setUserId(androidId)
            }
        }
    }
}
