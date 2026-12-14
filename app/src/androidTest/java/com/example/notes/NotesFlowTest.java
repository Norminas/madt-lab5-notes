package com.example.notes;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static com.example.notes.UiWait.ready;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

import android.widget.EditText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.matcher.BoundedMatcher;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.notes.data.Note;
import com.example.notes.data.NoteRepository;
import com.example.notes.data.Store;

import org.hamcrest.Description;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class NotesFlowTest {
    private final String prefix = "N" + UUID.randomUUID().toString().substring(0, 8) + " ";
    private ActivityScenario<MainActivity> main;

    @Before
    public void launch() {
        main = ActivityScenario.launch(MainActivity.class);
        ready(R.id.add_note);
    }

    @After
    public void removeTestNotes() throws IOException {
        if (main != null) main.close();
        try (NoteRepository repository = new NoteRepository(ApplicationProvider.getApplicationContext())) {
            for (Store store : Store.values()) {
                for (Note note : repository.list(store)) {
                    if (note.title.startsWith(prefix) || note.content.startsWith(prefix)) {
                        repository.delete(store, note.id);
                    }
                }
            }
        }
    }

    @Test
    public void sqliteCrud() {
        exerciseCrud(R.id.store_sqlite);
    }

    @Test
    public void jsonCrud() {
        exerciseCrud(R.id.store_json);
    }

    private void exerciseCrud(int store) {
        select(store);
        create("Plan", "First line\nSecond line");
        open("Plan", "First line\nSecond line");
        save("Updated", "Kaunas");
        absent("Plan");
        open("Updated", "Kaunas");
        tap(R.id.delete);
        tap(android.R.id.button2);
        ready(R.id.content_input).check(matches(withText("Kaunas")));
        delete();
        absent("Updated");
    }

    @Test
    public void rejectsWhitespaceAndConfirmsDiscard() {
        tap(R.id.add_note);
        ready(R.id.save);
        enter(R.id.title_input, "   ");
        enter(R.id.content_input, prefix + "Draft");
        tap(R.id.save);
        checkError(R.id.title_input);
        enter(R.id.title_input, prefix + "Plan");
        enter(R.id.content_input, "  \n ");
        tap(R.id.save);
        checkError(R.id.content_input);
        enter(R.id.content_input, "Still editing");
        tap(R.id.back);
        tap(android.R.id.button2);
        ready(R.id.content_input).check(matches(withText("Still editing")));
        tap(R.id.back);
        tap(android.R.id.button1);
        ready(R.id.add_note);
        absent("Plan");
    }

    @Test
    public void oneWaySyncUpdatesByIdAndKeepsJsonOnlyNotes() throws IOException {
        try (NoteRepository repository = new NoteRepository(ApplicationProvider.getApplicationContext())) {
            // Sync affects the whole file, so never exercise it over someone else's edits.
            for (Store store : Store.values()) {
                assumeTrue("Use a fresh test installation for sync", repository.list(store).isEmpty());
            }
            select(R.id.store_json);
            create("Local", "Only in JSON");
            main.recreate();
            ready(R.id.add_note);
            onView(withId(R.id.store_json)).check(matches(isChecked()));

            select(R.id.store_sqlite);
            create("Source", "Original");
            tap(R.id.sync);
            tap(android.R.id.button2);
            select(R.id.store_json);
            absent("Source");
            select(R.id.store_sqlite);
            sync();
            select(R.id.store_json);
            open("Source", "Original");
            save("Override", "Changed in JSON");

            select(R.id.store_sqlite);
            open("Source", "Original");
            save("Renamed", "Changed in SQLite");
            sync();
            sync();
            select(R.id.store_json);
            absent("Override");
            assertEquals(1, repository.list(Store.JSON).stream()
                    .filter(note -> note.title.equals(prefix + "Renamed")).count());
            open("Renamed", "Changed in SQLite");
            tap(R.id.back);

            select(R.id.store_sqlite);
            open("Renamed", "Changed in SQLite");
            delete();
            sync();
            select(R.id.store_json);
            open("Local", "Only in JSON");
            tap(R.id.back);
            open("Renamed", "Changed in SQLite");
            tap(R.id.back);
            ready(R.id.add_note);
        }
    }

    private static void select(int store) {
        tap(store);
        ready(R.id.add_note);
        onView(withId(store)).check(matches(isChecked()));
    }

    private void create(String title, String body) {
        tap(R.id.add_note);
        ready(R.id.save);
        save(title, body);
    }

    private void save(String title, String body) {
        enter(R.id.title_input, prefix + title);
        enter(R.id.content_input, body);
        tap(R.id.save);
        ready(R.id.add_note);
    }

    private void open(String title, String body) {
        ready(R.id.add_note);
        String expected = prefix + title;
        onData(new BoundedMatcher<Object, Note>(Note.class) {
            @Override protected boolean matchesSafely(Note note) {
                return expected.equals(note.title);
            }

            @Override public void describeTo(Description description) {
                description.appendText("note titled ").appendValue(expected);
            }
        }).inAdapterView(withId(R.id.notes_list)).check(matches(hasDescendant(
                allOf(withId(R.id.note_title), withText(expected))))).perform(click());
        ready(R.id.save);
        onView(withId(R.id.title_input)).check(matches(withText(expected)));
        onView(withId(R.id.content_input)).check(matches(withText(body)));
    }

    private void absent(String title) {
        onView(allOf(withId(R.id.note_title), withText(prefix + title))).check(doesNotExist());
    }

    private static void sync() {
        tap(R.id.sync);
        tap(android.R.id.button1);
        ready(R.id.add_note);
    }

    private static void delete() {
        tap(R.id.delete);
        tap(android.R.id.button1);
        ready(R.id.add_note);
    }

    private static void enter(int id, String text) {
        ready(id).perform(replaceText(text), closeSoftKeyboard());
    }

    private static void checkError(int id) {
        onView(withId(id)).check((view, missing) -> {
            if (missing != null) throw missing;
            assertNotNull(((EditText) view).getError());
        });
    }

    private static void tap(int id) {
        ready(id).perform(click());
    }
}
