package com.example.notes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static com.example.notes.UiWait.ready;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.app.AlertDialog;
import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.notes.data.NoteRepository;
import com.example.notes.data.Store;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.Collections;

@RunWith(AndroidJUnit4.class)
public class MainActivityGuardTest {
    private ActivityScenario<MainActivity> main;

    @After
    public void closeActivity() {
        if (main != null) main.close();
    }

    @Test
    public void staleLoadCompletionDoesNotClearBusyDuringSync() throws IOException {
        try (NoteRepository repository = new NoteRepository(ApplicationProvider.getApplicationContext())) {
            for (Store store : Store.values()) {
                assumeTrue("Use a fresh test installation for sync", repository.list(store).isEmpty());
            }
        }
        main = ActivityScenario.launch(MainActivity.class);
        ready(R.id.add_note);
        main.onActivity(activity -> {
            int staleRequest = activity.request;
            activity.sync();
            activity.display(staleRequest, Collections.emptyList());
            assertEquals(View.VISIBLE, activity.findViewById(R.id.loading).getVisibility());
            assertFalse(activity.findViewById(R.id.sync).isEnabled());
            assertFalse(activity.findViewById(R.id.add_note).isEnabled());
        });
        ready(R.id.add_note);
    }

    @Test
    public void syncPromptSurvivesRecreation() {
        main = ActivityScenario.launch(MainActivity.class);
        ready(R.id.sync).perform(click());
        main.recreate();
        ready(android.R.id.button2).perform(click());
        ready(R.id.add_note);
    }

    @Test
    public void doubleTapSyncDoesNotStackDialogs() {
        main = ActivityScenario.launch(MainActivity.class);
        ready(R.id.add_note);
        main.onActivity(activity -> {
            View sync = activity.findViewById(R.id.sync);
            sync.performClick();
            AlertDialog first = activity.confirmation;
            assertNotNull(first);
            assertTrue(first.isShowing());
            sync.performClick();
            assertSame(first, activity.confirmation);
            assertTrue(first.isShowing());
        });
        ready(android.R.id.button2).perform(click());
        ready(R.id.add_note);
    }

    @Test
    public void doubleTapNewNoteOpensSingleEditor() {
        main = ActivityScenario.launch(MainActivity.class);
        ready(R.id.add_note);
        main.onActivity(activity -> {
            View add = activity.findViewById(R.id.add_note);
            add.performClick();
            assertTrue(activity.openingEditor);
            add.performClick();
        });
        ready(R.id.save);
        onView(withId(R.id.back)).perform(click());
        ready(R.id.add_note);
        main.onActivity(activity -> assertFalse(activity.openingEditor));
    }
}
