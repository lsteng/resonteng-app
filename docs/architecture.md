---
title: 系統架構與多裝置設計
id: architecture
type: architecture
tags:
  - mvvm
  - jetpack-compose
  - material3-adaptive
  - android-tv
  - d-pad-focus
updated: 2026-12-26
related:
  - overview.md
  - data-sources.md
  - ../CODING_STYLE.md
---

# 系統架構與多裝置設計

## 技術棧

- **語言與 UI**：Kotlin、Jetpack Compose（Material 3 + `material3-adaptive`）、單一 `MainActivity`
- **網路與序列化**：Retrofit 2、OkHttp 4、Moshi（KSP codegen）
- **圖片與影音**：Coil Compose、`android-youtube-player:core`
- **本機儲存**：AndroidX Room（KSP compiler）
- **分析與診斷**：Firebase BoM、`firebase-analytics`、`firebase-crashlytics`
- **建置設定**：Gradle Kotlin DSL + `gradle/libs.versions.toml` + Secrets Gradle Plugin + Google Services / Crashlytics 外掛

## 分層職責

| 層級 | 套件路徑 | 主要職責 |
| --- | --- | --- |
| 入口層 | `com.example.MainActivity` | 啟用深色 Edge-to-Edge、初始化 `VideoRepository`、於啟動時設定 Firebase `setUserId` |
| 遠端資料 | `com.example.data.remote` | YouTube Data API v3 介面、DTO、頻道設定與 OkHttp Android 簽章 Header 攔截器 |
| 本機資料 | `com.example.data.local` | Room `AppDatabase`（`resonteng_listen.db`）、`BookmarkDao`、`PlaybackProgressDao` 與 Entity |
| 儲存庫 | `com.example.data.repository` | `VideoRepository` 協調 API 分頁、搜尋、記憶體快取、章節解析與 Room 讀寫 |
| 工具層 | `com.example.data.util` | `ChapterParser`（多格式時間戳解析）與 `Formatters`（觀看數、日期、ISO-8601 時長格式化） |
| 狀態層 | `com.example.ui.viewmodel` | `HomeViewModel`、`BooklistViewModel`、`PlayerViewModel`（`StateFlow` 狀態與睡前定時協程） |
| 導覽與自適應 | `com.example.ui.navigation`、`com.example.ui.adaptive` | `ResonTengApp`、`AdaptiveShellScaffold`、`AdaptiveLayoutSpec`、`DualPaneFocusCoordinator` |
| 畫面與元件 | `com.example.ui.screens`、`com.example.ui.components` | 首頁、我的書單、播放頁（含空白詳細頁 `EmptyDetailPane`）與焦點互動卡片 |

## 多裝置自適應排版（Adaptive Layout）

`AdaptiveLayoutSpec` 依據 Material 3 Adaptive 的 `WindowSizeClass` 與 `BoxWithConstraints` 實測可用寬高動態切換版面，不依賴機型判斷：

- **導覽容器**：Compact 手機使用底部 `NavigationBar`；Medium／Expanded 視窗與 Android TV 使用側邊 `NavigationRail`。
- **雙欄門檻（`showTwoPane`）**：非 Compact 視窗且扣除導覽列與 overscan 後可用寬度 `>= 600.dp`（或 Android TV `>= 560.dp`）時啟用左清單／右播放器雙欄；窄分割視窗自動收合為單欄，避免按鈕截斷或擠壓。
- **Android TV 安全邊距**：透過 `detectTvDevice()` 偵測 TV 模式時，套用水平 `48.dp`、垂直 `27.dp` 的 overscan padding，並放大互動元件最小尺寸至 `56.dp`。
- **跨組態狀態保活**：
  - `MainActivity` 宣告 `android:configChanges` 處理旋轉與視窗尺寸變更。
  - `activeTab`、`selectedVideoId`、`isSinglePaneDetailOpen` 與 `LazyListState` 提升至 `ResonTengApp`。
  - 使用 `movableContentOf` 包裹 `PlayerScreen`，確保在手機直橫旋轉、折疊機開闔與分割畫面縮放時保留同一個 `YouTubePlayerView` 實例，不中斷播放與計時。

## 雙欄與 Android TV D-pad 焦點路徑

`DualPaneFocusCoordinator` 以 Compose Focus API（`FocusRequester`、`focusProperties`、`focusRestorer`、`focusGroup`）建立確定性導覽：

1. **初始焦點**：啟動進入雙欄／TV 模式後自動聚焦左欄「上次選取的書」或「第一本書」（錯誤／缺金鑰時聚焦重試按鈕），高對比 `3.5.dp` 琥珀外框與微幅放大。
2. **導覽列 ↔ 左欄清單**：左欄按「左鍵」進入 `NavigationRail` 對應分頁；上下切換「首頁／我的書單」，按「OK／右鍵」進入該頁首個或已選取的書籍。
3. **左欄清單 ↔ 右欄播放器控制區**：左欄上下選書（捲動自動跟隨焦點），按「OK」載入播放，按「右鍵」直達右欄播放器控制區（第一列：播放／暫停、-15s、+15s、上一章、下一章；第二列：睡前定時、收藏）。在控制區最左側按「左鍵」自動捲動並回到左欄目前選取的書。
4. **控制區 ↔ 章節清單**：在控制區第二列按「下鍵」進入章節清單；上下選章節並以「OK」跳轉，第一章按「上鍵」回控制區，任意章節按「左鍵」回左欄選取的書。
5. **WebView 防搶焦點**：TV 模式下封鎖 `YouTubePlayerView` 子節點焦點（`FOCUS_BLOCK_DESCENDANTS` 與 `canFocus = false`）。
6. **分層返回鍵（Back）**：`章節清單 → 播放器控制區 → 左欄選取的書 →（若在我的書單）首頁清單 → 最上層首頁按返回才離開 App`。

## 既有單元測試

- `ChapterParserTest.kt`：驗證各式說明欄時間戳格式與章節區間切分。
- `AdaptiveLayoutSpecTest.kt`：驗證手機、折疊機、平板、Chromebook、窄分割視窗與 TV 的單／雙欄及安全邊距判定。
- `DualPaneFocusCoordinatorTest.kt`：驗證左欄／右欄焦點優先級回退與 `FocusZone` 狀態切換。
