package com.example.tarot;

import com.example.tarot.model.TarotCard;
import com.example.tarot.model.TarotReading;

import org.json.JSONObject;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TarotReadingTest {

    @Test
    public void generateAIPrompt_includesQuestionPositionCardAndOrientation() {
        TarotReading reading = new TarotReading("近期工作方向？", "單牌指引",
                Collections.singletonList("核心議題"));
        TarotCard card = new TarotCard(16, "高塔", "The Tower", "大阿爾克那", "主牌",
                "突破", "抗拒變革", "舊結構崩解後迎來重建。", "先承認抗拒，再安排安全的改變步驟。");
        card.setReversed(true);
        reading.addDrawnCard(card);

        String prompt = reading.generateAIPrompt();
        assertTrue(prompt.contains("近期工作方向？"));
        assertTrue(prompt.contains("核心議題"));
        assertTrue(prompt.contains("高塔 (The Tower)"));
        assertTrue(prompt.contains("抗拒變革"));
        assertTrue(prompt.contains("逆位"));
        assertTrue(prompt.contains("先承認抗拒"));
        assertTrue(prompt.contains("抽牌紀錄"));
        assertTrue(prompt.contains("本專案牌義摘要（象徵性參考）"));
    }

    @Test
    public void generateAIPrompt_handlesMissingQuestionAndPositions() {
        TarotReading reading = new TarotReading(null, null, null);
        String prompt = reading.generateAIPrompt();

        assertTrue(prompt.contains("未提供問題"));
        assertTrue(prompt.contains("不替問卜者補造個人背景"));
        assertTrue(prompt.contains("未指定"));
        assertFalse(prompt.contains("null"));
    }

    @Test
    public void generateAIPrompt_framesReadingAsReflectionAndAvoidsUndrawnTowerNarrative() {
        TarotReading reading = new TarotReading("近期工作方向？", "單牌指引",
                Collections.singletonList("當前課題"));
        reading.addDrawnCard(new TarotCard(0, "愚者", "The Fool", "大阿爾克那", "主牌",
                "新的開始", "魯莽", "開啟新旅程。"));

        String prompt = reading.generateAIPrompt();

        assertTrue(prompt.contains("不是經驗驗證的預測"));
        assertTrue(prompt.contains("可能的發展方向"));
        assertTrue(prompt.contains("不要引入本次沒有抽到的牌"));
        assertFalse("an undrawn Tower must not be injected into every reading", prompt.contains("高塔"));
        assertFalse(prompt.contains("具體精準"));
    }

    @Test
    public void predictionReviewIsProspectiveImmutableAndOnlyRecordedAfterDeadline() {
        TarotReading reading = new TarotReading("工作方向", "單牌指引", Collections.singletonList("趨勢"));
        long recordedAt = 1_000L;
        long deadline = 10_000L;

        assertFalse(reading.recordPrediction("  ", deadline, 60, recordedAt));
        assertFalse(reading.recordPrediction("過去期限", recordedAt - 1, 60, recordedAt));
        assertFalse(reading.recordPrediction("有一件事會發生", deadline, 101, recordedAt));
        assertTrue(reading.recordPrediction("某項已排定事件會發生", deadline, 60, recordedAt));
        assertFalse(reading.recordPrediction("替換原預期", deadline, 50, recordedAt));
        assertFalse(reading.recordPredictionOutcome(TarotReading.OUTCOME_OCCURRED,
                "尚未到期", deadline - 1));
        assertTrue(reading.recordPredictionOutcome(TarotReading.OUTCOME_NOT_OCCURRED,
                "依照期限內的實際結果回看", deadline));
        assertFalse(reading.recordPredictionOutcome(TarotReading.OUTCOME_OCCURRED,
                "不可覆寫首次回看", deadline + 1));

        assertEquals("某項已排定事件會發生", reading.getPredictionText());
        assertEquals(60, reading.getPredictionConfidencePercent());
        assertEquals(TarotReading.OUTCOME_NOT_OCCURRED, reading.getPredictionOutcome());
        assertTrue(reading.hasPredictionReview());
    }

    @Test
    public void predictionReviewSurvivesJsonAndLegacyHistoryDefaultsSafely() throws Exception {
        TarotReading reading = new TarotReading("工作方向", "單牌指引", Collections.singletonList("趨勢"));
        reading.recordPrediction("某項已排定事件會發生", 10_000L, -1, 1_000L);
        reading.recordPredictionOutcome(TarotReading.OUTCOME_UNCLEAR, "無法取得結果證據", 10_000L);

        TarotReading restored = TarotReading.fromJSONObject(reading.toJSONObject());
        assertEquals(reading.getReadingId(), restored.getReadingId());
        assertEquals(reading.getPredictionText(), restored.getPredictionText());
        assertEquals(reading.getPredictionOutcome(), restored.getPredictionOutcome());
        assertEquals(reading.getPredictionReviewNote(), restored.getPredictionReviewNote());
        assertEquals(reading.getPredictionReviewedAtMillis(), restored.getPredictionReviewedAtMillis());

        JSONObject legacyJson = new JSONObject();
        legacyJson.put("question", "舊紀錄");
        legacyJson.put("spreadName", "單牌");
        legacyJson.put("timestamp", 123L);
        TarotReading legacy = TarotReading.fromJSONObject(legacyJson);
        assertFalse(legacy.hasPrediction());
        assertEquals(TarotReading.OUTCOME_PENDING, legacy.getPredictionOutcome());
    }
}
