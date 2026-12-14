package com.example.notes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.notes.data.Store;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Locale;

@RunWith(AndroidJUnit4.class)
public class EditorStateTest {
    @Test
    public void unsavedDraftAndStorageSurviveRecreation() {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, EditorActivity.class)
                .putExtra(EditorActivity.STORE, Store.JSON.name());
        try (ActivityScenario<EditorActivity> editor = ActivityScenario.launch(intent)) {
            String title = "Šeštadienis";
            String body = "Knygos\nKava ☕";
            onView(withId(R.id.title_input)).perform(replaceText(title));
            onView(withId(R.id.content_input)).perform(replaceText(body));
            editor.recreate();
            onView(withId(R.id.storage_label)).check(matches(withText(R.string.json_file)));
            onView(withId(R.id.title_input)).check(matches(withText(title)));
            onView(withId(R.id.content_input)).check(matches(withText(body)));
        }
    }

    @Test
    public void labelsFollowDeviceLanguageWithEnglishFallback() {
        Context context = ApplicationProvider.getApplicationContext();
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag("lt-LT"));
        Context lt = context.createConfigurationContext(config);
        assertEquals("Užrašai", lt.getString(R.string.app_name));
        assertEquals("Išsaugoti", lt.getString(R.string.save));
        assertEquals("Sinchronizuoti", lt.getString(R.string.sync));
        config.setLocale(Locale.forLanguageTag("fr-FR"));
        Context fallback = context.createConfigurationContext(config);
        assertEquals("Notes", fallback.getString(R.string.app_name));
        assertEquals("Save", fallback.getString(R.string.save));
    }
}
