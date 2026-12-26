---
title: 資料來源與資料流說明
id: data-sources
type: reference
tags:
  - youtube-api
  - room
  - firebase-analytics
  - firebase-crashlytics
  - security
updated: 2026-12-26
related:
  - overview.md
  - architecture.md
  - privacy.md
  - release.md
---

# 資料來源與資料流說明

## 1. YouTube Data API v3（公開頻道中繼資料）

- **設定來源**：`app/src/main/java/com/example/data/remote/YouTubeConfig.kt`
  - `BASE_URL`：`https://www.googleapis.com/youtube/v3/`
  - `CHANNEL_ID`：`UCpbZZWv8RJ1Q1vzYHvR_Oug`（`ResonTeng` / `@resonteng`）
  - `FALLBACK_UPLOADS_PLAYLIST_ID`：`UUpbZZWv8RJ1Q1vzYHvR_Oug`
- **呼叫端點**（`YouTubeApiService.kt`）：
  - `GET channels`（`part=contentDetails`）：取得頻道上傳播放清單 ID。
  - `GET playlistItems`（`part=contentDetails,snippet`）：分頁抓取最新影片清單（每頁 25 筆）。
  - `GET videos`（`part=snippet,statistics,contentDetails`）：補齊完整說明欄、觀看數與 ISO-8601 片長，並交由 `ChapterParser` 解析章節時間戳。
  - `GET search`（`type=video&order=date`）：執行頻道內遠端關鍵字搜尋。
- **Android API Key 限制驗證**：
  - API Key 由 Secrets Gradle Plugin 讀取 `.env`（或 AI Studio Secrets）中的 `YOUTUBE_API_KEY` 注入 `BuildConfig.YOUTUBE_API_KEY`。
  - `YouTubeApiService.create(applicationContext)` 透過 OkHttp Interceptor 自動在每筆請求加上：
    - `X-Android-Package`：目前 App 套件名稱（`com.aistudio.resonteng.kxmzqr`）。
    - `X-Android-Cert`：以 `PackageManager` 動態讀取目前簽署憑證並計算 SHA-1（移除冒號之大寫十六進位字串，同時相容 API 28+ `GET_SIGNING_CERTIFICATES` 與 API 24–27 `GET_SIGNATURES`；若讀取失敗則略過此 header 不造成 crash）。

## 2. 官方 YouTube 播放器（影音播放）

- 採用 `com.pierfrancescosoffritti.androidyoutubeplayer:core` 封裝官方 YouTube IFrame Player API。
- 僅以 `videoId` 與續播秒數載入影片，畫面保持可見；不下載、不快取音訊或視訊串流，也不透過網頁爬蟲存取 YouTube。

## 3. 本機 Room 資料庫（`resonteng_listen.db`）

定義於 `app/src/main/java/com/example/data/local/AppDatabase.kt`（Schema version 1）：

- **`PlaybackProgressEntity`（`PlaybackProgressDao`）**：記錄影片中繼資料、目前播放秒數（`positionSeconds`）、最近播放時間（`lastPlayedAt`）與完聽標記（`isCompleted`），支援自動續播與首頁「繼續聽」區塊。
- **`BookmarkEntity`（`BookmarkDao`）**：記錄使用者加入「我的書單」的影片清單與收藏時間。
- 所有本機資料僅留存於裝置，無雲端同步或帳號綁定，解除安裝即清除。

## 4. Firebase Analytics 與 Crashlytics（遙測與當機診斷）

- **設定檔**：`app/google-services.json`（對應 Firebase 專案 `audiobookapp-4cf4b`、套件 `com.aistudio.resonteng.kxmzqr`，不進版控，CI 由 Secret 注入）。
- **初始化與使用者識別**：
  - 由 Google Services 外掛自動初始化 Firebase SDK。
  - `MainActivity.onCreate()` 透過 `runCatching` 讀取 `Settings.Secure.ANDROID_ID` **原始值**（不進行雜湊），分別設定至 `FirebaseAnalytics.setUserId(...)` 與 `FirebaseCrashlytics.setUserId(...)`。
- **事件範圍**：第一階段僅啟用自動事件收集、當機回報與 `setUserId`，無自訂事件埋點。
