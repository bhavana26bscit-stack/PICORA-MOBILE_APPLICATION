package com.picora.heritage;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "picora.db";
    private static final int DB_VERSION = 1;

    private static DatabaseHelper instance;

    public static class SavedRecord {
        public final String heritageId;
        public final long savedAt;
        public final String note;
        public final long updatedAt;

        public SavedRecord(String heritageId, long savedAt, String note, long updatedAt) {
            this.heritageId = heritageId;
            this.savedAt = savedAt;
            this.note = note;
            this.updatedAt = updatedAt;
        }
    }

    public static class QuizAttempt {
        public final int score;
        public final int total;
        public final long completedAt;

        public QuizAttempt(int score, int total, long completedAt) {
            this.score = score;
            this.total = total;
            this.completedAt = completedAt;
        }
    }

    public static synchronized DatabaseHelper get(Context ctx) {
        if (instance == null) {
            instance = new DatabaseHelper(ctx.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE saved_items (" +
                "heritage_id TEXT PRIMARY KEY, " +
                "saved_at INTEGER NOT NULL, " +
                "note TEXT DEFAULT '', " +
                "updated_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_saved_time ON saved_items(saved_at DESC)");

        db.execSQL("CREATE TABLE quiz_attempts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "score INTEGER NOT NULL, " +
                "total INTEGER NOT NULL, " +
                "completed_at INTEGER NOT NULL)");
        db.execSQL("CREATE INDEX idx_quiz_time ON quiz_attempts(completed_at DESC)");

        db.execSQL("CREATE TABLE daily_logs (" +
                "day_key TEXT PRIMARY KEY, " +
                "heritage_id TEXT NOT NULL, " +
                "viewed_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Future schema migrations preserve existing user records.
    }

    public boolean isSaved(String heritageId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM saved_items WHERE heritage_id = ? LIMIT 1",
                new String[]{heritageId}
        );
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public boolean toggleSaved(String heritageId) {
        if (isSaved(heritageId)) {
            removeSaved(heritageId);
            return false;
        } else {
            long now = System.currentTimeMillis();
            ContentValues cv = new ContentValues();
            cv.put("heritage_id", heritageId);
            cv.put("saved_at", now);
            cv.put("note", "");
            cv.put("updated_at", now);
            getWritableDatabase().insertWithOnConflict("saved_items", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            return true;
        }
    }

    public void removeSaved(String heritageId) {
        getWritableDatabase().delete("saved_items", "heritage_id = ?", new String[]{heritageId});
    }

    public void saveNote(String heritageId, String note) {
        String clean = HeritageRepository.sanitizeNote(note);
        long now = System.currentTimeMillis();
        if (!isSaved(heritageId)) {
            ContentValues cv = new ContentValues();
            cv.put("heritage_id", heritageId);
            cv.put("saved_at", now);
            cv.put("note", clean);
            cv.put("updated_at", now);
            getWritableDatabase().insert("saved_items", null, cv);
        } else {
            ContentValues cv = new ContentValues();
            cv.put("note", clean);
            cv.put("updated_at", now);
            getWritableDatabase().update("saved_items", cv, "heritage_id = ?", new String[]{heritageId});
        }
    }

    public String getNote(String heritageId) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT note FROM saved_items WHERE heritage_id = ? LIMIT 1",
                new String[]{heritageId}
        );
        String note = "";
        if (c.moveToFirst()) {
            note = c.getString(0);
            if (note == null) note = "";
        }
        c.close();
        return note;
    }

    public List<SavedRecord> getAllSaved() {
        List<SavedRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT heritage_id, saved_at, note, updated_at FROM saved_items ORDER BY saved_at DESC",
                null
        );
        while (c.moveToNext()) {
            list.add(new SavedRecord(
                    c.getString(0),
                    c.getLong(1),
                    c.getString(2) == null ? "" : c.getString(2),
                    c.getLong(3)
            ));
        }
        c.close();
        return list;
    }

    public int getSavedCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM saved_items", null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public void addQuizAttempt(int score, int total) {
        ContentValues cv = new ContentValues();
        cv.put("score", score);
        cv.put("total", total);
        cv.put("completed_at", System.currentTimeMillis());
        getWritableDatabase().insert("quiz_attempts", null, cv);
    }

    public List<QuizAttempt> getRecentAttempts(int limit) {
        List<QuizAttempt> list = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT score, total, completed_at FROM quiz_attempts ORDER BY completed_at DESC LIMIT ?",
                new String[]{String.valueOf(limit)}
        );
        while (c.moveToNext()) {
            list.add(new QuizAttempt(c.getInt(0), c.getInt(1), c.getLong(2)));
        }
        c.close();
        return list;
    }

    public int getBestScorePercent() {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT MAX(CAST(score AS REAL) * 100.0 / total) FROM quiz_attempts WHERE total > 0",
                null
        );
        int best = -1;
        if (c.moveToFirst() && !c.isNull(0)) {
            best = (int) Math.round(c.getDouble(0));
        }
        c.close();
        return best;
    }

    public int getQuizAttemptCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM quiz_attempts", null);
        int count = 0;
        if (c.moveToFirst()) count = c.getInt(0);
        c.close();
        return count;
    }

    public void clearQuizAttempts() {
        getWritableDatabase().delete("quiz_attempts", null, null);
    }

    public void markDailyViewed(String dayKey, String heritageId) {
        ContentValues cv = new ContentValues();
        cv.put("day_key", dayKey);
        cv.put("heritage_id", heritageId);
        cv.put("viewed_at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("daily_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
