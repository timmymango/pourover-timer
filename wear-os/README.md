# 手沖計時 · Wear OS（Pixel Watch 45mm）

這是 [`pourover-timer`](../index.html) 的 Wear OS 伴侶 App，專為 **Pixel Watch 45mm**（456×456 圓形 AMOLED、Wear OS 4/5）設計。只做手沖計時，不含相機／AR 錄影。

沖法與網頁版相同：

- **4:6 法**（20g / 300g / 每 45 秒一段）
- **肯亞 AA 4:6（goccio 版）**
- **雲南日曬三段式（前街版）**（最後一段「看水位開始」）

沖煮畫面會顯示悶蒸／第 N 段、累積目標水量、階段倒數、總時間，以及每段 **斷水** 後的整數秒數（與網頁版相同，不加 `s`）。

## 安裝到 Pixel Watch

除錯簽章 APK 可用手機上的 **Wear Installer 2**，或電腦 **Wireless ADB** 安裝。

### 方法 A：Wear Installer 2（建議，用 Android 手機）

1. 在手機安裝 [Wear Installer 2](https://play.google.com/store/apps/details?id=org.freepoc.wearinstaller2)。
2. 手錶開啟 **設定 → 系統 → 關於 → 版本號碼**，連點直到出現開發人員模式。
3. 手錶開啟 **設定 → 開發人員選項**：
   - 打開 **ADB 偵錯**
   - 打開 **透過 Wi-Fi 偵錯**
4. 確認手機與手錶在同一個 Wi-Fi。
5. 打開 Wear Installer 2，選手錶，選取 `pourover-timer-wear-pixelwatch45.apk` 並安裝。
6. 在手錶應用程式列表開啟 **手沖計時**。

### 方法 B：Wireless ADB（電腦）

1. 同樣打開手錶的 **ADB 偵錯** 與 **透過 Wi-Fi 偵錯**。
2. 在 **透過 Wi-Fi 偵錯** 畫面記下 IP 與連接埠，例如 `192.168.1.20:5555`。若畫面提供配對碼，先配對：

```bash
adb pair 192.168.1.20:PORT
adb connect 192.168.1.20:5555
adb devices
```

3. 安裝 APK：

```bash
adb install -r pourover-timer-wear-pixelwatch45.apk
```

4. 若出現 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`，先解除安裝再裝：

```bash
adb uninstall com.timmymango.pourover.wear
adb install pourover-timer-wear-pixelwatch45.apk
```

## 本機建置

需求：JDK 17+、Android SDK（platform 34、build-tools 34）。

```bash
cd wear-os
./gradlew assembleDebug testDebugUnitTest
```

產出：

`wear-os/app/build/outputs/apk/debug/app-debug.apk`

## 使用方式

1. 錶冠或滑動選擇沖法，點一下進入計時。
2. 按 **開始** 進入悶蒸。外圈進度環會依目前階段倒數；最後 5 秒轉為暖紅。
3. 注水結束按 **斷水**，該段開始以整數秒累計休息時間。
4. **暫停／繼續**、**下一段**、**重設** 都是大按鈕，方便濕手操作。
5. 震動預設開啟：倒數 5、3、2、1 秒短震；新一段開始雙震；沖煮完成為另一組長震。可隨時切換 **震動開／關**。
6. 計時進行中會保持螢幕喚醒；暫停、完成或離開後恢復省電。沖煮中右滑返回會先確認，避免誤觸離開。
