---
title: 建置與 Google Play 發布作業手冊
id: release
type: runbook
tags:
  - gradle
  - google-play
  - android-tv
  - firebase
  - release-checklist
updated: 2026-12-26
related:
  - overview.md
  - data-sources.md
  - privacy.md
  - ../CODING_STYLE.md
---

# 建置與 Google Play 發布作業手冊

> 說明：本手冊採長期維護格式，不記載特定發布版號或審查進度；實際版本號以 `app/build.gradle.kts` 為準，發布與審查狀態以 Google Play Console 為準。

## 1. 環境需求與常用指令

- **開發環境**：Android Studio Ladybug / Meerkat 以上、JDK 11+、Android SDK API 36（`minSdk = 24`、`targetSdk = 36`）。
- **常用指令**：

```bash
# 1. 準備環境變數（填入 YOUTUBE_API_KEY，勿提交 .env）
cp .env.example .env

# 2. 執行純 JVM 單元測試
./gradlew :app:testDebugUnitTest --tests com.example.ChapterParserTest \
  --tests com.example.AdaptiveLayoutSpecTest \
  --tests com.example.DualPaneFocusCoordinatorTest

# 3. 建置 Debug APK
./gradlew :app:assembleDebug

# 4. 建置正式上架 Release AAB（需先配置正式簽章環境變數）
./gradlew :app:bundleRelease
```

## 2. 必要設定檔與機密管理

| 項目 | 位置／來源 | 版控狀態 | 說明 |
| --- | --- | --- | --- |
| `YOUTUBE_API_KEY` | `.env` 或 AI Studio Secrets | **不進版控** | 編譯期由 Secrets Gradle Plugin 注入 `BuildConfig` |
| `app/google-services.json` | `app/google-services.json` | **納入版控** | Firebase Analytics / Crashlytics 必要設定檔 |
| 正式簽章 Keystore | `KEYSTORE_PATH` / `STORE_PASSWORD` / `KEY_PASSWORD` | **不進版控** | 由 `app/build.gradle.kts` `signingConfigs.release` 讀取 |
| Play 商店宣傳素材 | 本機／Play Console | **不進版控** | 截圖與置頂圖等商店素材不提交進 Git repo |

### AI Studio 同步 GitHub 後必做檢查

Google AI Studio 執行 GitHub 同步推送時，可能會自動刪除 `app/google-services.json`。每次推送完成後請務必確認 GitHub repo 內的 `app/google-services.json` 仍存在；若遭移除，請立即從 Git 歷史或本地備份還原並重新提交。

## 3. 版本號與套件名稱規則

- `applicationId` 固定為 `com.aistudio.resonteng.kxmzqr`，不可變更。
- 每次準備上傳新的 AAB 至 Play Console 前，於 `app/build.gradle.kts` 遞增 `versionCode` 並更新 `versionName`。
- 確保 Google Cloud Console 的 YouTube Data API v3 金鑰 Android 限制已登錄正確的套件名稱，以及 **Google Play App Signing 憑證** 與 **Upload Key / Debug 憑證** 的 SHA-1 指紋，避免安裝正式版後出現 API 權限錯誤。

## 4. 多裝置與 Android TV 發布檢核

- `AndroidManifest.xml` 須保留：
  - `android.hardware.touchscreen`（`required="false"`）
  - `android.software.leanback`（`required="false"`）
  - `android:banner="@drawable/tv_banner"`（`app/src/main/res/drawable-xhdpi/tv_banner.png`，640×360）
  - `LEANBACK_LAUNCHER` intent-filter
- `android:resizeableActivity="true"` 維持啟用，以支援平板、折疊機與 Chromebook 自由縮放視窗。
- 上架前確認：
  1. 手機直向單欄觸控與播放器正常。
  2. 平板／折疊展開／Chromebook 雙欄佈局與旋轉保活正常。
  3. Android TV 遙控器 D-pad 導覽（導覽列 ↔ 清單 ↔ 播放器控制 ↔ 章節 ↔ 分層返回）無死路。
  4. Play Console「資料安全性（Data Safety）」聲明與 `PRIVACY.md`、`docs/privacy.md` 完全一致。
