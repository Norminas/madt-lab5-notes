package com.example.notes.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NoteTest {
    @Test
    public void detectsEmptyAndUnicodeWhitespace() {
        assertTrue(Note.isBlank(null));
        assertTrue(Note.isBlank(""));
        assertTrue(Note.isBlank(" \t\r\n\u0085\u00a0\u2007\u2028\u202f\u3000"));
        assertFalse(Note.isBlank(" \nž\t"));
        assertFalse(Note.isBlank("📓"));
    }

    @Test
    public void requiresAnIdAndBothFields() {
        assertThrows(IllegalArgumentException.class, () -> new Note("", "t", "c").validate());
        assertThrows(IllegalArgumentException.class, () -> new Note("a", " \t", "c").validate());
        assertThrows(IllegalArgumentException.class, () -> new Note("b", "t", "\u00a0").validate());
    }

    @Test
    public void rejectsBrokenSurrogatesButAcceptsEmoji() {
        new Note("a", "📕", "🌿").validate();
        assertThrows(IllegalArgumentException.class,
                () -> new Note("a", "title", "\uD800").validate());
        assertThrows(IllegalArgumentException.class,
                () -> new Note("a", "\uDC00", "text").validate());
    }

    @Test
    public void equalityDetectsAnEditOrDifferentIdentity() {
        Note note = new Note("1", "Plan", "Review");
        Note copy = new Note("1", "Plan", "Review");
        assertEquals(note, copy);
        assertEquals(note.hashCode(), copy.hashCode());
        assertNotEquals(note, new Note("2", "Plan", "Review"));
        assertNotEquals(note, new Note("1", "Revised", "Review"));
        assertNotEquals(note, new Note("1", "Plan", "Submit"));
    }
}
