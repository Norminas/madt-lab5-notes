package com.example.notes.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

final class SqliteNotes extends SQLiteOpenHelper {
    private static final String[] COLUMNS = {"id", "title", "content"};

    SqliteNotes(Context context, String name) {
        super(context, name, null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes (position INTEGER PRIMARY KEY, "
                + "id TEXT NOT NULL UNIQUE, title TEXT NOT NULL, content TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("No migration from " + oldVersion + " to " + newVersion);
    }

    List<Note> list() {
        List<Note> notes = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().query("notes", COLUMNS,
                null, null, null, null, "position DESC")) {
            while (rows.moveToNext()) notes.add(read(rows));
        }
        return notes;
    }

    Note get(String id) {
        try (Cursor rows = getReadableDatabase().query("notes", COLUMNS,
                "id = ?", new String[]{id}, null, null, null)) {
            return rows.moveToFirst() ? read(rows) : null;
        }
    }

    private static Note read(Cursor row) {
        return new Note(row.getString(0), row.getString(1), row.getString(2));
    }

    void save(Note note) {
        ContentValues values = new ContentValues();
        values.put("title", note.title);
        values.put("content", note.content);
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            // Updating in place preserves the original creation order.
            if (db.update("notes", values, "id = ?", new String[]{note.id}) == 0) {
                values.put("id", note.id);
                db.insertOrThrow("notes", null, values);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    void delete(String id) {
        getWritableDatabase().delete("notes", "id = ?", new String[]{id});
    }
}
