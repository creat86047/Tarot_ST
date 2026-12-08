package com.example.tarot;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.tarot.data.HistoryHelper;
import com.example.tarot.model.TarotReading;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class HistoryHelperInstrumentedTest {

    @Test
    public void predictionReviewPersistsAndUpdatingDoesNotDuplicateHistory() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        HistoryHelper helper = new HistoryHelper(context);
        try {
            TarotReading reading = new TarotReading("工作方向", "單牌指引",
                    Collections.singletonList("趨勢"));
            assertTrue(helper.saveOrUpdateReading(reading));
            assertTrue(helper.saveOrUpdateReading(reading));
            assertEquals(1, helper.getAllReadings().size());

            assertTrue(reading.recordPrediction("某項已排定事件會發生", 10_000L, 70, 1_000L));
            assertTrue(helper.saveOrUpdateReading(reading));
            assertEquals(1, helper.getAllReadings().size());

            assertTrue(reading.recordPredictionOutcome(TarotReading.OUTCOME_NOT_OCCURRED,
                    "在期限內未發生", 10_000L));
            assertTrue(helper.saveOrUpdateReading(reading));

            List<TarotReading> restored = helper.getAllReadings();
            assertEquals(1, restored.size());
            assertEquals("某項已排定事件會發生", restored.get(0).getPredictionText());
            assertEquals(TarotReading.OUTCOME_NOT_OCCURRED, restored.get(0).getPredictionOutcome());
            assertEquals("在期限內未發生", restored.get(0).getPredictionReviewNote());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }
}
