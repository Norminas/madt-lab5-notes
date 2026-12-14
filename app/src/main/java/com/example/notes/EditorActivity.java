package com.example.notes;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.lifecycle.ViewModelProvider;

import com.example.notes.EditorModel.State;
import com.example.notes.data.Note;
import com.example.notes.data.Store;

public final class EditorActivity extends ComponentActivity {
    static final String STORE = "store";
    static final String NOTE_ID = "note_id";
    private static final String HAS_DRAFT = "has_draft";
    private static final String PROMPT = "prompt";
    private static final String DRAFT_ID = "draft_id";

    private Store store;
    private EditorModel model;
    private EditText title;
    private EditText content;
    private int prompt;
    boolean hasDraft;
    AlertDialog confirmation;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Screen.show(this, R.layout.activity_editor);
        String selection = getIntent().getStringExtra(STORE);
        if (!Store.SQLITE.name().equals(selection) && !Store.JSON.name().equals(selection)) {
            finish();
            return;
        }
        store = Store.valueOf(selection);
        String id = getIntent().getStringExtra(NOTE_ID);
        TextView label = findViewById(R.id.storage_label);
        label.setText(Screen.label(store));
        title = findViewById(R.id.title_input);
        content = findViewById(R.id.content_input);
        hasDraft = state != null && state.getBoolean(HAS_DRAFT);
        findViewById(R.id.save).setOnClickListener(v -> save());
        findViewById(R.id.delete).setVisibility(id == null ? View.GONE : View.VISIBLE);
        findViewById(R.id.delete).setOnClickListener(v -> confirmDelete());
        findViewById(R.id.back).setOnClickListener(v -> goBack());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                goBack();
            }
        });
        model = new ViewModelProvider(this).get(EditorModel.class);
        prompt = state == null ? 0 : state.getInt(PROMPT);
        model.open(store, id, state == null ? null : state.getString(DRAFT_ID));
    }

    @Override
    protected void onPostCreate(Bundle state) {
        super.onPostCreate(state);
        // Observe after onRestoreInstanceState so restored empty EditTexts from a loading
        // phase cannot overwrite a note that finished loading during configuration change.
        if (model != null) model.state.observe(this, this::render);
    }

    private void render(State state) {
        if (state == State.DONE || state == State.UNAVAILABLE) {
            if (state == State.UNAVAILABLE) {
                Toast.makeText(this, R.string.note_unavailable, Toast.LENGTH_SHORT).show();
            }
            finish();
            return;
        }
        boolean busy = state == State.LOADING || state == State.WRITING;
        findViewById(R.id.loading).setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        Screen.enable(findViewById(R.id.save), !busy);
        Screen.enable(findViewById(R.id.delete), !busy);
        Screen.enable(findViewById(R.id.back), !busy || (state == State.LOADING && !hasDraft));
        title.setEnabled(!busy);
        content.setEnabled(!busy);
        if (busy) return;

        // Android restores the two EditTexts after rotation. Never overwrite that draft.
        if (!hasDraft) {
            if (model.original != null) {
                title.setText(model.original.title);
                content.setText(model.original.content);
            }
            hasDraft = true;
        }
        if (state == State.EDITING && confirmation == null) {
            if (prompt == R.string.delete_title) confirmDelete();
            if (prompt == R.string.discard_title) goBack();
        }
        if (state == State.SAVE_FAILED || state == State.DELETE_FAILED) {
            int message = state == State.SAVE_FAILED ? R.string.save_error : R.string.delete_error;
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            model.state.setValue(State.EDITING);
        }
    }

    private void save() {
        if (model.state.getValue() != State.EDITING) return;
        String name = title.getText().toString();
        String body = content.getText().toString();
        if (Note.isBlank(name)) {
            title.requestFocus();
            title.setError(getString(R.string.title_required));
        } else if (Note.isBlank(body)) {
            content.requestFocus();
            content.setError(getString(R.string.content_required));
        } else {
            model.save(name, body);
        }
    }

    private void goBack() {
        State current = model.state.getValue();
        if (current == State.WRITING || (current == State.LOADING && hasDraft)) return;
        if (current == State.LOADING) {
            finish();
            return;
        }
        Note original = model.original;
        boolean changed = !title.getText().toString().equals(original == null ? "" : original.title)
                || !content.getText().toString().equals(original == null ? "" : original.content);
        if (!changed) {
            finish();
            return;
        }
        confirm(R.string.discard_title, new AlertDialog.Builder(this)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.discard, (dialog, button) -> finish()));
    }

    private void confirmDelete() {
        if (model.state.getValue() != State.EDITING) return;
        confirm(R.string.delete_title, new AlertDialog.Builder(this)
                .setMessage(getString(R.string.delete_message, getString(Screen.label(store))))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, button) -> model.delete()));
    }

    private void confirm(int heading, AlertDialog.Builder dialog) {
        if (confirmation != null && confirmation.isShowing()) return;
        prompt = heading;
        confirmation = dialog.setTitle(heading).show();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putBoolean(HAS_DRAFT, hasDraft);
        if (model != null) state.putString(DRAFT_ID, model.id);
        if (confirmation != null && confirmation.isShowing()) state.putInt(PROMPT, prompt);
        super.onSaveInstanceState(state);
    }

    @Override
    protected void onDestroy() {
        if (confirmation != null) confirmation.dismiss();
        super.onDestroy();
    }
}
