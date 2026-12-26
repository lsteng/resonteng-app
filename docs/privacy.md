---
title: 隱私權與 Google Play 資料安全性對應說明
id: privacy
type: policy
tags:
  - privacy
  - data-safety
  - google-play
  - firebase
  - youtube-tos
updated: 2026-12-26
related:
  - ../PRIVACY.md
  - data-sources.md
  - release.md
---

# 隱私權與 Google Play 資料安全性對應說明

本文件為專案內部知識整理，供維護與填寫 Google Play Console「資料安全性（Data Safety）」表單對照；對外公開之正式隱私權政策請以根目錄 [`PRIVACY.md`](../PRIVACY.md) 為準。

## 1. 權限最小化

`app/src/main/AndroidManifest.xml` 僅宣告兩項基本網路權限，不請求任何危險權限（不存取定位、相機、麥克風、聯絡人或外部儲存空間）：

- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`

## 2. 本機資料與無帳號設計

- 不要求註冊或登入，不要求使用者輸入姓名、電子郵件、電話、聯絡人或精確位置，亦不包含任何廣告。
- 我的書單（`BookmarkEntity`）與續播進度（`PlaybackProgressEntity`）僅儲存於裝置本機 Room 資料庫（`resonteng_listen.db`），不上傳至開發者伺服器；解除安裝 App 即清除。

## 3. Firebase Analytics 與 Crashlytics 資料揭露對照

為維護 App 穩定度與改善使用體驗，本 App 整合了 Google Analytics for Firebase（Firebase Analytics）與 Firebase Crashlytics（目前僅啟用預設收集、當機回報與 `setUserId`，不含自訂事件）。對應 Google Play 資料安全性類別如下：

| Play Data Safety 類別 | 具體項目 | 來源／用途 |
| --- | --- | --- |
| 裝置或其他識別碼 | `Android ID`（`Settings.Secure.ANDROID_ID` 原始值） | `MainActivity` 啟動時設為 Analytics 與 Crashlytics `userId`，用於跨工作階段匿名統計與關聯當機報告 |
| 應用程式資訊和效能 | 當機紀錄、診斷資料 | Firebase Crashlytics 收集堆疊追蹤、裝置型號、系統與 App 版本等穩定度診斷資訊 |
| 應用程式活動 | 應用程式互動 | Firebase Analytics 自動收集啟動、畫面瀏覽與基本互動事件 |
| 位置資訊 | 大概位置 | 由網路連線 IP 推估國家／地區或城市層級位置（不存取 GPS 精確位置） |

- 上述資料皆透過加密連線傳輸，並由 Google／Firebase 依其隱私權政策處理（`https://firebase.google.com/support/privacy`）。
- 文件與 App 介面文案一律避免使用「完全不收集任何資料」等絕對化表述，以確保與實作及 Play Data Safety 聲明一致。

## 4. YouTube API 與官方播放器合規

- 透過官方 YouTube Data API v3 讀取公開中繼資料，並以官方 YouTube IFrame Player 嵌入播放，畫面保持可見，不提供下載、快取或背景純音訊抽取。
- 連線至 YouTube 服務時，Google／YouTube 依其隱私權政策（`https://policies.google.com/privacy`）處理必要連線資訊。
