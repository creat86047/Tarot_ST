package com.example.tarot.model;

import android.os.Parcel;
import android.os.Parcelable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TarotReading implements Serializable, Parcelable {
    public static final String OUTCOME_PENDING = "pending";
    public static final String OUTCOME_OCCURRED = "occurred";
    public static final String OUTCOME_NOT_OCCURRED = "not_occurred";
    public static final String OUTCOME_UNCLEAR = "unclear";

    private String question;
    private String spreadName;
    private String readingId;
    private List<String> positionMeanings;
    private List<TarotCard> drawnCards;
    private long timestamp;
    private String predictionText;
    private long predictionDeadlineMillis;
    private int predictionConfidencePercent = -1;
    private long predictionRecordedAtMillis;
    private String predictionOutcome = OUTCOME_PENDING;
    private String predictionReviewNote;
    private long predictionReviewedAtMillis;

    protected TarotReading(Parcel in) {
        question = in.readString();
        spreadName = in.readString();
        positionMeanings = in.createStringArrayList();
        drawnCards = in.createTypedArrayList(TarotCard.CREATOR);
        timestamp = in.readLong();
        predictionText = in.readString();
        predictionDeadlineMillis = in.readLong();
        predictionConfidencePercent = in.readInt();
        predictionRecordedAtMillis = in.readLong();
        predictionOutcome = in.readString();
        predictionReviewNote = in.readString();
        predictionReviewedAtMillis = in.readLong();
        readingId = in.dataAvail() > 0 ? in.readString() : null;
        if (readingId == null || readingId.trim().isEmpty()) {
            readingId = UUID.randomUUID().toString();
        }
    }

    public TarotReading(String question, String spreadName, List<String> positionMeanings) {
        this.question = question;
        this.spreadName = spreadName;
        this.readingId = UUID.randomUUID().toString();
        this.positionMeanings = positionMeanings != null ? positionMeanings : new ArrayList<>();
        this.drawnCards = new ArrayList<>();
        this.timestamp = System.currentTimeMillis();
    }

    public String getQuestion() {
        return question;
    }

    /** Stable identity for this reading; unlike the creation timestamp, it is unique. */
    public String getReadingId() {
        return readingId;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getSpreadName() {
        return spreadName;
    }

    public void setSpreadName(String spreadName) {
        this.spreadName = spreadName;
    }

    public List<String> getPositionMeanings() {
        return positionMeanings;
    }

    public void setPositionMeanings(List<String> positionMeanings) {
        this.positionMeanings = positionMeanings != null ? positionMeanings : new ArrayList<>();
    }

    public List<TarotCard> getDrawnCards() {
        return drawnCards;
    }

    public void setDrawnCards(List<TarotCard> drawnCards) {
        this.drawnCards = drawnCards != null ? drawnCards : new ArrayList<>();
    }

    public void addDrawnCard(TarotCard card) {
        if (drawnCards == null) {
            drawnCards = new ArrayList<>();
        }
        drawnCards.add(card);
    }

    public boolean isComplete() {
        return positionMeanings != null && drawnCards != null && drawnCards.size() == positionMeanings.size();
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public String getPredictionText() {
        return predictionText;
    }

    public long getPredictionDeadlineMillis() {
        return predictionDeadlineMillis;
    }

    public int getPredictionConfidencePercent() {
        return predictionConfidencePercent;
    }

    public long getPredictionRecordedAtMillis() {
        return predictionRecordedAtMillis;
    }

    public String getPredictionOutcome() {
        return predictionOutcome == null ? OUTCOME_PENDING : predictionOutcome;
    }

    public String getPredictionReviewNote() {
        return predictionReviewNote;
    }

    public long getPredictionReviewedAtMillis() {
        return predictionReviewedAtMillis;
    }

    public boolean hasPrediction() {
        return predictionText != null && !predictionText.trim().isEmpty()
                && predictionDeadlineMillis > 0 && predictionRecordedAtMillis > 0;
    }

    public boolean hasPredictionReview() {
        return predictionReviewedAtMillis > 0 && !OUTCOME_PENDING.equals(getPredictionOutcome());
    }

    /** Records a future, immutable prediction before the chosen review deadline. */
    public boolean recordPrediction(String text, long deadlineMillis, int confidencePercent,
                                    long recordedAtMillis) {
        if (hasPrediction() || text == null || text.trim().isEmpty()
                || recordedAtMillis <= 0 || deadlineMillis <= recordedAtMillis
                || (confidencePercent != -1 && (confidencePercent < 0 || confidencePercent > 100))) {
            return false;
        }
        predictionText = text.trim();
        predictionDeadlineMillis = deadlineMillis;
        predictionConfidencePercent = confidencePercent;
        predictionRecordedAtMillis = recordedAtMillis;
        predictionOutcome = OUTCOME_PENDING;
        predictionReviewNote = null;
        predictionReviewedAtMillis = 0;
        return true;
    }

    /** Records one post-deadline review; the original prediction remains unchanged. */
    public boolean recordPredictionOutcome(String outcome, String note, long reviewedAtMillis) {
        if (!hasPrediction() || hasPredictionReview() || reviewedAtMillis < predictionDeadlineMillis
                || !isReviewOutcome(outcome)) {
            return false;
        }
        predictionOutcome = outcome;
        predictionReviewNote = note == null ? "" : note.trim();
        predictionReviewedAtMillis = reviewedAtMillis;
        return true;
    }

    /** Rolls back an in-memory prediction if local persistence failed. */
    public void clearUnreviewedPrediction() {
        if (hasPredictionReview()) return;
        predictionText = null;
        predictionDeadlineMillis = 0;
        predictionConfidencePercent = -1;
        predictionRecordedAtMillis = 0;
        predictionOutcome = OUTCOME_PENDING;
        predictionReviewNote = null;
        predictionReviewedAtMillis = 0;
    }

    /** Rolls back an in-memory review if local persistence failed. */
    public void clearUnpersistedPredictionReview() {
        if (!hasPredictionReview()) return;
        predictionOutcome = OUTCOME_PENDING;
        predictionReviewNote = null;
        predictionReviewedAtMillis = 0;
    }

    public JSONObject toJSONObject() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("question", question);
        json.put("spreadName", spreadName);
        json.put("readingId", readingId);
        json.put("timestamp", timestamp);
        json.put("predictionText", predictionText);
        json.put("predictionDeadlineMillis", predictionDeadlineMillis);
        json.put("predictionConfidencePercent", predictionConfidencePercent);
        json.put("predictionRecordedAtMillis", predictionRecordedAtMillis);
        json.put("predictionOutcome", getPredictionOutcome());
        json.put("predictionReviewNote", predictionReviewNote);
        json.put("predictionReviewedAtMillis", predictionReviewedAtMillis);

        JSONArray posArray = new JSONArray();
        if (positionMeanings != null) {
            for (String pos : positionMeanings) {
                posArray.put(pos);
            }
        }
        json.put("positionMeanings", posArray);

        JSONArray cardArray = new JSONArray();
        if (drawnCards != null) {
            for (TarotCard card : drawnCards) {
                cardArray.put(card.toJSONObject());
            }
        }
        json.put("drawnCards", cardArray);

        return json;
    }

    public static TarotReading fromJSONObject(JSONObject json) throws JSONException {
        String question = json.optString("question", "");
        String spreadName = json.optString("spreadName", "");

        List<String> posList = new ArrayList<>();
        JSONArray posArray = json.optJSONArray("positionMeanings");
        if (posArray != null) {
            for (int i = 0; i < posArray.length(); i++) {
                posList.add(posArray.getString(i));
            }
        }

        TarotReading reading = new TarotReading(question, spreadName, posList);
        String savedReadingId = json.optString("readingId", "");
        if (!savedReadingId.trim().isEmpty()) {
            reading.readingId = savedReadingId;
        }
        if (json.has("timestamp")) {
            reading.setTimestamp(json.getLong("timestamp"));
        }

        List<TarotCard> cardList = new ArrayList<>();
        JSONArray cardArray = json.optJSONArray("drawnCards");
        if (cardArray != null) {
            for (int i = 0; i < cardArray.length(); i++) {
                cardList.add(TarotCard.fromJSONObject(cardArray.getJSONObject(i)));
            }
        }
        reading.setDrawnCards(cardList);
        reading.predictionText = json.optString("predictionText", null);
        reading.predictionDeadlineMillis = json.optLong("predictionDeadlineMillis", 0);
        reading.predictionConfidencePercent = json.optInt("predictionConfidencePercent", -1);
        reading.predictionRecordedAtMillis = json.optLong("predictionRecordedAtMillis", 0);
        reading.predictionOutcome = json.optString("predictionOutcome", OUTCOME_PENDING);
        reading.predictionReviewNote = json.optString("predictionReviewNote", null);
        reading.predictionReviewedAtMillis = json.optLong("predictionReviewedAtMillis", 0);

        return reading;
    }

    private static boolean isReviewOutcome(String outcome) {
        return OUTCOME_OCCURRED.equals(outcome) || OUTCOME_NOT_OCCURRED.equals(outcome)
                || OUTCOME_UNCLEAR.equals(outcome);
    }

    /**
     * 產生以象徵解讀與反思為主的 Prompt。實際解讀由使用者選擇的外部模型完成。
     */
    public String generateAIPrompt() {
        List<TarotCard> cards = drawnCards != null ? drawnCards : new ArrayList<>();
        List<String> positions = positionMeanings != null ? positionMeanings : new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位以塔羅象徵為素材的反思引導助手。請協助整理可能的觀點，而非宣稱能讀取事實或確定未來。\n");
        sb.append("以下內容是牌面資料與位置設定；實際解讀屬於象徵性詮釋，不是經驗證的預測。請保持清楚、溫和與可操作。\n\n");
        
        sb.append("【占卜問題】：").append(question == null || question.trim().isEmpty()
                ? "（未提供問題。請只提供通用的反思提問，不替問卜者補造個人背景。）" : question).append("\n");
        sb.append("【牌陣類別】：").append(spreadName == null ? "未指定" : spreadName).append("\n\n");

        sb.append("----------------------------------------\n");
        sb.append("【抽牌紀錄與牌義參考】：\n");

        for (int i = 0; i < cards.size(); i++) {
            TarotCard card = cards.get(i);
            if (card == null) {
                continue;
            }
            String position = (i < positions.size()) ? positions.get(i) : ("位置 " + (i + 1));
            
            sb.append("\n▶ 第 ").append(i + 1).append(" 張牌 — 【").append(position).append("】\n");
            sb.append("   - 抽牌紀錄：").append(card.getName()).append(" (").append(card.getEnglishName()).append(")，")
                    .append(card.getOrientationText()).append("，").append(card.getArcana()).append(" / ")
                    .append(card.getSuit()).append("\n");
            sb.append("   - 本專案牌義摘要（象徵性參考）：").append(card.getCurrentKeywords()).append("；")
                    .append(card.getCurrentDescription()).append("\n");
        }

        sb.append("\n----------------------------------------\n");
        sb.append("【牌陣整體數據】：\n");
        int uprightCount = 0;
        int reversedCount = 0;
        int majorCount = 0;
        int minorCount = 0;
        for (TarotCard card : cards) {
            if (card == null) {
                continue;
            }
            if (card.isReversed()) reversedCount++; else uprightCount++;
            if ("大阿爾克那".equals(card.getArcana())) majorCount++; else minorCount++;
        }
        sb.append(" - 總抽牌數：").append(cards.size()).append(" 張\n");
        sb.append(" - 正位/逆位比例：正位 ").append(uprightCount).append(" 張 / 逆位 ").append(reversedCount).append(" 張\n");
        sb.append(" - 大牌/小牌比例：大阿爾克那 ").append(majorCount).append(" 張 / 小阿爾克那 ").append(minorCount).append(" 張\n\n");

        sb.append("【解讀原則】：\n");
        sb.append("1. 依照實際抽到的牌、正逆位與牌陣位置討論；不要引入本次沒有抽到的牌或預設故事。\n");
        sb.append("2. 把牌義當作反思線索，提供可能的解釋與替代觀點，不要把推測寫成已知事實。\n");
        sb.append("3. 若位置涉及未來，請表述為可能的發展方向，而非必然發生的結果、日期或他人意圖。\n");
        sb.append("4. 將可觀察到的牌面資料與詮釋分開；指出不確定之處，避免醫療、法律或財務上的診斷與保證。\n");
        sb.append("5. 以問句或可行選項引導自我反思，並提供由問卜者可掌握的下一步。\n");

        return sb.toString();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(question);
        dest.writeString(spreadName);
        dest.writeStringList(positionMeanings);
        dest.writeTypedList(drawnCards);
        dest.writeLong(timestamp);
        dest.writeString(predictionText);
        dest.writeLong(predictionDeadlineMillis);
        dest.writeInt(predictionConfidencePercent);
        dest.writeLong(predictionRecordedAtMillis);
        dest.writeString(predictionOutcome);
        dest.writeString(predictionReviewNote);
        dest.writeLong(predictionReviewedAtMillis);
        dest.writeString(readingId);
    }

    public static final Creator<TarotReading> CREATOR = new Creator<TarotReading>() {
        @Override
        public TarotReading createFromParcel(Parcel in) {
            return new TarotReading(in);
        }

        @Override
        public TarotReading[] newArray(int size) {
            return new TarotReading[size];
        }
    };
}
