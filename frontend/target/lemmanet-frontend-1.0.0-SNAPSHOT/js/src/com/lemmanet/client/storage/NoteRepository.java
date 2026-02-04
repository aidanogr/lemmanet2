package com.lemmanet.client.storage;

import com.lemmanet.client.Utils;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.NoteJSO;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSPromise;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Repository for Note CRUD operations
 */
public class NoteRepository {
    private static final String STORE_NAME = "notes";
    private final IDBDatabase database;
    private final SettingsRepository settingsRepository;

    public NoteRepository(IDBDatabase database, SettingsRepository settingsRepository) {
        this.database = database;
        this.settingsRepository = settingsRepository;
    }

    /**
     * Save or update a note
     */
    public void save(Note note, Runnable onSuccess, Consumer<String> onError) {
        note.touch();
        NoteJSO jso = note.toJSO();

        JSPromise<JSObject> promise = database.put(STORE_NAME, jso);
        promise.then(result -> {
            Utils.log("Note saved: " + note.getId());

            // Update MRU note ID in settings
            settingsRepository.set(
                SettingsRepository.MRU_NOTE_ID,
                note.getId(),
                () -> {
                    // MRU updated successfully
                    onSuccess.run();
                },
                error -> {
                    // MRU update failed, but note was saved
                    Utils.log("Warning: Failed to update MRU note ID: " + error);
                    onSuccess.run();
                }
            );

            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to save note: " + error;
            Utils.log(errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * Get a note by ID
     */
    public void get(String noteId, Consumer<Note> onSuccess, Consumer<String> onError) {
        JSPromise<JSObject> promise = database.get(STORE_NAME, noteId);
        promise.then(result -> {
            if (result != null) {
                NoteJSO jso = result.cast();
                Note note = Note.fromJSO(jso);
                Utils.log("Note loaded: " + noteId);
                onSuccess.accept(note);
            } else {
                onError.accept("Note not found: " + noteId);
            }
            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to load note: " + error;
            Utils.log(errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * Get all notes
     */
    public void getAll(Consumer<List<Note>> onSuccess, Consumer<String> onError) {
        JSPromise<JSObject> promise = database.getAll(STORE_NAME);
        promise.then(result -> {
            JSArray<NoteJSO> array = result.cast();
            List<Note> notes = new ArrayList<>();

            for (int i = 0; i < array.getLength(); i++) {
                NoteJSO jso = array.get(i);
                notes.add(Note.fromJSO(jso));
            }

            Utils.log("Loaded " + notes.size() + " notes");
            onSuccess.accept(notes);
            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to load notes: " + error;
            Utils.log(errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * Delete a note
     */
    public void delete(String noteId, Runnable onSuccess, Consumer<String> onError) {
        JSPromise<JSObject> promise = database.delete(STORE_NAME, noteId);
        promise.then(result -> {
            Utils.log("Note deleted: " + noteId);
            onSuccess.run();
            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to delete note: " + error;
            Utils.log(errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * Get notes by parent ID (for Phase 2 tree navigation)
     */
    public void getByParentId(String parentId, Consumer<List<Note>> onSuccess, Consumer<String> onError) {
        // Will be implemented when we add index queries
        // For now, get all and filter
        getAll(notes -> {
            List<Note> filtered = new ArrayList<>();
            for (Note note : notes) {
                if (parentId == null && note.getParentId() == null) {
                    filtered.add(note);
                } else if (parentId != null && parentId.equals(note.getParentId())) {
                    filtered.add(note);
                }
            }
            onSuccess.accept(filtered);
        }, onError);
    }
}
