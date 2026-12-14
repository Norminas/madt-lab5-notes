package com.example.notes;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.notes.data.Note;
import com.example.notes.data.Store;

import java.util.UUID;

/** Retain the original note and any in-flight operation across activity recreation. */
public final class EditorModel extends AndroidViewModel {
    enum State { LOADING, EDITING, WRITING, DONE, UNAVAILABLE, SAVE_FAILED, DELETE_FAILED }

    final MutableLiveData<State> state = new MutableLiveData<>();
    private final NotesApp app;
    private Store store;
    String id;
    Note original;

    public EditorModel(Application application) {
        super(application);
        app = (NotesApp) application;
    }

    void open(Store selected, String noteId, String draftId) {
        if (state.getValue() != null) return;
        store = selected;
        if (noteId == null) {
            id = draftId == null ? UUID.randomUUID().toString() : draftId;
            state.setValue(State.EDITING);
            return;
        }
        id = noteId;
        state.setValue(State.LOADING);
        app.execute(repo -> repo.get(store, id), note -> {
            original = note;
            state.setValue(note == null ? State.UNAVAILABLE : State.EDITING);
        }, () -> state.setValue(State.UNAVAILABLE));
    }

    void save(String title, String content) {
        if (state.getValue() != State.EDITING) return;
        state.setValue(State.WRITING);
        Note note = new Note(id, title, content);
        app.execute(repo -> {
            repo.save(store, note);
            return null;
        }, ignored -> state.setValue(State.DONE), () -> state.setValue(State.SAVE_FAILED));
    }

    void delete() {
        if (state.getValue() != State.EDITING || original == null) return;
        state.setValue(State.WRITING);
        app.execute(repo -> {
            repo.delete(store, id);
            return null;
        }, ignored -> state.setValue(State.DONE), () -> state.setValue(State.DELETE_FAILED));
    }
}
