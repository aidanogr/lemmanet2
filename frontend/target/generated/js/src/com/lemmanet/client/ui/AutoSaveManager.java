package com.lemmanet.client.ui;

import com.lemmanet.client.Logger;
import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.NoteRepository;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

/**
 * Manager for debounced autosave functionality
 */
public class AutoSaveManager {
    private static final int AUTOSAVE_DELAY_MS = 2000; // 2 seconds

    private final EditorManager editorManager;
    private final NoteRepository noteRepository;
    private final StatusBar statusBar;

    private int saveTimerId = -1;
    private boolean isDirty = false;

    public AutoSaveManager(EditorManager editorManager, NoteRepository noteRepository, StatusBar statusBar) {
        this.editorManager = editorManager;
        this.noteRepository = noteRepository;
        this.statusBar = statusBar;
    }

    /**
     * Schedule an autosave (debounced)
     */
    public void scheduleAutosave() {
        // Cancel existing timer
        if (saveTimerId != -1) {
            clearTimeout(saveTimerId);
        }

        // Mark as dirty
        isDirty = true;

        // Schedule new save
        saveTimerId = setTimeout(() -> performSave(), AUTOSAVE_DELAY_MS);
    }

    /**
     * Perform the actual save operation
     */
    private void performSave() {
        Logger.enter("AutoSaveManager", "performSave");
        if (!isDirty) {
            Logger.exit("AutoSaveManager", "performSave");
            return;
        }

        Note currentNote = editorManager.getCurrentNote();
        if (currentNote == null) {
            Logger.warn("AutoSaveManager", "performSave", "No current note to save");
            Logger.exit("AutoSaveManager", "performSave");
            return;
        }

        // Update note content
        String content = editorManager.getContent();
        currentNote.setContent(content);

        // Show saving status
        statusBar.setSaving();

        // Save to database
        noteRepository.save(
            currentNote,
            () -> {
                // Success
                isDirty = false;
                statusBar.setSaved();
                Logger.info("AutoSaveManager", "performSave", "Note saved successfully");

                // Reset to "Ready" after 2 seconds
                setTimeout(() -> {
                    if (!isDirty) {
                        statusBar.setReady();
                    }
                }, 2000);
                Logger.exit("AutoSaveManager", "performSave");
            },
            error -> {
                // Error
                statusBar.setError("Save failed");
                Logger.error("AutoSaveManager", "performSave", "Save error: " + error);
            }
        );
    }

    /**
     * Force immediate save
     */
    public void forceSave() {
        if (saveTimerId != -1) {
            clearTimeout(saveTimerId);
            saveTimerId = -1;
        }
        performSave();
    }

    /**
     * Check if there are unsaved changes
     */
    public boolean isDirty() {
        return isDirty;
    }

    /**
     * Callback interface for setTimeout
     */
    @JSFunctor
    private interface TimeoutCallback extends JSObject {
        void call();
    }

    /**
     * Set timeout
     */
    @JSBody(params = {"callback", "delayMs"}, script =
        "return setTimeout(callback, delayMs);")
    private static native int setTimeout(TimeoutCallback callback, int delayMs);

    /**
     * Clear timeout
     */
    @JSBody(params = "timerId", script = "clearTimeout(timerId);")
    private static native void clearTimeout(int timerId);
}
