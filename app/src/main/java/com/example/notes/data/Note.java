package com.example.notes.data;

import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class Note {
    public final String id;
    public final String title;
    public final String content;

    public Note(String id, String title, String content) {
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title);
        this.content = Objects.requireNonNull(content);
    }

    public static boolean isBlank(String text) {
        if (text == null) return true;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // isSpaceChar also includes non-breaking spaces pasted from other apps.
            if (!Character.isWhitespace(c) && !Character.isSpaceChar(c) && c != '\u0085') {
                return false;
            }
        }
        return true;
    }

    void validate() {
        if (isBlank(id) || isBlank(title) || isBlank(content)) {
            throw new IllegalArgumentException("Missing note ID, title or content");
        }
        // Reject broken surrogate pairs consistently instead of silently replacing text in SQLite.
        CharsetEncoder utf8 = StandardCharsets.UTF_8.newEncoder();
        if (!utf8.canEncode(id) || !utf8.canEncode(title) || !utf8.canEncode(content)) {
            throw new IllegalArgumentException("Malformed Unicode text");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof Note)) return false;
        Note note = (Note) other;
        return id.equals(note.id) && title.equals(note.title) && content.equals(note.content);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, content);
    }
}
