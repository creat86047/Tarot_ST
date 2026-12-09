# Tarot ST

一個離線塔羅抽牌與牌義瀏覽 Android App。使用者可選擇預設或自訂牌陣、逐張抽取並鎖定牌卡，查看正逆位解讀，並產生可複製或分享的 AI 解牌 Prompt。

## 功能

- 78 張傳統塔羅牌：22 張大阿爾克那與 56 張小阿爾克那；小阿爾克那逐牌提供正逆位關鍵字與不同解讀。
- 每次抽牌都會洗牌並為牌卡隨機設定正位或逆位；抽出的牌不會重複。
- 單牌、三牌時間線、四要素、高塔五牌陣，以及自訂牌陣（設定畫面目前最多 10 張）。
- 牌庫瀏覽頁顯示各牌正逆位關鍵字與牌義。
- 抽牌與報告由 `ViewModel` 管理，透過 `SavedStateHandle` 保存工作階段；設定頁以 instance state 保存輸入。
- 牌卡及占卜紀錄以 `Parcelable` 傳遞；系統重建工作階段時保留已抽牌順序與正逆位。
- 完成報告時會將占卜紀錄寫入本機 SQLite，可在歷史頁查看、刪除或清空。
- 報告可產生、複製或分享 AI 解牌 Prompt；App 不會自行將占卜資料傳送至網路，分享內容仍可能交由使用者選擇的其他 App 處理。
- 使用者可在設定頁切換日間／夜間模式，並以 12–16 sp 基準調整全 App 字體大小。
- 設定頁可切換兩副完整牌面，並開啟 78 張牌庫預覽。

## 建置

需求：Android Studio（含 Android SDK 37）及專案 wrapper 指定的 JDK toolchain。從專案根目錄執行：

```powershell
.\gradlew.bat assembleDebug
```

安裝在已連接的 Android 裝置或模擬器：

```powershell
.\gradlew.bat installDebug
```

## 測試

```powershell
.\gradlew.bat testDebugUnitTest
```

單元測試涵蓋洗牌牌庫的完整性、小阿爾克那牌義、工作階段恢復、報告統計，以及 AI Prompt 的內容與缺值處理。儀器測試涵蓋 Parcelable round trip。

## 專案結構

- `app/src/main/java/com/example/tarot/data`：塔羅牌庫與洗牌。
- `app/src/main/java/com/example/tarot/model`：`TarotCard`、`TarotReading`。
- `app/src/main/java/com/example/tarot`：Activity、ViewBinding UI 與 RecyclerView adapters。
- `app/src/main/java/com/example/tarot/viewmodel`：抽牌工作階段及報告統計 / Prompt 邏輯。
- `app/src/main/java/com/example/tarot/data/HistoryHelper.java`：本機 SQLite 占卜歷史紀錄。
- `app/src/main/res`：畫面、字串及自訂牌陣上限設定。

`custom_spread_max_cards` 設為 78，但目前設定畫面的加牌按鈕將自訂牌陣限制為 10 張；此設定與畫面實際上限尚未一致，詳見[優化建議報告](APP_OPTIMIZATION_REPORT.md)。

## 後續改造路線

本階段先把抽牌與報告的業務狀態從 Activity 移入 `ViewModel`，並以 `SavedStateHandle` 支援系統重建。接續建議：

1. **牌庫資料資產化**：把 78 張牌整理成 JSON / assets，加入 schema 驗證及資料完整性測試，讓牌義內容不必與洗牌邏輯耦合。
2. **占卜歷史資料層**：目前已用 SQLite 跨啟動保存歷史；若後續需要更易測試的資料存取、資料遷移或雲端同步，再評估抽出 repository 與改用 Room。
3. **發佈識別碼決策**：上架前由發佈者選擇唯一 namespace / applicationId；這會改變安裝識別，故不在此階段代選。
4. **Kotlin / Compose**：屬較大規模遷移，先等功能與設計穩定後再評估，不作為當前必要工作。

## 發佈前檢查

目前 `namespace` 與 `applicationId` 仍是範例值 `com.example.tarot`。正式上架前，請先確定發佈者擁有的唯一套件名稱，再一併更新 Gradle namespace/application ID、Java package、測試與 Manifest 引用。此版本先保留原識別碼，避免替發佈者預先決定 App 身分。

## 優化檢視

目前已知的文件／實作差異及產品優化建議，請參閱[塔羅占卜 App 優化建議報告](APP_OPTIMIZATION_REPORT.md)。
