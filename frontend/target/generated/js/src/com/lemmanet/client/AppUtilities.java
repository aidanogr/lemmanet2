package com.lemmanet.client;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.SettingsRepository;

/**
 * Used for app - specific functionality
 * Primarily Utilities and helpers that requires direct reference to LemmaNetApp static instances
 */

public class AppUtilities {
	/**
     * Load a note into the editor by ID (uses cache if available)
     */
    public static void loadNoteIntoEditor(String noteId) {
        Logger.enter("AppUtilities", "loadNoteIntoEditor");
        LemmaNetApp.noteRepository.get(
            noteId,
            note -> {
                LemmaNetApp.editorManager.loadNote(note);
                LemmaNetApp.statusBar.setTitle(note.getTitle());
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
    	LemmaNetApp.settingsRepository.set(
        		SettingsRepository.MRU_NOTE_ID,
        		note.getId(),
        		() -> {
                    Logger.exit("AppUtilities", "setMRUNoteSetting");
                },
        		(evt) -> {
                    Logger.warn("AppUtilities", "setMRUNoteSetting", "Failed to update MRU setting");
                    Logger.exit("AppUtilities", "setMRUNoteSetting");
                }); //TODO should be handled?
    }

	/**
     * Refresh the tree view (reloads all notes into cache)
     */
    public static void refreshTreeView() {
        Logger.enter("AppUtilities", "refreshTreeView");
        LemmaNetApp.noteRepository.getAll(
            notes -> {
                LemmaNetApp.treeView.render(notes);
                Logger.info("AppUtilities", "refreshTreeView", "Tree refreshed with " + notes.size() + " notes");
                Logger.exit("AppUtilities", "refreshTreeView");
            },
            error -> {
                Logger.error("AppUtilities", "refreshTreeView", "Failed to refresh tree: " + error);
            }
        );
    }

}
