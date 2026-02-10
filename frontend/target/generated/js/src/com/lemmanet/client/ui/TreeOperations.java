package com.lemmanet.client.ui;

import com.lemmanet.client.AppState;
import com.lemmanet.client.AppUtilities;
import com.lemmanet.client.Logger;
import com.lemmanet.client.library.LibraryManager;
import com.lemmanet.client.model.Note;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.KeyboardEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles tree operations: append child (a), new root (N), rename (R), move (M), delete (D), export (E), import (I)
 * Uses AppState to access treeView, noteRepository, and libraryManager
 */
public class TreeOperations {
    private LibraryManager libraryManager;
    private boolean enabled = true;

    public TreeOperations() {
        this.libraryManager = new LibraryManager(AppState.noteRepository);
        setupKeyboardHandler();
    }

    /**
     * Set up keyboard event handlers for tree operations
     */
    private void setupKeyboardHandler() {
        Window.current().getDocument().addEventListener("keydown", (Event evt) -> {
            KeyboardEvent keyEvent = (KeyboardEvent) evt;

            if (!enabled) {
                return;
            }

            // Check if we're focused in an input element or CodeMirror
            if (isInputFocused()) {
                return;
            }

            String key = keyEvent.getKey();
            boolean handled = false;

            switch (key) {
                case "a":
                    handled = appendChild();
                    break;
                case "N":
                    handled = createNewRoot();
                    break;
                case "r":
                    handled = renameNote();
                    break;
                case "M":
                    handled = moveNote();
                    break;
                case "D":
                    handled = deleteNote();
                    break;
                case "E":
                    handled = exportLibrary();
                    break;
                case "I":
                    handled = importLibrary();
                    break;
            }

            if (handled) {
                keyEvent.preventDefault();
            }
        });
    }

    /**
     * Append a child note to the current note
     */
    public boolean appendChild() {
        Logger.enter("TreeOperations", "appendChild");
        String currentId = AppState.treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.warn("TreeOperations", "appendChild", "No note selected");
            Logger.exit("TreeOperations", "appendChild", false);
            return false;
        }

        String title = prompt("Enter title for new note:");
        if (title == null || title.trim().isEmpty()) {
            Logger.exit("TreeOperations", "appendChild", false);
            return false;
        }

        Note childNote = new Note();
        childNote.setTitle(title.trim());
        childNote.setParentId(currentId);

        AppState.noteRepository.save(
            childNote,
            () -> {
                Logger.info("TreeOperations", "appendChild", "Created child note: " + childNote.getTitle());
                AppUtilities.refreshTreeView();
                Logger.exit("TreeOperations", "appendChild", true);
            },
            error -> {
                Logger.error("TreeOperations", "appendChild", "Failed to create child note: " + error);
                alert("Failed to create note: " + error);
            }
        );

        return true;
    }

    /**
     * Create a new root note
     */
    public boolean createNewRoot() {
        Logger.enter("TreeOperations", "createNewRoot");
        String title = prompt("Enter title for new root note:");
        if (title == null || title.trim().isEmpty()) {
            Logger.exit("TreeOperations", "createNewRoot", false);
            return false;
        }

        Note rootNote = new Note();
        rootNote.setTitle(title.trim());
        rootNote.setParentId(null);

        AppState.noteRepository.save(
            rootNote,
            () -> {
                Logger.info("TreeOperations", "createNewRoot", "Created root note: " + rootNote.getTitle());
                AppUtilities.refreshTreeView();
                Logger.exit("TreeOperations", "createNewRoot", true);
            },
            error -> {
                Logger.error("TreeOperations", "createNewRoot", "Failed to create root note: " + error);
                alert("Failed to create note: " + error);
            }
        );

        return true;
    }

    /**
     * Rename the current note
     */
    public boolean renameNote() {
        Logger.enter("TreeOperations", "renameNote");
        String currentId = AppState.treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.warn("TreeOperations", "renameNote", "No note selected");
            Logger.exit("TreeOperations", "renameNote", false);
            return false;
        }

        List<Note> allNotes = AppState.noteRepository.getCachedNotes();
        Note currentNote = AppState.treeView.findNote(allNotes, currentId);
        if (currentNote == null) {
            Logger.exit("TreeOperations", "renameNote", false);
            return false;
        }

        String newTitle = prompt("Enter new title:", currentNote.getTitle());
        if (newTitle == null || newTitle.trim().isEmpty()) {
            Logger.exit("TreeOperations", "renameNote", false);
            return false;
        }

        currentNote.setTitle(newTitle.trim());
        AppState.noteRepository.save(
            currentNote,
            () -> {
                Logger.info("TreeOperations", "renameNote", "Renamed note to: " + currentNote.getTitle());
                AppUtilities.refreshTreeView();
                Logger.exit("TreeOperations", "renameNote", true);
            },
            error -> {
                Logger.error("TreeOperations", "renameNote", "Failed to rename note: " + error);
                alert("Failed to rename note: " + error);
            }
        );

        return true;
    }

    /**
     * Move the current note to a different parent
     * TODO: Implement command palette in Phase 3, for now use simple prompt
     */
    public boolean moveNote() {
        Logger.enter("TreeOperations", "moveNote");
        String currentId = AppState.treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.warn("TreeOperations", "moveNote", "No note selected");
            Logger.exit("TreeOperations", "moveNote", false);
            return false;
        }

        List<Note> allNotes = AppState.noteRepository.getCachedNotes();
        Note currentNote = AppState.treeView.findNote(allNotes, currentId);
        if (currentNote == null) {
            Logger.exit("TreeOperations", "moveNote", false);
            return false;
        }

        String parentTitle = prompt("Enter parent note title (leave empty for root):");
        if (parentTitle == null) {
            Logger.exit("TreeOperations", "moveNote", false);
            return false; // Cancelled
        }

        if (parentTitle.trim().isEmpty()) {
            // Move to root
            currentNote.setParentId(null);
        } else {
            // Find parent by title
            Note parent = findNoteByTitle(allNotes, parentTitle.trim());
            if (parent == null) {
                alert("Parent note not found: " + parentTitle);
                Logger.exit("TreeOperations", "moveNote", false);
                return false;
            }

            // Prevent moving note into its own subtree
            if (isDescendant(allNotes, parent.getId(), currentId)) {
                alert("Cannot move note into its own subtree");
                Logger.exit("TreeOperations", "moveNote", false);
                return false;
            }

            currentNote.setParentId(parent.getId());
        }

        AppState.noteRepository.save(
            currentNote,
            () -> {
                Logger.info("TreeOperations", "moveNote", "Moved note: " + currentNote.getTitle());
                AppUtilities.refreshTreeView();
                Logger.exit("TreeOperations", "moveNote", true);
            },
            error -> {
                Logger.error("TreeOperations", "moveNote", "Failed to move note: " + error);
                alert("Failed to move note: " + error);
            }
        );

        return true;
    }

    /**
     * Delete the current note and all its descendants
     */
    public boolean deleteNote() {
        Logger.enter("TreeOperations", "deleteNote");
        String currentId = AppState.treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.warn("TreeOperations", "deleteNote", "No note selected");
            Logger.exit("TreeOperations", "deleteNote", false);
            return false;
        }

        List<Note> allNotes = AppState.noteRepository.getCachedNotes();
        Note currentNote = AppState.treeView.findNote(allNotes, currentId);
        if (currentNote == null) {
            Logger.exit("TreeOperations", "deleteNote", false);
            return false;
        }

        // Count descendants
        List<String> descendants = collectDescendants(allNotes, currentId);
        int totalToDelete = descendants.size() + 1;

        String message = "Delete \"" + currentNote.getTitle() + "\"";
        if (descendants.size() > 0) {
            message += " and " + descendants.size() + " descendant(s)";
        }
        message += "?";

        if (!confirm(message)) {
            Logger.exit("TreeOperations", "deleteNote", false);
            return false;
        }

        // Delete all descendants first, then the note itself
        deleteRecursive(allNotes, currentId, () -> {
            Logger.info("TreeOperations", "deleteNote", "Deleted note and " + descendants.size() + " descendants");
            AppUtilities.refreshTreeView();

            // Select parent or first available note
            if (currentNote.getParentId() != null) {
                Note parent = AppState.treeView.findNote(allNotes, currentNote.getParentId());
                if (parent != null) {
                    AppState.treeView.selectNote(parent.getId());
                }
            }
            Logger.exit("TreeOperations", "deleteNote", true);
        });

        return true;
    }

    /**
     * Delete a note and all its descendants recursively
     */
    private void deleteRecursive(List<Note> allNotes, String noteId, Runnable onComplete) {
        Logger.enter("TreeOperations", "deleteRecursive");
        List<String> descendants = collectDescendants(allNotes, noteId);

        // Delete descendants first
        deleteMultiple(descendants, () -> {
            // Then delete the note itself
            AppState.noteRepository.delete(
                noteId,
                () -> {
                    Logger.exit("TreeOperations", "deleteRecursive");
                    onComplete.run();
                },
                error -> {
                    Logger.error("TreeOperations", "deleteRecursive", "Failed to delete note: " + error);
                    alert("Failed to delete note: " + error);
                }
            );
        });
    }

    /**
     * Delete multiple notes
     */
    private void deleteMultiple(List<String> noteIds, Runnable onComplete) {
        Logger.enter("TreeOperations", "deleteMultiple");
        if (noteIds.isEmpty()) {
            Logger.exit("TreeOperations", "deleteMultiple");
            onComplete.run();
            return;
        }

        String firstId = noteIds.get(0);
        List<String> remaining = noteIds.subList(1, noteIds.size());

        AppState.noteRepository.delete(
            firstId,
            () -> {
                deleteMultiple(remaining, onComplete);
            },
            error -> {
                Logger.error("TreeOperations", "deleteMultiple", "Failed to delete note: " + error);
                // Continue with remaining
                deleteMultiple(remaining, onComplete);
            }
        );
    }

    /**
     * Collect all descendant IDs of a note
     */
    private List<String> collectDescendants(List<Note> allNotes, String noteId) {
        List<String> descendants = new ArrayList<>();
        collectDescendantsRecursive(allNotes, noteId, descendants);
        return descendants;
    }

    private void collectDescendantsRecursive(List<Note> allNotes, String noteId, List<String> result) {
        for (Note note : allNotes) {
            if (noteId.equals(note.getParentId())) {
                result.add(note.getId());
                collectDescendantsRecursive(allNotes, note.getId(), result);
            }
        }
    }

    /**
     * Check if targetId is a descendant of ancestorId
     */
    private boolean isDescendant(List<Note> allNotes, String targetId, String ancestorId) {
        if (targetId.equals(ancestorId)) {
            return true;
        }

        for (Note note : allNotes) {
            if (note.getId().equals(targetId)) {
                if (note.getParentId() != null) {
                    return isDescendant(allNotes, note.getParentId(), ancestorId);
                }
                return false;
            }
        }

        return false;
    }

    /**
     * Find a note by title
     */
    private Note findNoteByTitle(List<Note> allNotes, String title) {
        for (Note note : allNotes) {
            if (note.getTitle().equalsIgnoreCase(title)) {
                return note;
            }
        }
        return null;
    }

    /**
     * Export the current note as a library
     */
    public boolean exportLibrary() {
        Logger.enter("TreeOperations", "exportLibrary");
        String currentId = AppState.treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.warn("TreeOperations", "exportLibrary", "No note selected");
            Logger.exit("TreeOperations", "exportLibrary", false);
            return false;
        }

        List<Note> allNotes = AppState.noteRepository.getCachedNotes();
        libraryManager.exportLibrary(
            currentId,
            allNotes,
            error -> {
                Logger.error("TreeOperations", "exportLibrary", "Failed to export library: " + error);
                alert("Failed to export library: " + error);
            }
        );

        Logger.exit("TreeOperations", "exportLibrary", true);
        return true;
    }

    /**
     * Import a library from file
     */
    public boolean importLibrary() {
        Logger.enter("TreeOperations", "importLibrary");
        // Open file picker
        openFilePicker((String content) -> {
            if (content != null && !content.isEmpty()) {
                libraryManager.importLibrary(
                    content,
                    () -> {
                        Logger.info("TreeOperations", "importLibrary", "Library imported successfully");
                        AppUtilities.refreshTreeView();
                        alert("Library imported successfully!");
                        Logger.exit("TreeOperations", "importLibrary", true);
                    },
                    error -> {
                        Logger.error("TreeOperations", "importLibrary", "Failed to import library: " + error);
                        alert("Failed to import library: " + error);
                    }
                );
            }
        });

        return true;
    }

    /**
     * Enable tree operations
     */
    public void enable() {
        this.enabled = true;
    }

    /**
     * Disable tree operations
     */
    public void disable() {
        this.enabled = false;
    }

    // JSO helper methods
    @JSBody(params = {"message"}, script = "return window.prompt(message);")
    private static native String prompt(String message);

    @JSBody(params = {"message", "defaultValue"}, script = "return window.prompt(message, defaultValue);")
    private static native String prompt(String message, String defaultValue);

    @JSBody(params = {"message"}, script = "return window.confirm(message);")
    private static native boolean confirm(String message);

    @JSBody(params = {"message"}, script = "window.alert(message);")
    private static native void alert(String message);

    @JSBody(script =
        "var active = document.activeElement;" +
        "if (!active) return false;" +
        "var tagName = active.tagName.toLowerCase();" +
        "if (tagName === 'input' || tagName === 'textarea') return true;" +
        "if (active.classList.contains('cm-content')) return true;" +
        "if (active.closest('.cm-editor')) return true;" +
        "return false;")
    private static native boolean isInputFocused();

    /**
     * Open file picker and read file content
     */
    @JSBody(params = {"callback"}, script =
        "var input = document.createElement('input');" +
        "input.type = 'file';" +
        "input.accept = '.lemma,.json';" +
        "input.onchange = function(e) {" +
        "  var file = e.target.files[0];" +
        "  if (file) {" +
        "    var reader = new FileReader();" +
        "    reader.onload = function(event) {" +
        "      callback(event.target.result);" +
        "    };" +
        "    reader.readAsText(file);" +
        "  }" +
        "};" +
        "input.click();")
    private static native void openFilePicker(FileContentCallback callback);

    /**
     * Callback for file content
     */
    @org.teavm.jso.JSFunctor
    public interface FileContentCallback extends org.teavm.jso.JSObject {
        void onFileRead(String content);
    }
}
