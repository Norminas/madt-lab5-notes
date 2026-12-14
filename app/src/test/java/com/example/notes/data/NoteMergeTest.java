package com.example.notes.data;

import static java.util.Arrays.asList;
import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.List;

public class NoteMergeTest {
    private final Note local = new Note("1", "Same title", "Only in JSON");
    private final Note original = new Note("2", "Old title", "Edited in JSON");
    private final Note revised = new Note("2", "Same title", "Revised in SQLite");
    private final Note newest = new Note("3", "Same title", "New");

    @Test
    public void matchesByIdWithoutChangingUnrelatedNotesOrInputLists() {
        List<Note> json = asList(local, original);
        List<Note> sqlite = asList(newest, revised);
        assertEquals(asList(newest, local, revised), JsonNotes.merge(json, sqlite));
        assertEquals(asList(local, original), json);
        assertEquals(asList(newest, revised), sqlite);
    }

    @Test
    public void copiesNewNotesInCreationOrderAndKeepsExistingPositions() {
        List<Note> sqlite = asList(newest, revised);
        assertEquals(sqlite, JsonNotes.merge(emptyList(), sqlite));
        assertEquals(asList(newest, revised, local), JsonNotes.merge(singletonList(local), sqlite));
        assertEquals(asList(revised, local),
                JsonNotes.merge(asList(original, local), singletonList(revised)));
    }

    @Test
    public void repeatedSyncDoesNotAddDuplicates() {
        List<Note> sqlite = asList(newest, revised);
        List<Note> once = JsonNotes.merge(singletonList(original), sqlite);
        assertEquals(sqlite, once);
        assertEquals(once, JsonNotes.merge(once, sqlite));
    }

    @Test
    public void deletingFromPrimaryDoesNotDeleteTheCopiedNote() {
        List<Note> json = asList(newest, revised, local);
        assertEquals(json, JsonNotes.merge(json, singletonList(revised)));
        assertEquals(json, JsonNotes.merge(json, emptyList()));
    }
}
