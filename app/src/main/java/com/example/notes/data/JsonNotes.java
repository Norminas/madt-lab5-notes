package com.example.notes.data;

import android.system.ErrnoException;
import android.system.Os;
import android.util.JsonReader;
import android.util.JsonToken;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class JsonNotes {
    private final File file;

    JsonNotes(File file) {
        this.file = file;
    }

    List<Note> list() throws IOException {
        List<Note> notes = new ArrayList<>();
        if (!file.exists()) return notes;

        // Only a missing file is a new store. Never replace unreadable data with an empty list.
        Set<String> ids = new HashSet<>();
        try (JsonReader reader = new JsonReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8.newDecoder()))) {
            reader.beginArray();
            while (reader.hasNext()) {
                Note note = readNote(reader);
                if (!ids.add(note.id)) throw new IOException("Duplicate note ID");
                notes.add(note);
            }
            reader.endArray();
            if (reader.peek() != JsonToken.END_DOCUMENT) throw new IOException("Trailing data");
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new IOException("Invalid notes file", e);
        }
        return notes;
    }

    private static Note readNote(JsonReader reader) throws IOException {
        Map<String, String> fields = new HashMap<>();
        reader.beginObject();
        while (reader.hasNext()) {
            String key = reader.nextName();
            if (reader.peek() != JsonToken.STRING || fields.put(key, reader.nextString()) != null) {
                throw new IOException("Expected unique string fields");
            }
        }
        reader.endObject();
        if (fields.size() != 3 || !fields.containsKey("id") || !fields.containsKey("title")
                || !fields.containsKey("content")) {
            throw new IOException("Unexpected note fields");
        }
        Note note = new Note(fields.get("id"), fields.get("title"), fields.get("content"));
        note.validate();
        return note;
    }

    void upsert(List<Note> changes) throws IOException {
        List<Note> current = list();
        List<Note> updated = merge(current, changes);
        if (!updated.equals(current)) write(updated);
    }

    static List<Note> merge(List<Note> current, List<Note> changes) {
        Map<String, Note> incoming = new LinkedHashMap<>();
        for (Note note : changes) {
            note.validate();
            incoming.put(note.id, note);
        }
        // Keep existing notes in place, including those created only in JSON.
        List<Note> updated = new ArrayList<>();
        for (Note existing : current) {
            Note replacement = incoming.remove(existing.id);
            updated.add(replacement != null ? replacement : existing);
        }
        // Remaining IDs are new, already ordered newest first.
        updated.addAll(0, incoming.values());
        return updated;
    }

    void delete(String id) throws IOException {
        List<Note> notes = list();
        if (notes.removeIf(note -> note.id.equals(id))) write(notes);
    }

    private void write(List<Note> notes) throws IOException {
        JSONArray array = new JSONArray();
        try {
            for (Note note : notes) {
                array.put(new JSONObject().put("id", note.id)
                        .put("title", note.title).put("content", note.content));
            }
        } catch (JSONException e) {
            throw new IOException("Cannot encode notes", e);
        }

        // Publish the full file in a single rename on the same filesystem.
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try {
            try (FileOutputStream stream = new FileOutputStream(temp);
                 OutputStreamWriter writer = new OutputStreamWriter(
                         stream, StandardCharsets.UTF_8.newEncoder())) {
                writer.write(array.toString());
                writer.flush();
                stream.getFD().sync();
            }
            Os.rename(temp.getPath(), file.getPath());
        } catch (ErrnoException e) {
            throw new IOException("Cannot replace notes file", e);
        } finally {
            if (temp.isFile()) temp.delete();
        }
    }
}
