package com.example.tarot;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.tarot.data.HistoryHelper;
import com.example.tarot.model.TarotReading;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class HistoryHelperInstrumentedTest {

    @Test
    public void predictionAndReviewUpdateExistingReadingWithoutDuplicates() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        HistoryHelper helper = new HistoryHelper(context);
        try {
            TarotReading reading = newReading("工作方向");
            assertTrue(helper.insertReadingIfAbsent(reading));
            assertTrue(helper.insertReadingIfAbsent(reading));
            assertEquals(1, helper.getAllReadings().size());

            assertTrue(reading.recordPrediction("某項已排定事件會發生", 10_000L, 70, 1_000L));
            assertTrue(helper.updatePrediction(reading));
            assertEquals(1, helper.getAllReadings().size());

            assertTrue(reading.recordPredictionOutcome(TarotReading.OUTCOME_NOT_OCCURRED,
                    "在期限內未發生", 10_000L));
            assertTrue(helper.updatePrediction(reading));

            List<TarotReading> restored = helper.getAllReadings();
            assertEquals(1, restored.size());
            assertEquals("某項已排定事件會發生", restored.get(0).getPredictionText());
            assertEquals(TarotReading.OUTCOME_NOT_OCCURRED, restored.get(0).getPredictionOutcome());
            assertEquals("在期限內未發生", restored.get(0).getPredictionReviewNote());
            assertEquals(reading.getReadingId(), restored.get(0).getReadingId());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }

    @Test
    public void sameTimestampReadingsHaveIndependentStableIdentityAndDeletion() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        HistoryHelper helper = new HistoryHelper(context);
        try {
            TarotReading first = newReading("第一筆");
            TarotReading second = newReading("第二筆");
            first.setTimestamp(1234L);
            second.setTimestamp(1234L);

            assertTrue(helper.insertReadingIfAbsent(first));
            assertTrue(helper.insertReadingIfAbsent(second));
            assertEquals(2, helper.getAllReadings().size());

            helper.deleteReading(first.getReadingId());
            List<TarotReading> remaining = helper.getAllReadings();
            assertEquals(1, remaining.size());
            assertEquals(second.getReadingId(), remaining.get(0).getReadingId());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }

    @Test
    public void stalePredictionAndReviewCannotOverwriteNewerSavedState() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        HistoryHelper helper = new HistoryHelper(context);
        try {
            TarotReading current = newReading("工作方向");
            assertTrue(helper.insertReadingIfAbsent(current));
            TarotReading stale = TarotReading.fromJSONObject(current.toJSONObject());

            assertTrue(current.recordPrediction("第一個預期", 10_000L, 70, 1_000L));
            assertTrue(helper.updatePrediction(current));
            assertTrue(stale.recordPrediction("過時預期", 11_000L, 20, 1_100L));
            assertFalse(helper.updatePrediction(stale));
            assertEquals("第一個預期", helper.getReadingById(current.getReadingId()).getPredictionText());

            TarotReading pendingCopy = helper.getReadingById(current.getReadingId());
            TarotReading olderPendingCopy = TarotReading.fromJSONObject(pendingCopy.toJSONObject());
            assertTrue(pendingCopy.recordPredictionOutcome(TarotReading.OUTCOME_OCCURRED,
                    "較新的回顧", 10_000L));
            assertTrue(helper.updatePrediction(pendingCopy));
            assertTrue(olderPendingCopy.recordPredictionOutcome(TarotReading.OUTCOME_NOT_OCCURRED,
                    "過時回顧", 10_001L));
            assertFalse(helper.updatePrediction(olderPendingCopy));
            assertEquals(TarotReading.OUTCOME_OCCURRED,
                    helper.getReadingById(current.getReadingId()).getPredictionOutcome());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }

    @Test
    public void updateDoesNotRecreateADeletedHistoryItem() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        HistoryHelper helper = new HistoryHelper(context);
        try {
            TarotReading reading = newReading("已刪除紀錄");
            assertTrue(helper.insertReadingIfAbsent(reading));
            helper.deleteReading(reading.getReadingId());
            assertTrue(reading.recordPrediction("不應重新出現", 10_000L, -1, 1_000L));

            assertFalse(helper.updatePrediction(reading));
            assertTrue(helper.getAllReadings().isEmpty());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }

    @Test
    public void concurrentInsertOfSameReadingCreatesOneHistoryRow() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        HistoryHelper helper = new HistoryHelper(context);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successfulCalls = new AtomicInteger();
        try {
            TarotReading reading = newReading("同一筆讀取");
            TarotReading copy = TarotReading.fromJSONObject(reading.toJSONObject());
            Thread first = new Thread(() -> insertAfterBarrier(helper, reading, ready, start, successfulCalls));
            Thread second = new Thread(() -> insertAfterBarrier(helper, copy, ready, start, successfulCalls));
            first.start();
            second.start();
            ready.await();
            start.countDown();
            first.join();
            second.join();

            assertEquals(2, successfulCalls.get());
            assertEquals(1, helper.getAllReadings().size());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }

    @Test
    public void upgradesLegacyHistoryWithoutDroppingRowsAndAssignsUniqueIds() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase("tarot_history.db");
        SQLiteDatabase legacyDb = context.openOrCreateDatabase("tarot_history.db", Context.MODE_PRIVATE, null);
        legacyDb.execSQL("CREATE TABLE readings (id INTEGER PRIMARY KEY AUTOINCREMENT, question TEXT, " +
                "spread_name TEXT, timestamp LONG, reading_json TEXT)");
        insertLegacyRow(legacyDb, "舊紀錄一", 99L);
        insertLegacyRow(legacyDb, "舊紀錄二", 99L);
        legacyDb.close();

        HistoryHelper helper = new HistoryHelper(context);
        try {
            List<TarotReading> migrated = helper.getAllReadings();
            assertEquals(2, migrated.size());
            assertEquals(99L, migrated.get(0).getTimestamp());
            assertEquals(99L, migrated.get(1).getTimestamp());
            assertNotNull(migrated.get(0).getReadingId());
            assertNotNull(migrated.get(1).getReadingId());
            assertNotEquals(migrated.get(0).getReadingId(), migrated.get(1).getReadingId());
        } finally {
            helper.close();
            context.deleteDatabase("tarot_history.db");
        }
    }

    private static void insertAfterBarrier(HistoryHelper helper, TarotReading reading,
                                           CountDownLatch ready, CountDownLatch start,
                                           AtomicInteger successfulCalls) {
        ready.countDown();
        try {
            start.await();
            if (helper.insertReadingIfAbsent(reading)) successfulCalls.incrementAndGet();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void insertLegacyRow(SQLiteDatabase db, String question, long timestamp) throws Exception {
        TarotReading reading = newReading(question);
        reading.setTimestamp(timestamp);
        JSONObject json = reading.toJSONObject();
        json.remove("readingId");
        ContentValues values = new ContentValues();
        values.put("question", question);
        values.put("spread_name", "單牌指引");
        values.put("timestamp", timestamp);
        values.put("reading_json", json.toString());
        db.insertOrThrow("readings", null, values);
    }

    private static TarotReading newReading(String question) {
        return new TarotReading(question, "單牌指引", Collections.singletonList("趨勢"));
    }
}
