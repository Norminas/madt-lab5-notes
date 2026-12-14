package com.example.notes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static com.example.notes.UiWait.ready;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.widget.EditText;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.notes.data.Note;
import com.example.notes.data.NoteRepository;
import com.example.notes.data.Store;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class EditorActivityTest {
    private final Note note = new Note("test-" + UUID.randomUUID(), "Saved title", "Saved body");
    private ActivityScenario<EditorActivity> scenario;

    @Before
    public void seedNote() throws IOException {
        try (NoteRepository repository = new NoteRepository(ApplicationProvider.getApplicationContext())) {
            repository.save(Store.SQLITE, note);
        }
    }

    @After
    public void cleanUp() throws IOException {
        if (scenario != null) scenario.close();
        try (NoteRepository repository = new NoteRepository(ApplicationProvider.getApplicationContext())) {
            repository.delete(Store.SQLITE, note.id);
        }
    }

    @Test
    public void preservesLoadedNoteWhenRecreatedAfterLoadingBeforeRestore() {
        launchEditor();
        scenario.onActivity(activity -> {
            // Reproduce the saved state captured when recreation begins during LOADING
            // and the background load completes before the recreated activity starts.
            assertTrue(activity.hasDraft);
            activity.hasDraft = false;
            ((EditText) activity.findViewById(R.id.title_input)).setText("");
            ((EditText) activity.findViewById(R.id.content_input)).setText("");
        });
        scenario.recreate();
        ready(R.id.save);
        onView(withId(R.id.title_input)).check(matches(withText(note.title)));
        onView(withId(R.id.content_input)).check(matches(withText(note.content)));
        scenario.onActivity(activity -> assertTrue(activity.hasDraft));

        onView(withId(R.id.back)).perform(click());
        long deadline = SystemClock.uptimeMillis() + 5000;
        while (scenario.getState() != Lifecycle.State.DESTROYED
                && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(25);
        }
        assertEquals(Lifecycle.State.DESTROYED, scenario.getState());
    }

    @Test
    public void preservesUnsavedDraftAcrossRecreation() {
        launchEditor();
        onView(withId(R.id.title_input)).perform(replaceText("Edited title"), closeSoftKeyboard());
        onView(withId(R.id.content_input)).perform(replaceText("Edited body"), closeSoftKeyboard());
        scenario.recreate();
        ready(R.id.save);
        onView(withId(R.id.title_input)).check(matches(withText("Edited title")));
        onView(withId(R.id.content_input)).check(matches(withText("Edited body")));
    }

    @Test
    public void deleteAndDiscardRemainUnconfirmedThroughRotation() throws IOException {
        launchEditor();
        ready(R.id.delete).perform(click());
        scenario.recreate();
        ready(android.R.id.button2).perform(click());
        ready(R.id.title_input).perform(replaceText("Changed"), closeSoftKeyboard());
        ready(R.id.back).perform(click());
        scenario.recreate();
        ready(android.R.id.button2).perform(click());
        ready(R.id.title_input).check(matches(withText("Changed")));
        try (NoteRepository repo = new NoteRepository(ApplicationProvider.getApplicationContext())) {
            assertEquals(note, repo.get(Store.SQLITE, note.id));
        }
    }

    @Test
    public void doesNotStackDuplicateDeleteDialogs() {
        launchEditor();
        scenario.onActivity(activity -> {
            View delete = activity.findViewById(R.id.delete);
            delete.performClick();
            AlertDialog first = activity.confirmation;
            assertNotNull(first);
            assertTrue(first.isShowing());
            delete.performClick();
            assertSame(first, activity.confirmation);
            assertTrue(first.isShowing());
        });
        ready(android.R.id.button2).perform(click());
        ready(R.id.save);
    }

    private void launchEditor() {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, EditorActivity.class);
        intent.putExtra(EditorActivity.STORE, Store.SQLITE.name());
        intent.putExtra(EditorActivity.NOTE_ID, note.id);
        scenario = ActivityScenario.launch(intent);
        ready(R.id.save);
    }
}
