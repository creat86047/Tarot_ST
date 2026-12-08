package com.example.tarot.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.example.tarot.model.TarotReading;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class HistoryHelper extends SQLiteOpenHelper {

    private static final String TAG = "HistoryHelper";
    private static final String DATABASE_NAME = "tarot_history.db";
    private static final int DATABASE_VERSION = 2;

    private static final String TABLE_READINGS = "readings";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_READING_ID = "reading_id";
    private static final String COLUMN_QUESTION = "question";
    private static final String COLUMN_SPREAD_NAME = "spread_name";
    private static final String COLUMN_TIMESTAMP = "timestamp";
    private static final String COLUMN_JSON = "reading_json";

    public HistoryHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_READINGS + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_READING_ID + " TEXT NOT NULL UNIQUE, " +
                COLUMN_QUESTION + " TEXT, " +
                COLUMN_SPREAD_NAME + " TEXT, " +
                COLUMN_TIMESTAMP + " LONG, " +
                COLUMN_JSON + " TEXT)";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            migrateReadingIdentity(db);
        }
    }

    /**
     * Adds stable identities without dropping or rewriting the meaning of existing history.
     * The JSON copy is upgraded alongside the indexed column so exported/restored readings keep
     * the same identity as their database row.
     */
    private void migrateReadingIdentity(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE " + TABLE_READINGS + " ADD COLUMN " + COLUMN_READING_ID + " TEXT");

        List<LegacyRow> rows = new ArrayList<>();
        try (Cursor cursor = db.query(TABLE_READINGS,
                new String[]{COLUMN_ID, COLUMN_JSON}, null, null, null, null, null)) {
            while (cursor.moveToNext()) {
                rows.add(new LegacyRow(cursor.getLong(0), cursor.getString(1)));
            }
        }

        Set<String> usedIds = new HashSet<>();
        for (LegacyRow row : rows) {
            String readingId = null;
            JSONObject json = null;
            try {
                json = new JSONObject(row.json);
                String storedId = json.optString("readingId", "").trim();
                if (!storedId.isEmpty() && !usedIds.contains(storedId)) {
                    readingId = storedId;
                }
            } catch (JSONException e) {
                // Keep the original malformed JSON intact; it will continue to be skipped on load.
                Log.w(TAG, "Could not parse a legacy reading while assigning its identity", e);
            }

            if (readingId == null) {
                readingId = newUniqueId(usedIds);
            }
            usedIds.add(readingId);

            ContentValues values = new ContentValues();
            values.put(COLUMN_READING_ID, readingId);
            if (json != null) {
                try {
                    json.put("readingId", readingId);
                    values.put(COLUMN_JSON, json.toString());
                } catch (JSONException e) {
                    Log.w(TAG, "Could not update a legacy reading JSON identity", e);
                }
            }
            db.update(TABLE_READINGS, values, COLUMN_ID + " = ?",
                    new String[]{String.valueOf(row.rowId)});
        }

        db.execSQL("CREATE UNIQUE INDEX index_readings_reading_id ON " + TABLE_READINGS +
                " (" + COLUMN_READING_ID + ")");
    }

    private static String newUniqueId(Set<String> usedIds) {
        String readingId;
        do {
            readingId = UUID.randomUUID().toString();
        } while (usedIds.contains(readingId));
        return readingId;
    }

    /** Inserts a reading once. The unique database key makes concurrent calls idempotent. */
    public boolean insertReadingIfAbsent(TarotReading reading) {
        if (reading == null || reading.getReadingId() == null || reading.getReadingId().trim().isEmpty()) {
            return false;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            long inserted = db.insertWithOnConflict(TABLE_READINGS, null, toContentValues(reading),
                    SQLiteDatabase.CONFLICT_IGNORE);
            return inserted >= 0 || hasReadingId(db, reading.getReadingId());
        } catch (JSONException | SQLiteException e) {
            Log.e(TAG, "Unable to insert reading into local history", e);
            return false;
        }
    }

    /**
     * Updates only prediction/review fields on an existing history item. It deliberately never
     * inserts: a stale report must not recreate a reading that the user deleted.
     *
     * The transaction serializes read/merge/write, and the merge only advances prediction state;
     * stale report snapshots cannot replace an already-saved prediction or review.
     */
    public boolean updatePrediction(TarotReading submittedReading) {
        if (submittedReading == null || submittedReading.getReadingId() == null
                || submittedReading.getReadingId().trim().isEmpty()) {
            return false;
        }

        SQLiteDatabase db;
        try {
            db = getWritableDatabase();
            db.beginTransaction();
            try {
                String storedJson;
                try (Cursor cursor = db.query(TABLE_READINGS, new String[]{COLUMN_JSON},
                        COLUMN_READING_ID + " = ?", new String[]{submittedReading.getReadingId()},
                        null, null, null, "1")) {
                    if (!cursor.moveToFirst()) {
                        return false;
                    }
                    storedJson = cursor.getString(0);
                }

                TarotReading storedReading = TarotReading.fromJSONObject(new JSONObject(storedJson));
                if (storedReading.hasPrediction() && submittedReading.hasPrediction()
                        && !samePrediction(storedReading, submittedReading)) {
                    return false;
                }
                if (storedReading.hasPredictionReview() && submittedReading.hasPredictionReview()
                        && !sameReview(storedReading, submittedReading)) {
                    return false;
                }
                boolean changed = false;
                if (!storedReading.hasPrediction() && submittedReading.hasPrediction()) {
                    changed = storedReading.recordPrediction(submittedReading.getPredictionText(),
                            submittedReading.getPredictionDeadlineMillis(),
                            submittedReading.getPredictionConfidencePercent(),
                            submittedReading.getPredictionRecordedAtMillis());
                }
                if (!storedReading.hasPredictionReview() && submittedReading.hasPredictionReview()) {
                    changed = storedReading.recordPredictionOutcome(submittedReading.getPredictionOutcome(),
                            submittedReading.getPredictionReviewNote(),
                            submittedReading.getPredictionReviewedAtMillis()) || changed;
                }

                if (changed) {
                    ContentValues values = new ContentValues();
                    values.put(COLUMN_JSON, storedReading.toJSONObject().toString());
                    db.update(TABLE_READINGS, values, COLUMN_READING_ID + " = ?",
                            new String[]{submittedReading.getReadingId()});
                }
                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }
        } catch (JSONException | SQLiteException e) {
            Log.e(TAG, "Unable to update prediction in local history", e);
            return false;
        }
    }

    /** Kept for callers that need a strict insert and the SQLite row id. */
    public long saveReading(TarotReading reading) {
        if (reading == null) return -1;
        try {
            return getWritableDatabase().insert(TABLE_READINGS, null, toContentValues(reading));
        } catch (JSONException | SQLiteException e) {
            Log.e(TAG, "Unable to save reading into local history", e);
            return -1;
        }
    }

    private ContentValues toContentValues(TarotReading reading) throws JSONException {
        ContentValues values = new ContentValues();
        values.put(COLUMN_READING_ID, reading.getReadingId());
        values.put(COLUMN_QUESTION, reading.getQuestion());
        values.put(COLUMN_SPREAD_NAME, reading.getSpreadName());
        values.put(COLUMN_TIMESTAMP, reading.getTimestamp());
        values.put(COLUMN_JSON, reading.toJSONObject().toString());
        return values;
    }

    private boolean hasReadingId(SQLiteDatabase db, String readingId) {
        try (Cursor cursor = db.query(TABLE_READINGS, new String[]{COLUMN_ID},
                COLUMN_READING_ID + " = ?", new String[]{readingId}, null, null, null, "1")) {
            return cursor.moveToFirst();
        }
    }

    public TarotReading getReadingById(String readingId) {
        if (readingId == null || readingId.trim().isEmpty()) return null;
        try (Cursor cursor = getReadableDatabase().query(TABLE_READINGS, new String[]{COLUMN_JSON},
                COLUMN_READING_ID + " = ?", new String[]{readingId}, null, null, null, "1")) {
            if (!cursor.moveToFirst()) return null;
            return TarotReading.fromJSONObject(new JSONObject(cursor.getString(0)));
        } catch (JSONException | SQLiteException e) {
            Log.e(TAG, "Unable to read history item", e);
            return null;
        }
    }

    private static boolean samePrediction(TarotReading first, TarotReading second) {
        return first.getPredictionText().equals(second.getPredictionText())
                && first.getPredictionDeadlineMillis() == second.getPredictionDeadlineMillis()
                && first.getPredictionRecordedAtMillis() == second.getPredictionRecordedAtMillis()
                && first.getPredictionConfidencePercent() == second.getPredictionConfidencePercent();
    }

    private static boolean sameReview(TarotReading first, TarotReading second) {
        return first.getPredictionOutcome().equals(second.getPredictionOutcome())
                && first.getPredictionReviewedAtMillis() == second.getPredictionReviewedAtMillis()
                && safeString(first.getPredictionReviewNote()).equals(safeString(second.getPredictionReviewNote()));
    }

    private static String safeString(String value) {
        return value == null ? "" : value;
    }

    public List<TarotReading> getAllReadings() {
        List<TarotReading> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_READINGS, null, null, null, null, null,
                COLUMN_TIMESTAMP + " DESC, " + COLUMN_ID + " DESC")) {
            while (cursor.moveToNext()) {
                String jsonStr = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_JSON));
                try {
                    JSONObject json = new JSONObject(jsonStr);
                    TarotReading reading = TarotReading.fromJSONObject(json);
                    list.add(reading);
                } catch (JSONException e) {
                    Log.w(TAG, "Skipping an unreadable history record", e);
                }
            }
        }
        return list;
    }

    public void deleteReading(String readingId) {
        if (readingId == null || readingId.trim().isEmpty()) return;
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_READINGS, COLUMN_READING_ID + " = ?", new String[]{readingId});
    }

    public void clearAllHistory() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(TABLE_READINGS, null, null);
    }

    private static final class LegacyRow {
        final long rowId;
        final String json;

        LegacyRow(long rowId, String json) {
            this.rowId = rowId;
            this.json = json;
        }
    }
}
