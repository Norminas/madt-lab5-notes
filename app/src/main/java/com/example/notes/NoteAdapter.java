package com.example.notes;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.notes.data.Note;

import java.util.List;

final class NoteAdapter extends ArrayAdapter<Note> {
    NoteAdapter(Context context, List<Note> notes) {
        super(context, R.layout.note_row, notes);
    }

    @Override
    public View getView(int position, View row, ViewGroup parent) {
        if (row == null) {
            row = LayoutInflater.from(getContext()).inflate(R.layout.note_row, parent, false);
        }
        Note note = getItem(position);
        TextView title = row.findViewById(R.id.note_title);
        TextView preview = row.findViewById(R.id.note_preview);
        title.setText(note.title.trim());
        preview.setText(note.content.trim());
        return row;
    }
}
