---
title: R.T.聽書 專案總覽
id: overview
type: overview
tags:
  - android
  - audiobook
  - youtube
  - jetpack-compose
  - multi-device
updated: 2026-12-26
related:
  - architecture.md
  - data-sources.md
  - release.md
  - privacy.md
---

# R.T.聽書 專案總覽

## 產品定位

**R.T.聽書** 是專為 YouTube 頻道 **[ResonTeng](https://www.youtube.com/@resonteng)**（`@resonteng`，Channel ID：`UCpbZZWv8RJ1Q1vzYHvR_Oug`）打造的睡前中文聽書 Android App。針對每支約 8–12 分鐘、說明欄附章節時間戳的說書影片，提供低藍光深色大字介面、一鍵章節跳轉、睡前定時暫停、自動續播與本機書單收藏體驗。

## 識別資訊

- **App 顯示名稱**：`R.T.聽書`（`app/src/main/res/values/strings.xml`、`metadata.json`）
- **套件名稱（`applicationId`）**：`com.aistudio.resonteng.kxmzqr`（已固定，不可變更）
- **目標 YouTube 頻道**：`ResonTeng`（`@resonteng`），此為頻道名稱而非 App 名稱
- **無須登入／不含廣告**：不設會員系統、不投放廣告

## 核心功能

1. **聽書首頁與搜尋**
   - 透過 YouTube Data API v3 載入 ResonTeng 頻道最新說書影片（縮圖、標題、發布日期、觀看數、片長與解析出的章節數）。
   - 支援下拉更新（Pull-to-Refresh）、分頁載入更多、本地即時關鍵字過濾與頻道遠端搜尋。
   - **繼續聽區塊**：依最近播放紀錄顯示尚未聽完的說書與剩餘時間，點擊即從上次進度續播。
2. **官方 YouTube 播放器與章節導覽**
   - 嵌入官方 YouTube IFrame Player API 封裝元件（`android-youtube-player`），不抓取網頁、不下載或快取音訊。
   - 自動解析影片說明欄章節時間戳，高亮目前播放章節，點擊即可跳轉；無章節時間戳時顯示影片簡介。
   - 提供睡前大按鈕：播放／暫停、倒轉 15 秒、快轉 15 秒，以及雙欄模式下的上一章／下一章、睡前定時與收藏快捷鍵。
3. **睡前定時**
   - 支援 **15 / 30 / 45 / 60 分鐘** 快捷設定與即時倒數顯示。
   - 倒數歸零時自動暫停 YouTube 播放器並寫入最新播放秒數。
4. **自動續播與本機我的書單**
   - 以 Room 本機資料庫保存每支影片的播放進度與收藏書單；支援移出書單後的復原（Snackbar Undo）。
5. **睡前低亮度主題與多裝置支援**
   - 深曜石底色（`#0E0D0C`）搭配暖燭光琥珀（`#E2AD6C`）與大字行高排版（Lora + JetBrains Mono）。
   - 支援手機單欄、折疊機展開／平板／Chromebook 雙欄 List-Detail，以及 Android TV 遙控器 D-pad 焦點導覽（不含 Wear OS／Android XR）。
