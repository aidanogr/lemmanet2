package com.lemmanet.client;

import java.util.List;
import java.util.function.Consumer;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.SettingsRepository;

/**
 * Used for app-specific functionality
 * Primarily utilities and helpers that require direct reference to AppState
 */
public class AppUtilities {
	/**
     * Load a note into the editor by ID (uses cache if available)
     */
    public static void loadNoteIntoEditor(String noteId) {
        Logger.enter("AppUtilities", "loadNoteIntoEditor");
        AppState.noteRepository.get(
            noteId,
            note -> {
                AppState.editorManager.loadNote(note);
                AppState.statusBar.setTitle(note.getTitle());
                Logger.info("AppUtilities", "loadNoteIntoEditor", "Loaded note: " + note.getTitle());
                Logger.exit("AppUtilities", "loadNoteIntoEditor");
            },
            error -> {
                Logger.error("AppUtilities", "loadNoteIntoEditor", "Failed to load note: " + error);
            }
        );
    }

    public static void setMRUNoteSetting(Note note) {
        Logger.enter("AppUtilities", "setMRUNoteSetting");
    	AppState.settingsRepository.set(
        		SettingsRepository.MRU_NOTE_ID,
        		note.getId(),
        		() -> {
                    Logger.exit("AppUtilities", "setMRUNoteSetting");
                },
        		(error) -> {
                    Logger.warn("AppUtilities", "setMRUNoteSetting", "Failed to update MRU setting");
                    Logger.exit("AppUtilities", "setMRUNoteSetting");
                }); //TODO should be handled?
    }

	/**
     * Refresh the tree view (reloads all notes into cache)
     */
    public static void refreshTreeView() {
        Logger.enter("AppUtilities", "refreshTreeView");
        AppState.noteRepository.getAll(
            notes -> {
                AppState.treeView.render(notes);
                Logger.info("AppUtilities", "refreshTreeView", "Tree refreshed with " + notes.size() + " notes");
                Logger.exit("AppUtilities", "refreshTreeView");
            },
            error -> {
                Logger.error("AppUtilities", "refreshTreeView", "Failed to refresh tree: " + error);
            }
        );
    }

    public static void saveMultipleToNoteRepo(List<Note> notes, Runnable onComplete, Consumer<String> onError) {
    	AppState.noteRepository.saveMultiple(notes, onComplete, onError);
    }
}
