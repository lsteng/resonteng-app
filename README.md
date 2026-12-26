# R.T. 聽書 [![Android CI](https://github.com/lsteng/resonteng-app/actions/workflows/android.yml/badge.svg)](https://github.com/lsteng/resonteng-app/actions/workflows/android.yml)

[Google Play](https://play.google.com/store/apps/details?id=com.aistudio.resonteng.kxmzqr) · [GitHub](https://github.com/lsteng/resonteng-app) · [YouTube](https://www.youtube.com/@resonteng) · [作品入口](https://lsteng.github.io/) · [MIT License](LICENSE)

專為 YouTube 頻道 **[ResonTeng](https://www.youtube.com/@resonteng)** 打造的睡前中文聽書 Android App。以低亮度暖琥珀深色介面、大字排版、章節跳轉、睡前定時與自動續播為核心，設計符合 Google Play 與 YouTube API 服務條款，無須登入、不含廣告（內建 Firebase Analytics 與 Crashlytics 進行使用統計與當機診斷，詳見 [PRIVACY.md](PRIVACY.md)）。

---

## 主要功能

1. **聽書首頁（YouTube Data API v3）**
   - 自動取得 ResonTeng 頻道（Channel ID：`UCpbZZWv8RJ1Q1vzYHvR_Oug`）最新說書影片（縮圖、標題、發布日期、觀看數、片長、章節數）。
   - 支援**下拉更新**、分頁載入更多，以及**即時本地過濾 + 頻道遠端搜尋**。
   - **「繼續聽」橫向區塊**：自動呈現最近收聽的影片與剩餘時間，一鍵從上次聽到處續播。
2. **播放頁與章節導覽**
   - 採用官方 YouTube IFrame Player API 封裝播放器（`android-youtube-player`），**不抓取網頁、不下載也不快取音訊**。
   - 自動解析說明欄章節時間戳（支援 `00:00 標題`、`[02:15] 標題`、`02:15 - 標題`、`1:02:30 標題` 等常見格式），高亮目前播放章節，點擊即可即時跳轉。
   - 內建睡前大按鈕（倒轉 15 秒 / 播放暫停 / 快轉 15 秒）。
3. **睡前定時**
   - 提供 **15 / 30 / 45 / 60 分鐘** 快捷定時與即時倒數顯示。
   - 到時自動暫停 YouTube 播放器並儲存精確播放秒數。
4. **自動續播 & 本機我的書單**
   - 使用 Android **Room** 本機資料庫記錄每支影片的播放秒數與「我的書單」收藏清單。
   - 收藏與續播資料完全留在使用者裝置本機，**無帳號、無登入**。
5. **睡前低亮度深色設計**
   - 採用低藍光深曜石底色（`#0E0D0C`）搭配暖燭光琥珀點綴（`#E2AD6C`）與放大行高字體，減少夜間閱讀刺眼感。
   - 多裝置響應式排版（Material 3 Adaptive + Window Size Classes）：手機採單欄排版＋底部導覽列；折疊手機（展開）、平板與 Chromebook 使用 `NavigationRail` 與左清單／右播放器雙欄排版。旋轉、折疊／展開或分割畫面調整視窗大小時，保留播放狀態（播放／暫停、播放秒數、睡前定時與清單捲動位置），不中斷收聽。
   - Android TV 支援遙控器 D-pad 焦點導覽：左欄上下選書、右鍵進右欄播放器控制區、左鍵回清單目前選取的書、章節清單上下移動並以 OK 跳轉、返回鍵逐層退回（章節 → 播放器 → 清單 → 離開 App）；含 TV banner（`app/src/main/res/drawable-xhdpi/tv_banner.png`）與 `AndroidManifest.xml` 的 leanback launcher 宣告（`LEANBACK_LAUNCHER`）。

---

## 政策與合規設計

- **符合 YouTube API 服務條款**：透過官方 YouTube Data API v3 讀取公開中繼資料，並透過官方 YouTube IFrame Player 嵌入播放，畫面保持可見，不提供背景純音訊抽取、不下載或快取任何音訊/視訊檔案。
- **符合 Google Play 隱私與資料安全性揭露**：僅申請基本網路權限（`INTERNET`、`ACCESS_NETWORK_STATE`），不要求註冊登入、不含廣告；整合 **Firebase Analytics** 與 **Firebase Crashlytics** 用於穩定度與體驗改善，會處理裝置識別碼（`Android ID`）、當機紀錄、診斷資料、應用程式互動與依 IP 推估的大概位置，完整說明見 [PRIVACY.md](PRIVACY.md)。

---

## YouTube Data API v3 金鑰申請與設定

本專案透過 **Secrets Gradle Plugin** 在編譯時期讀取 `.env` 檔案中的 `YOUTUBE_API_KEY`（不會寫死於程式碼中，`.env` 亦已列入 `.gitignore`）。

### 步驟一：申請 YouTube Data API v3 金鑰
1. 前往 [Google Cloud Console](https://console.cloud.google.com/) 並建立新專案（或選擇既有專案）。
2. 在左側選單前往 **「API 和服務」 → 「程式庫」**，搜尋 **`YouTube Data API v3`** 並點擊 **「啟用」**。
3. 前往 **「API 和服務」 → 「憑證」**，點擊 **「建立憑證」 → 「API 金鑰」**。
4. **強烈建議設定金鑰限制**以保護配額：
   - **應用程式限制**：選擇「Android 應用程式」，填入本 App 的套件名稱（`applicationId`）與你的簽章憑證 SHA-1 指紋。
   - **API 限制**：僅勾選 **`YouTube Data API v3`**。

### 步驟二：填入 API 金鑰

- **在 Google AI Studio 中**：
  直接打開右側 **Secrets 面板**，新增鍵值 `YOUTUBE_API_KEY` 並貼上你的 API 金鑰即可。
- **在本地 Android Studio / GitHub 開發環境中**：
  1. 在專案根目錄複製 `.env.example` 為 `.env`：
     ```bash
     cp .env.example .env
     ```
  2. 編輯 `.env`，填入你的真實金鑰：
     ```properties
     YOUTUBE_API_KEY=AIzaSy你的真實金鑰...
     ```
  3. **請勿將 `.env` 提交到 GitHub**（`.gitignore` 已預設忽略 `.env`）。

> **安全提醒**：公開發行上架前，請務必於 Google Cloud Console 為 API 金鑰設定 Android 套件名稱 + SHA-1 限制與每日配額上限；若希望完全避免金鑰包含於 APK 中，建議改用後端 Proxy（例如 Cloud Functions / Cloud Run）代為呼叫 YouTube Data API v3。

---

## 建置與執行步驟

### 環境需求
- Android Studio Ladybug / Meerkat 或更新版本
- JDK 11 以上
- Android SDK API 36（`minSdk = 24`、`targetSdk = 36`）

### 建置指令
```bash
# 1. 設定 .env（填入 YOUTUBE_API_KEY）
cp .env.example .env

# 2. 執行單元測試（章節解析與格式工具）
./gradlew :app:testDebugUnitTest

# 3. 建置 Debug APK
./gradlew :app:assembleDebug

# 4. 上架 Google Play 前建置 Release AAB（需先設定正式簽章環境變數）
./gradlew :app:bundleRelease
```

---

## 專案結構

```text
app/src/main/java/com/example/
├── MainActivity.kt                        # 單一 Activity 入口，啟用深色 Edge-to-Edge
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt                 # Room 本機資料庫（僅存播放進度與書單中繼資料）
│   │   ├── dao/
│   │   │   ├── BookmarkDao.kt             # 我的書單 DAO
│   │   │   └── PlaybackProgressDao.kt     # 續播進度 DAO
│   │   └── entity/
│   │       ├── BookmarkEntity.kt
│   │       └── PlaybackProgressEntity.kt
│   ├── model/
│   │   └── VideoItem.kt                   # VideoItem / Chapter / ContinueListeningItem
│   ├── remote/
│   │   ├── YouTubeApiService.kt           # Retrofit YouTube Data API v3 介面
│   │   ├── YouTubeConfig.kt               # 頻道常數與 BuildConfig 金鑰讀取
│   │   └── YouTubeDtos.kt                 # Moshi JSON 資料模型
│   ├── repository/
│   │   └── VideoRepository.kt             # 協調 API、Room 與記憶體快取
│   └── util/
│       ├── ChapterParser.kt               # 說明欄章節時間戳解析器
│       └── Formatters.kt                  # 繁中觀看數、日期、ISO-8601 時長格式化
└── ui/
    ├── adaptive/
    │   ├── AdaptiveLayoutSpec.kt          # Material 3 Adaptive / Window Size Classes 佈局判定（單欄／雙欄／TV）
    │   └── DualPaneFocusCoordinator.kt    # 雙欄與 Android TV D-pad 焦點路徑協調
    ├── components/
    │   ├── AdaptiveFocus.kt               # 鍵盤／滑鼠 hover／TV D-pad 共用焦點樣式與行為
    │   └── EpisodeComponents.kt           # 繼續聽卡片、說書卡片、金鑰提示與錯誤元件
    ├── navigation/
    │   └── ResonTengApp.kt                # Navigation Compose 與響應式導覽列
    ├── preview/
    │   └── AdaptivePreviews.kt            # 多裝置（手機／折疊／平板／Chromebook／TV）Compose Preview
    ├── screens/
    │   ├── HomeScreen.kt                  # 首頁（搜尋、下拉更新、繼續聽、最新說書）
    │   ├── BooklistScreen.kt              # 我的書單（本機收藏）
    │   └── PlayerScreen.kt                # 官方 YouTube 播放器、章節跳轉、睡前定時
    ├── theme/
    │   ├── Color.kt                       # 睡前低亮度暖琥珀配色
    │   ├── Theme.kt                       # Material 3 深色主題
    │   └── Type.kt                        # 大字行高排版（Lora + JetBrains Mono）
    └── viewmodel/
        ├── HomeViewModel.kt
        ├── BooklistViewModel.kt
        └── PlayerViewModel.kt
```

其他重要資源與測試檔案：
- `app/google-services.json`：Firebase Analytics／Crashlytics 設定檔（納入版控）
- `app/src/main/res/drawable-xhdpi/tv_banner.png`：Android TV launcher banner
- `app/src/test/java/com/example/AdaptiveLayoutSpecTest.kt`：Adaptive 佈局判定單元測試
- `app/src/test/java/com/example/DualPaneFocusCoordinatorTest.kt`：雙欄焦點協調單元測試

---

## 文件索引

- **[CODING_STYLE.md](CODING_STYLE.md)**：Kotlin／Compose 開發規範、架構分層、Firebase `setUserId` 與版控／文件治理原則
- **[PRIVACY.md](PRIVACY.md)**：對外公開隱私權政策
- **專案知識包（`docs/`，Open Knowledge Format）**：
  - [docs/overview.md](docs/overview.md)：產品總覽與核心功能
  - [docs/architecture.md](docs/architecture.md)：系統架構、多裝置自適應排版與 Android TV D-pad 焦點設計
  - [docs/data-sources.md](docs/data-sources.md)：YouTube Data API v3、Room 與 Firebase 資料流說明
  - [docs/release.md](docs/release.md)：建置、簽章與 Google Play 發布檢核手冊
  - [docs/privacy.md](docs/privacy.md)：隱私權與 Google Play 資料安全性（Data Safety）對照

---

## 維護備忘

- **更換或新增頻道**：修改 `data/remote/YouTubeConfig.kt` 中的 `CHANNEL_ID` 與 `FALLBACK_UPLOADS_PLAYLIST_ID`。
- **套件名稱**：package／`applicationId` 已固定為 `com.aistudio.resonteng.kxmzqr`，不可更改（Google Cloud Console 的 API 金鑰 Android 限制亦以此套件名稱與簽章 SHA-1 設定）。
- **Firebase 設定檔與同步檢查**：`app/google-services.json` 納入版控；若透過 Google AI Studio 同步推送 GitHub，請於推送後確認該檔仍存在，若遭移除須立即還原。
- **版本與素材治理**：商店宣傳素材不納入 repo；本 README 不記載特定版號或審查狀態，實際版本以 `app/build.gradle.kts` 與 Play Console 為準。

## 開源授權

本專案以 [MIT License](LICENSE) 開源。第三方內容（影片等）之權利歸原權利人所有，不在本授權範圍內。

隱私權政策請見 [PRIVACY.md](PRIVACY.md)。

## google-services.json（本機與 CI）

`app/google-services.json` 不進版控（已列入 `.gitignore`）。Clone 後本機建置需自備該檔，放在 `app/google-services.json`；GitHub Actions CI 則由 repository secret `GOOGLE_SERVICES_JSON_B64`（該檔內容的 Base64）在建置前解碼注入。請勿提交該檔。
