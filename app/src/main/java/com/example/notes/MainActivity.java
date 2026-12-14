package com.example.notes;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Parcelable;
import android.view.View;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.core.os.BundleCompat;

import com.example.notes.data.Note;
import com.example.notes.data.Store;

import java.util.List;

public final class MainActivity extends ComponentActivity {
    private static final String USE_JSON = "use_json";
    private static final String SYNC_PROMPT = "sync_prompt";
    private static final String LIST_STATE = "list_state";
    private Store store;
    private ListView list;
    private Parcelable scrollPosition;
    int request;
    AlertDialog confirmation;
    boolean openingEditor;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Screen.show(this, R.layout.activity_main);
        list = findViewById(R.id.notes_list);
        if (state != null) {
            scrollPosition = BundleCompat.getParcelable(state, LIST_STATE, Parcelable.class);
            if (state.getBoolean(SYNC_PROMPT)) confirmSync();
        }
        SharedPreferences preferences = getPreferences(MODE_PRIVATE);
        store = preferences.getBoolean(USE_JSON, false) ? Store.JSON : Store.SQLITE;
        RadioGroup storage = findViewById(R.id.storage);
        storage.check(store == Store.SQLITE ? R.id.store_sqlite : R.id.store_json);
        storage.setOnCheckedChangeListener((group, checked) -> {
            scrollPosition = null;
            store = checked == R.id.store_json ? Store.JSON : Store.SQLITE;
            preferences.edit().putBoolean(USE_JSON, store == Store.JSON).apply();
            load();
        });
        list.setOnItemClickListener((parent, view, position, id) ->
                edit(((Note) parent.getItemAtPosition(position)).id));
        findViewById(R.id.add_note).setOnClickListener(v -> edit(null));
        findViewById(R.id.retry).setOnClickListener(v -> load());
        findViewById(R.id.sync).setOnClickListener(v -> confirmSync());
    }

    @Override
    protected void onResume() {
        super.onResume();
        openingEditor = false;
        load();
    }

    @Override
    protected void onPause() {
        if (list.getCount() > 0) scrollPosition = list.onSaveInstanceState();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putParcelable(LIST_STATE, scrollPosition);
        state.putBoolean(SYNC_PROMPT, confirmation != null && confirmation.isShowing());
        super.onSaveInstanceState(state);
    }

    private void edit(String id) {
        if (openingEditor || (confirmation != null && confirmation.isShowing())) return;
        openingEditor = true;
        Intent editor = new Intent(this, EditorActivity.class);
        editor.putExtra(EditorActivity.STORE, store.name());
        editor.putExtra(EditorActivity.NOTE_ID, id);
        startActivity(editor);
    }

    private void load() {
        int current = ++request;
        Store selected = store;
        setBusy(true);
        // Ignore an earlier request if the user switches tabs before it finishes.
        ((NotesApp) getApplication()).execute(repo -> repo.list(selected),
                notes -> display(current, notes), () -> display(current, null));
    }

    private void setBusy(boolean busy) {
        findViewById(R.id.loading).setVisibility(busy ? View.VISIBLE : View.GONE);
        Screen.enable(findViewById(R.id.sync), !busy);
        Screen.enable(findViewById(R.id.add_note), !busy);
        if (busy) {
            list.setVisibility(View.GONE);
            list.setAdapter(null);
            findViewById(R.id.message_panel).setVisibility(View.GONE);
        }
    }

    void display(int current, List<Note> notes) {
        if (current != request || isFinishing() || isDestroyed()) return;
        setBusy(false);
        boolean error = notes == null;
        if (!error && !notes.isEmpty()) {
            list.setAdapter(new NoteAdapter(this, notes));
            list.setVisibility(View.VISIBLE);
            if (scrollPosition != null) list.onRestoreInstanceState(scrollPosition);
            scrollPosition = null;
            return;
        }
        scrollPosition = null;
        findViewById(R.id.message_panel).setVisibility(View.VISIBLE);
        Screen.enable(findViewById(R.id.add_note), !error);
        findViewById(R.id.illustration).setVisibility(error ? View.GONE : View.VISIBLE);
        findViewById(R.id.retry).setVisibility(error ? View.VISIBLE : View.GONE);
        TextView message = findViewById(R.id.message);
        message.setText(error ? R.string.load_error : R.string.no_notes);
        findViewById(R.id.hint).setVisibility(error ? View.GONE : View.VISIBLE);
    }

    private void confirmSync() {
        if (openingEditor || (confirmation != null && confirmation.isShowing())) return;
        confirmation = new AlertDialog.Builder(this)
                .setTitle(R.string.sync_title)
                .setMessage(R.string.sync_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.sync, (dialog, button) -> sync())
                .show();
    }

    void sync() {
        int current = ++request;
        setBusy(true);
        ((NotesApp) getApplication()).execute(repo -> {
            repo.sync();
            return null;
        }, ignored -> syncFinished(current, R.string.sync_success),
                () -> syncFinished(current, R.string.sync_error));
    }

    private void syncFinished(int current, int message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_SHORT).show();
        if (current == request && !isFinishing() && !isDestroyed()) load();
    }

    @Override
    protected void onDestroy() {
        if (confirmation != null) confirmation.dismiss();
        super.onDestroy();
    }
}
