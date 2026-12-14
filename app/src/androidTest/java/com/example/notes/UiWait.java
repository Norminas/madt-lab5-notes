package com.example.notes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.isRoot;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.hamcrest.Matchers.allOf;

import android.os.SystemClock;
import android.view.View;

import androidx.test.espresso.ViewInteraction;

import org.hamcrest.Matcher;

import java.util.concurrent.atomic.AtomicBoolean;

final class UiWait {
    private UiWait() {}

    // Espresso waits for the main thread, but the storage executor can still be busy.
    // Reacquire the root each time because a save or dialog can change the active window.
    static ViewInteraction ready(int id) {
        Matcher<View> target = allOf(withId(id), isDisplayed(), isEnabled());
        long deadline = SystemClock.uptimeMillis() + 5000;
        AtomicBoolean found = new AtomicBoolean();
        do {
            onView(isRoot()).check((root, missing) -> {
                if (missing != null) throw missing;
                found.set(hasDescendant(target).matches(root));
            });
        } while (!found.get() && SystemClock.uptimeMillis() < deadline);
        return onView(withId(id)).check(matches(allOf(isDisplayed(), isEnabled())));
    }
}
