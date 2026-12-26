# CODING_STYLE.md — R.T.聽書 開發與維護規範

本文件整理 **R.T.聽書**（`com.aistudio.resonteng.kxmzqr`）專案的 Kotlin / Jetpack Compose 慣例、架構分層、資料來源、Firebase 整合與版本控制規範，供日常維護與協作參考。

---

## 1. Kotlin 與 Jetpack Compose 慣例

- **語言與 UI 框架**：全專案採用純 Kotlin 與 Jetpack Compose（Material 3），不新增 XML 畫面佈局。
- **主題與配色**：統一透過 `ResonTengTheme` 與 `MaterialTheme.colorScheme` / `MaterialTheme.typography` 取值，禁止於 Composable 內寫死十六進位色碼；維持睡前低亮度暖琥珀深色風格（`MidnightObsidian #0E0D0C`、`CandleAmber #E2AD6C`）。
- **狀態管理與相依注入**：
  - 採 MVVM 模式：`ViewModel` 暴露不可變 `StateFlow`，UI 以 `collectAsStateWithLifecycle()` 訂閱。
  - 使用單純 Constructor Injection 與 `ViewModelProvider.Factory`，不額外引入 Hilt／Dagger 等註解處理型 DI 框架。
  - 跨旋轉、折疊／展開與視窗縮放的狀態使用 `rememberSaveable`，並透過 `movableContentOf` 保活 `YouTubePlayerView`，避免切換單／雙欄時重啟播放。
- **Edge-to-Edge 與無障礙**：
  - `MainActivity` 啟用深色 `enableEdgeToEdge()`，畫面正確處理 `statusBarsPadding()`／`navigationBarsPadding()` 與 Android TV 安全邊距（水平 `48.dp`、垂直 `27.dp`）。
  - 所有互動元件 touch target 至少 `48.dp`（TV 模式 `56.dp`），圖片與圖示按鈕均須提供有意義的 `contentDescription`，主要互動元件須附 `snake_case` 的 `Modifier.testTag(...)`。
  - 所有使用者可見文案一律集中於 `app/src/main/res/values/strings.xml`（繁體中文），禁止在 Composable 內寫死 UI 文字。
- **多裝置排版與 TV D-pad 焦點**：
  - 透過 `AdaptiveLayoutSpec` 依據 `WindowSizeClass` 與實際可用寬高決定單欄／雙欄／TV 版面，不得寫死螢幕像素或依機型硬編碼判斷。
  - 雙欄與 Android TV 焦點導覽由 `DualPaneFocusCoordinator` 以 Compose Focus API（`FocusRequester`、`focusProperties`、`focusRestorer`、`focusGroup`）明確定義路徑。
  - 同一互動元件禁止同時套用 `.focusable()` 與 `.clickable()`（避免重複焦點節點）；TV 模式下須對 `YouTubePlayerView` 設定 `FOCUS_BLOCK_DESCENDANTS` 與 `canFocus = false`，防止 WebView 搶走遙控器焦點。
- **Gradle 與依賴管理**：
  - 所有相依套件與外掛版本統一集中於 `gradle/libs.versions.toml`，於 `.gradle.kts` 以 dot-notation 引用。
  - 未啟用的依賴維持註解狀態，避免無謂膨脹 APK／AAB 體積；不更動 `app/build.gradle.kts` 內既有的 `signingConfigs`。

---

## 2. 命名慣例

- **套件與識別碼**：
  - `namespace` 維持 `com.example`（保留既有原始碼目錄結構，不任意搬移）。
  - `applicationId` 固定為 `com.aistudio.resonteng.kxmzqr`，**不可更改**（Play 商店識別、Firebase 設定與 Google Cloud Console Android API Key 限制均綁定此值）。
- **App 名稱 vs. 頻道名稱**：
  - **App 顯示名稱**：`R.T.聽書`（定義於 `strings.xml` 的 `app_name` 與 `metadata.json`）。
  - **YouTube 頻道名稱／帳號**：`ResonTeng` / `@resonteng`（指涉頻道本身，非 App 名稱，調整 App 文案時勿誤改）。
- **程式碼與資源命名**：
  - 類別與 Composable 使用 `UpperCamelCase`，函式與變數使用 `lowerCamelCase`，常數使用 `UPPER_SNAKE_CASE`。
  - 畫面 Composable 拆分為有狀態入口（如 `HomeScreen`）與無狀態內容（如 `HomeScreenContent`），便於多裝置 Preview 與測試。
  - 資源檔依用途加前綴（`ic_`、`img_`、`tv_banner`）；字串 ID 依頁面分組（`nav_`、`home_`、`booklist_`、`player_`、`detail_`）。

---

## 3. 架構分層

```text
app/src/main/java/com/example/
├── MainActivity.kt              # 單一 Activity 入口：Edge-to-Edge、Repository 初始化、Firebase setUserId
├── data/
│   ├── remote/                  # YouTube Data API v3（Retrofit + Moshi + Android 簽章 Header Interceptor）
│   ├── local/                   # Room 本機資料庫（AppDatabase、DAO、Entity）
│   ├── model/                   # Domain 模型（VideoItem、Chapter、ContinueListeningItem）
│   ├── repository/              # VideoRepository（整合遠端 API、記憶體快取與本機 Room）
│   └── util/                    # ChapterParser、Formatters 純函式工具（對應單元測試）
└── ui/
    ├── adaptive/                # AdaptiveLayoutSpec 與 DualPaneFocusCoordinator
    ├── components/              # 共用卡片、狀態 Banner 與 AdaptiveFocus 焦點樣式
    ├── navigation/              # ResonTengApp 與 AdaptiveShellScaffold（單／雙欄外框與返回層級）
    ├── screens/                 # HomeScreen、BooklistScreen、PlayerScreen（含 EmptyDetailPane）
    ├── theme/                   # Color、Theme、Type（Lora + JetBrains Mono）
    ├── viewmodel/               # HomeViewModel、BooklistViewModel、PlayerViewModel
    └── preview/                 # 多裝置（手機／折疊／平板／Chromebook／TV）Compose Previews
```

---

## 4. 資料來源與合規原則

- **YouTube Data API v3**：
  - 僅讀取公開頻道與影片中繼資料，頻道常數集中於 `YouTubeConfig.kt`。
  - 透過 `YouTubeApiService.create(applicationContext)` 建立 OkHttpClient，自動為每個請求附上 `X-Android-Package`（套件名稱）與動態計算的 `X-Android-Cert`（簽章憑證 SHA-1 大寫無冒號十六進位字串），以通過 Android API Key 限制；取得憑證失敗時略過 header，不可造成 crash。
  - `YOUTUBE_API_KEY` 僅透過 `.env`（或 AI Studio Secrets）由 Secrets Gradle Plugin 注入 `BuildConfig`，嚴禁寫死在程式碼或提交 `.env`。
- **官方播放器**：
  - 使用 `android-youtube-player` 封裝官方 YouTube IFrame Player API，保持播放器畫面可見，**嚴禁 WebView 爬蟲、背景音訊抽取、下載或快取音視訊檔**。
- **本機儲存（Room）**：
  - 資料庫名稱 `resonteng_listen.db`，僅儲存 `PlaybackProgressEntity`（續播進度）與 `BookmarkEntity`（我的書單），無使用者帳號或雲端同步。

---

## 5. Firebase Analytics 與 Crashlytics 規範

- **使用者識別碼（`setUserId`）**：
  - 於 `MainActivity.onCreate()` 啟動時，讀取 `Settings.Secure.ANDROID_ID` **原始值**（**不做 SHA-256 或其他雜湊**，以與作者其他 App 維持一致的跨 App 裝置識別）。
  - 必須以 `runCatching` 包裹，僅在非空白時呼叫 `FirebaseAnalytics.getInstance(applicationContext).setUserId(androidId)` 與 `FirebaseCrashlytics.getInstance().setUserId(androidId)`，避免任何裝置環境異常影響啟動。
- **事件範圍與隱私同步**：
  - 第一階段僅啟用 Firebase Analytics 預設事件、Firebase Crashlytics 當機回報與 `setUserId`，不額外埋設自訂事件。
  - 未來若新增任何追蹤或診斷項目，須同步更新 `PRIVACY.md`、`docs/privacy.md` 與 Google Play Console 資料安全性（Data Safety）表單。

---

## 6. 版控、AI Studio 同步與文件治理

- **`app/google-services.json` 不進版控，CI 由 Secret 注入**：
  - `app/google-services.json` **不進 Git 版控**，已列入 `.gitignore`；CI 由 `GOOGLE_SERVICES_JSON_B64` Secret 注入，本機 clone 後需自備。
- **AI Studio 同步注意**： 不進版控；AI Studio 工作區原檔保留，CI 由  Secret 注入，請勿重新提交該檔。
- **機密檔案排除**：`.env`、`debug.keystore`、`*.jks` 與正式簽章密碼均不得不進版控，CI 由 Secret 注入。
- **商店素材不進 repo**：Google Play 商店截圖（手機／平板／Chromebook／TV）、Feature Graphic 等行銷宣傳素材不提交進 Git repo；僅將 App 實際載入的資源（adaptive launcher icon、`tv_banner.png`、UI 插畫與字型）置於 `app/src/main/res/`。
- **README 不寫版本號與審查狀態**：
  - `README.md` 與長期知識文件不記載特定發布版號或 Play Console 審查進度，避免每次送審造成文件失真。
  - 實際版本號以 `app/build.gradle.kts`（`versionCode`／`versionName`）為準；發布紀錄與審查狀態以 Play Console 與 GitHub Releases 為準。

## google-services.json（本機與 CI）

`app/google-services.json` 不進版控（已列入 `.gitignore`）。Clone 後本機建置需自備該檔，放在 `app/google-services.json`；GitHub Actions CI 則由 repository secret `GOOGLE_SERVICES_JSON_B64`（該檔內容的 Base64）在建置前解碼注入。請勿提交該檔。

## 文件同步更新

- 每次功能更新或修復，AI Studio 必須檢查 `README.md` 與 `docs/` 文件是否受影響，並同步更新受影響內容，確保文件與實際功能、行為及設定一致。
- `README.md` 與 `docs/` 文件不記載版本號或審查狀態。
