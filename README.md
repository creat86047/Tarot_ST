# Tarot ST

一個離線塔羅抽牌與牌義瀏覽 Android App。使用者可選擇預設或自訂牌陣、逐張抽取並鎖定牌卡，查看正逆位解讀，並產生可複製或分享的 AI 解牌 Prompt。

## 功能

- 78 張偉特系結構牌庫：22 張大阿爾克那與 56 張小阿爾克那；每張小牌提供正逆位關鍵字與不同解讀。牌義資料位於 `app/src/main/assets/tarot_cards.json`。
- 每次抽牌都會洗牌並為牌卡隨機設定正位或逆位；抽出的牌不會重複。
- 單牌、三牌時間線、四要素、高塔五牌陣，或最多 78 張的自訂牌陣。
- 牌庫瀏覽頁顯示各牌正逆位關鍵字與牌義。
- 可選擇將可檢驗的預期、回看期限與事後結果記入本機歷史；原始預期在儲存後鎖定，且只能在期限後提交一次結果。
- 抽牌與報告由 `ViewModel` 管理，透過 `SavedStateHandle` 保存工作階段；設定頁以 instance state 保存輸入。
- 牌卡及占卜紀錄以 `Parcelable` 傳遞；系統重建工作階段時保留已抽牌順序與正逆位。
- 報告可產生、複製或分享 AI 解牌 Prompt，不會將占卜資料傳送至網路。

## 牌義資料與定位

- 牌庫 JSON 註明資料 schema、牌系結構與牌義內容來源說明，並在載入時檢查 78 張、22/56 張分類及四花色完整性。
- 目前繁體中文關鍵字與描述是本專案編寫的象徵性摘要，不是對某本經典牌義著作的逐字翻譯或引文；牌義內容本身也不能證明未來預測有效。
- Prompt 將抽到的牌／位置視為輸入資料，要求外部 AI 將牌義作為反思線索，表達不確定性，不保證事件、日期或他人意圖。
- 預測回看是使用者自填紀錄，不會上傳或自動評分，也不能單獨證明塔羅的預測能力；詳見 [`docs/PREDICTION_REVIEW.md`](docs/PREDICTION_REVIEW.md)。
- 詳見 [`docs/CARD_DATA.md`](docs/CARD_DATA.md)。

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

單元測試涵蓋洗牌牌庫的完整性、小阿爾克那牌義、資料資產結構、工作階段恢復、報告統計、預測回看狀態與 AI Prompt。儀器測試涵蓋 Parcelable round trip。

## 專案結構

- `app/src/main/java/com/example/tarot/data`：塔羅牌庫與洗牌。
- `app/src/main/java/com/example/tarot/model`：`TarotCard`、`TarotReading`。
- `app/src/main/java/com/example/tarot`：Activity、ViewBinding UI 與 RecyclerView adapters。
- `app/src/main/java/com/example/tarot/viewmodel`：抽牌工作階段及報告統計 / Prompt 邏輯。
- `app/src/main/res`：畫面、字串及自訂牌陣上限設定。

牌陣自訂上限可在 `app/src/main/res/values/integers.xml` 的 `custom_spread_max_cards` 調整；上限不應超過 78 張牌庫。

## 後續改造路線

牌義資料資產化、結構驗證、反思型 Prompt 與個人預測回看已完成。接續建議：

1. **外部模型可重現性**：若日後整合 AI，記錄供應商、模型版本與參數，否則相同牌陣的解讀可能無法重現。
2. **預測效度研究**：個人日誌只是探索工具；若要提出一般性預測主張，需另做預先登錄、盲評、基準比較與獨立重複的研究。
3. **發佈識別碼決策**：上架前由發佈者選擇唯一 namespace / applicationId；這會改變安裝識別，故不在此階段代選。
4. **Kotlin / Compose**：屬較大規模遷移，先等功能與設計穩定後再評估，不作為當前必要工作。

## 發佈前檢查

目前 `namespace` 與 `applicationId` 仍是範例值 `com.example.tarot`。正式上架前，請先確定發佈者擁有的唯一套件名稱，再一併更新 Gradle namespace/application ID、Java package、測試與 Manifest 引用。此版本先保留原識別碼，避免替發佈者預先決定 App 身分。
