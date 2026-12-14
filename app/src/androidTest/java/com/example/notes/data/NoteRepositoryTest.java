package com.example.notes.data;

import static java.util.Arrays.asList;
import static java.util.Collections.singletonList;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class NoteRepositoryTest {
    private final String name = "test-" + UUID.randomUUID();
    private final Note first = new Note("a", "Užrašai 📔", "  „Rytas“ \n\t\"A\" \\ B  ");
    private final Note second = new Note("b", first.title, "Another note");
    private final Note revised = new Note("a", "Revision", "Updated text");
    private Context context;
    private NoteRepository repository;
    private File json;
    private File temp;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        repository = new NoteRepository(context, name);
        json = new File(context.getFilesDir(), name + ".json");
        temp = new File(context.getFilesDir(), name + ".json.tmp");
    }

    @After
    public void cleanUp() {
        repository.close();
        context.deleteDatabase(name + ".db");
        if (json.exists()) assertTrue(json.delete());
        if (temp.exists()) assertTrue(temp.delete());
    }

    private void reopen() {
        repository.close();
        repository = new NoteRepository(context, name);
    }

    @Test
    public void bothStoresPersistAndDistinguishNotesWithIdenticalTitles() throws IOException {
        for (Store store : Store.values()) {
            assertTrue(repository.list(store).isEmpty());
            repository.save(store, first);
            repository.save(store, second);
            reopen();
            assertEquals(asList(second, first), repository.list(store));
            assertEquals(first, repository.get(store, first.id));
            repository.save(store, revised);
            assertEquals(asList(second, revised), repository.list(store));
            repository.delete(store, second.id);
            reopen();
            assertNull(repository.get(store, second.id));
            assertEquals(singletonList(revised), repository.list(store));
        }
    }

    @Test
    public void invalidEditsDoNotOverwriteStoredNotes() throws IOException {
        for (Store store : Store.values()) {
            repository.save(store, first);
            assertThrows(IllegalArgumentException.class,
                    () -> repository.save(store, new Note(first.id, "\u202f", "content")));
            assertThrows(IllegalArgumentException.class,
                    () -> repository.save(store, new Note(first.id, "title", "\n \t")));
            assertEquals(first, repository.get(store, first.id));
        }
    }

    @Test
    public void syncIsOneWayAndKeepsJsonOnlyNotesAndEarlierCopies() throws IOException {
        repository.save(Store.JSON, second);
        repository.save(Store.SQLITE, first);
        repository.sync();
        assertEquals(asList(first, second), repository.list(Store.JSON));
        repository.save(Store.JSON, new Note(first.id, "Local", "JSON edit"));
        assertEquals(singletonList(first), repository.list(Store.SQLITE));
        repository.save(Store.SQLITE, revised);
        repository.sync();
        repository.sync();
        repository.delete(Store.SQLITE, first.id);
        repository.sync();
        reopen();
        assertTrue(repository.list(Store.SQLITE).isEmpty());
        assertEquals(asList(revised, second), repository.list(Store.JSON));
    }

    @Test
    public void malformedFileIsNeverTreatedAsAnEmptyStore() throws IOException {
        repository.save(Store.SQLITE, first);
        String item = "{\"id\":\"x\",\"title\":\"A\",\"content\":\"B\"}";
        for (String invalid : asList("", "[", "[] trailing", "[{}]", "[" + item + "," + item + "]",
                "[{\"id\":\"x\",\"title\":1,\"content\":\"B\"}]",
                "[{\"id\":\"x\",\"title\":\"a\",\"title\":\"b\",\"content\":\"c\"}]")) {
            byte[] original = invalid.getBytes(StandardCharsets.UTF_8);
            try (FileOutputStream stream = new FileOutputStream(json)) {
                stream.write(original);
            }
            assertThrows(IOException.class, () -> repository.list(Store.JSON));
            assertThrows(IOException.class, () -> repository.save(Store.JSON, second));
            assertThrows(IOException.class, () -> repository.delete(Store.JSON, "x"));
            assertThrows(IOException.class, repository::sync);
            assertEquals(original.length, json.length());
            byte[] remaining = new byte[original.length];
            try (DataInputStream stream = new DataInputStream(new FileInputStream(json))) {
                stream.readFully(remaining);
            }
            assertArrayEquals(original, remaining);
        }
    }

    @Test
    public void failedWriteLeavesLastGoodCopyIntact() throws IOException {
        repository.save(Store.JSON, first);
        assertTrue(temp.mkdir()); // A directory blocks creation of the temporary file.
        assertThrows(IOException.class, () -> repository.save(Store.JSON, revised));
        reopen();
        assertEquals(singletonList(first), repository.list(Store.JSON));
    }
}
