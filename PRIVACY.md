# R.T.聽書 隱私權政策

最後更新：2026-12-23

「R.T.聽書」由 Reson Teng 開發。本 App 不要求註冊或登入，不要求您輸入姓名、電子郵件、電話、聯絡人或精確位置，也不包含廣告。為維護 App 穩定度與改善使用體驗，本 App 整合了 Google Analytics for Firebase（Firebase Analytics）與 Firebase Crashlytics，僅用於匿名統計與當機診斷。

## 資料處理方式

- **本機儲存**：收藏書單、播放進度與偏好設定僅儲存在您的裝置本機，不會上傳至開發者自建伺服器；刪除 App 即會清除本機資料。
- **Firebase Analytics 與 Firebase Crashlytics（分析與當機診斷）**：
  - **裝置或其他識別碼（Android ID）**：App 啟動時會讀取裝置的 `Android ID` 並設為匿名使用者識別碼，用於統計跨工作階段的使用狀況與關聯當機報告。
  - **當機紀錄與診斷資料**：當機堆疊追蹤、裝置型號、作業系統版本、App 版本與效能診斷資訊。
  - **應用程式互動**：App 啟動、畫面瀏覽與基本操作互動資料。
  - **大概位置**：依網路連線 IP 推估的國家／地區或城市層級大概位置（不請求也不存取 GPS 精確位置）。
  - 上述資料透過加密連線傳送，並由 Google／Firebase 依其隱私權與安全政策處理：https://firebase.google.com/support/privacy
- **YouTube Data API 與官方播放器**：App 會連線至 YouTube Data API 與 YouTube 官方播放器，以取得 ResonTeng 頻道的影片清單、縮圖與播放內容。此連線會使 Google／YouTube 依其隱私權政策處理必要的網路資訊（例如 IP 位址與裝置資訊）：https://policies.google.com/privacy

## 聯絡方式

如有隱私權相關問題，請聯絡 reson.teng@gmail.com，或透過 GitHub 專案 Issues：https://github.com/lsteng/resonteng-app/issues