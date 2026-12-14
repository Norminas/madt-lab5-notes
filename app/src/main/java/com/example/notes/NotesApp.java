package com.example.notes;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.notes.data.NoteRepository;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class NotesApp extends Application {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private NoteRepository repository;

    interface Operation<T> {
        T run(NoteRepository repository) throws IOException;
    }

    // One queue for both stores: a read cannot see the middle of a save or sync.
    <T> void execute(Operation<T> operation, Consumer<T> success, Runnable failure) {
        worker.execute(() -> {
            try {
                if (repository == null) repository = new NoteRepository(this);
                T result = operation.run(repository);
                main.post(() -> success.accept(result));
            } catch (IOException | RuntimeException error) {
                Log.e("Notes", "Local storage operation failed", error);
                main.post(failure);
            }
        });
    }
}
