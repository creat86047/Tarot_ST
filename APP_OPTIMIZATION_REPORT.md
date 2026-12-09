# 塔羅占卜 App 優化建議報告

檢視日期：2026-12-09  
範圍：Android 專案文件與靜態程式碼檢視；未連接裝置進行操作或視覺驗收。

## 摘要

App 已具備完整抽牌、牌義瀏覽、報告匯出及本機歷史紀錄等主要功能。近期最值得先處理的是文件與實際行為不一致，以及讓使用者更清楚掌握紀錄保存和分享範圍。其次可改善自訂牌陣上限、重複保存風險和解牌 Prompt 的中立性。

## 優先處理

### P1 — 統一自訂牌陣的上限

- **現況：** `custom_spread_max_cards` 設為 78，但設定頁加牌按鈕以 `customCount < 10` 封頂；README 原先描述可自訂最多 78 張。
- **影響：** 使用者無法使用文件宣稱的數量，資源設定也沒有控制實際畫面行為。
- **建議：** 先決定產品上限。如果目標是支援最多 78 張，讓畫面讀取既有 integer resource，並保留不超過牌庫數量的驗證；如果產品只打算支援 10 張，則將資源值和文件一起改為 10。
- **證據：** [SetupActivity.java](app/src/main/java/com/example/tarot/SetupActivity.java)、[integers.xml](app/src/main/res/values/integers.xml)。

### P1 — 在複製／分享操作附近提示資料流向

- **現況：** README 與首次使用／說明對話框已說明紀錄保存在本機、App 不會自行連接 AI，並提醒外部服務依其政策處理貼上的內容。複製或分享的 Prompt 仍可能包含問題與抽牌結果；目前提示主要放在說明中，未緊鄰複製／分享按鈕。
- **影響：** 使用者操作複製或分享時，可能忽略內容會交給外部 App；歷史紀錄則會在報告建立時自動保存。
- **建議：** 在報告頁複製／分享按鈕附近加上簡短提示，並考慮提供停用自動保存的選項。
- **證據：** [ReportActivity.java](app/src/main/java/com/example/tarot/ReportActivity.java)、[HistoryHelper.java](app/src/main/java/com/example/tarot/data/HistoryHelper.java)、[BaseActivity.java](app/src/main/java/com/example/tarot/BaseActivity.java)。

## 後續改善

### P2 — 避免同一筆占卜重複寫入歷史

- **現況：** 報告畫面每次建立時，只要不是從歷史頁開啟，就會呼叫 `saveReading`；資料表沒有唯一識別或去重限制。
- **影響：** 報告頁因系統重建或再次開啟而重新建立時，可能出現重複紀錄。儲存失敗時回傳值也未由畫面檢查。
- **建議：** 將「完成占卜並保存」設計成一次性操作，或以占卜識別碼／時間戳建立可去重的寫入；同時向使用者回報保存失敗，不要默默忽略。
- **證據：** [ReportActivity.java](app/src/main/java/com/example/tarot/ReportActivity.java)、[HistoryHelper.java](app/src/main/java/com/example/tarot/data/HistoryHelper.java)。

### P2 — 讓 AI Prompt 避免預設牌陣一定涉及「高塔」

- **現況：** Prompt 要求特別分析「高塔（Tower）」般的突破，即使抽牌結果沒有高塔牌，且使用者選的牌陣也未必是高塔牌陣。
- **影響：** 可能引導外部 AI 過度套用特定主題，使解讀偏離實際問題或抽牌內容。
- **建議：** 改成依實際牌面與牌陣提供整體分析；只有出現高塔牌或使用者選擇相關牌陣時，才加入對應的特別解讀指引。
- **證據：** [TarotReading.java](app/src/main/java/com/example/tarot/model/TarotReading.java)。

### P3 — 改善長牌陣的瀏覽效率與可及性

- **現況：** 抽牌與報告使用直向牌卡清單；每張牌義在清單中最多顯示三行，完整內容需另行點開。歷史項目的刪除按鈕只有 32dp。
- **影響：** 長牌陣需要大量捲動；較小的刪除觸控區對部分使用者不易操作。
- **建議：** 可提供牌陣摘要／快速跳轉位置，並確保重要動作觸控區至少約 48dp；後續以實機檢查小螢幕、字體放大及 TalkBack 操作。
- **證據：** [item_drawn_card.xml](app/src/main/res/layout/item_drawn_card.xml)、[item_history.xml](app/src/main/res/layout/item_history.xml)。

## 建議處理順序

1. 決定並統一自訂牌陣上限。
2. 修正隱私說明，明確告知歷史紀錄會保存在本機及分享內容的範圍。
3. 防止報告生命週期造成重複保存，並處理保存失敗回饋。
4. 調整 Prompt 的條件式指引，再安排長牌陣與無障礙實機驗收。
