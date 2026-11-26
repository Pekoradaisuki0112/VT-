# 多平台直播追蹤器 (Android)

Chrome 擴充功能的 Android 移植版。功能與原版相同:
Holodex / Twitch / TwitCasting / YouTube RSS 直播偵測、聯動、即將開始、
每小時 05 分通知、10 分鐘快速模式、固定名單、點頭像開啟直播。

## 取得 APK(最簡單:GitHub Actions)
1. 在 GitHub 建一個新 repo,把這個資料夾全部內容上傳(含 `.github`)。
2. 到 repo 的 **Actions → Build APK → Run workflow**(push 也會自動跑)。
3. 完成後在該次執行頁面最下方 **Artifacts** 下載 `StreamTracker-apk`,解壓得 `app-debug.apk`,傳到手機安裝。

## 或用 Android Studio
開啟此資料夾 → 等 Gradle sync → Build → Build APK(s)。需要 JDK 17。

## 第一次使用
開啟 App → ⚙️ → 填入 Holodex / Twitch / TwitCasting 金鑰 → 返回按 🔄。
允許通知權限。部分手機(小米/OPPO/三星等)請把此 App 的電池設定改成「不限制」,否則背景排程可能被系統殺掉。
