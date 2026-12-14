package com.example.notes.data;

import android.content.Context;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Synchronous local operations. The app serializes them on a single worker thread. */
public final class NoteRepository implements AutoCloseable {
    private final SqliteNotes sqlite;
    private final JsonNotes json;

    public NoteRepository(Context context) {
        this(context, "notes");
    }

    // Instrumentation tests use their own unique database and file names.
    NoteRepository(Context context, String name) {
        Context app = context.getApplicationContext();
        sqlite = new SqliteNotes(app, name + ".db");
        json = new JsonNotes(new File(app.getFilesDir(), name + ".json"));
    }

    public List<Note> list(Store store) throws IOException {
        return Objects.requireNonNull(store) == Store.SQLITE ? sqlite.list() : json.list();
    }

    public Note get(Store store, String id) throws IOException {
        Objects.requireNonNull(id);
        if (Objects.requireNonNull(store) == Store.SQLITE) return sqlite.get(id);
        for (Note note : json.list()) {
            if (note.id.equals(id)) return note;
        }
        return null;
    }

    public void save(Store store, Note note) throws IOException {
        note.validate();
        if (Objects.requireNonNull(store) == Store.SQLITE) {
            sqlite.save(note);
        } else {
            json.upsert(Collections.singletonList(note));
        }
    }

    public void delete(Store store, String id) throws IOException {
        Objects.requireNonNull(id);
        if (Objects.requireNonNull(store) == Store.SQLITE) {
            sqlite.delete(id);
        } else {
            json.delete(id);
        }
    }

    /** SQLite wins for matching IDs. Deletions do not propagate to JSON. */
    public void sync() throws IOException {
        json.upsert(sqlite.list());
    }

    @Override
    public void close() {
        sqlite.close();
    }
}
