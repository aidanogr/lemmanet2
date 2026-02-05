package com.lemmanet.client.library;

import com.lemmanet.client.Logger;
import com.lemmanet.client.model.Library;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.NoteRepository;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Manages library export and import operations
 */
public class LibraryManager {
    private NoteRepository noteRepository;

    public LibraryManager(NoteRepository noteRepository) {
        this.noteRepository = noteRepository;
    }

    /**
     * Export a library (note + descendants) to .lemma file
     */
    public void exportLibrary(String rootNoteId, List<Note> allNotes, Consumer<String> onError) {
        Logger.enter("LibraryManager", "exportLibrary");
        Note rootNote = findNote(allNotes, rootNoteId);
        if (rootNote == null) {
            Logger.error("LibraryManager", "exportLibrary", "Root note not found");
            onError.accept("Root note not found");
            Logger.exit("LibraryManager", "exportLibrary");
            return;
        }

        // Collect all descendants
        List<Note> libraryNotes = new ArrayList<>();
        libraryNotes.add(rootNote);
        collectDescendants(allNotes, rootNoteId, libraryNotes);

        // Create library object
        Library library = new Library();
        library.setName(rootNote.getTitle());
        library.setRootNoteId(rootNoteId);
        library.setExported(getCurrentISODate());
        library.setAuthor("LemmaNet User");
        library.setNotes(libraryNotes);

        // Convert to JSON
        String json = toJSON(library);

        // Download as file
        String filename = sanitizeFilename(rootNote.getTitle()) + ".lemma";
        downloadFile(filename, json);

        Logger.info("LibraryManager", "exportLibrary", "Exported library: " + library.getName() + " (" + libraryNotes.size() + " notes)");
        Logger.exit("LibraryManager", "exportLibrary");
    }

    /**
     * Import a library from .lemma file
     */
    public void importLibrary(String jsonContent, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("LibraryManager", "importLibrary");
        try {
            // Parse JSON
            Library library = fromJSON(jsonContent);

            if (library.getNotes() == null || library.getNotes().isEmpty()) {
                Logger.error("LibraryManager", "importLibrary", "Library contains no notes");
                onError.accept("Library contains no notes");
                Logger.exit("LibraryManager", "importLibrary");
                return;
            }

            // Remap IDs to avoid conflicts
            Map<String, String> idMapping = new HashMap<>();
            for (Note note : library.getNotes()) {
                String oldId = note.getId();
                String newId = generateId();
                idMapping.put(oldId, newId);
                note.setId(newId);
            }

            // Update parent IDs
            for (Note note : library.getNotes()) {
                if (note.getParentId() != null && idMapping.containsKey(note.getParentId())) {
                    note.setParentId(idMapping.get(note.getParentId()));
                } else if (note.getParentId() != null) {
                    // Parent not in library, make it a root
                    note.setParentId(null);
                }
            }

            // Save all notes
            saveMultiple(library.getNotes(), onSuccess, onError);

            Logger.info("LibraryManager", "importLibrary", "Imported library: " + library.getName() + " (" + library.getNotes().size() + " notes)");
            Logger.exit("LibraryManager", "importLibrary");

        } catch (Exception e) {
            Logger.error("LibraryManager", "importLibrary", "Failed to parse library file: " + e.getMessage());
            onError.accept("Failed to parse library file: " + e.getMessage());
        }
    }

    /**
     * Save multiple notes sequentially
     */
    private void saveMultiple(List<Note> notes, Runnable onComplete, Consumer<String> onError) {
        Logger.enter("LibraryManager", "saveMultiple");
        if (notes.isEmpty()) {
            Logger.exit("LibraryManager", "saveMultiple");
            onComplete.run();
            return;
        }

        Note first = notes.get(0);
        List<Note> remaining = notes.subList(1, notes.size());

        noteRepository.save(
            first,
            () -> {
                saveMultiple(remaining, onComplete, onError);
            },
            error -> {
                Logger.error("LibraryManager", "saveMultiple", "Failed to save note during import: " + error);
                // Continue with remaining notes
                saveMultiple(remaining, onComplete, onError);
            }
        );
    }

    /**
     * Collect all descendants of a note
     */
    private void collectDescendants(List<Note> allNotes, String parentId, List<Note> result) {
        for (Note note : allNotes) {
            if (parentId.equals(note.getParentId())) {
                result.add(note);
                collectDescendants(allNotes, note.getId(), result);
            }
        }
    }

    /**
     * Find a note by ID
     */
    private Note findNote(List<Note> allNotes, String noteId) {
        for (Note note : allNotes) {
            if (note.getId().equals(noteId)) {
                return note;
            }
        }
        return null;
    }

    /**
     * Convert library to JSON string
     */
    private String toJSON(Library library) {
        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"meta\":{");
        json.append("\"name\":").append(escapeJSON(library.getName())).append(",");
        json.append("\"version\":").append(library.getVersion()).append(",");
        json.append("\"exported\":").append(escapeJSON(library.getExported())).append(",");
        json.append("\"author\":").append(escapeJSON(library.getAuthor()));
        json.append("},");
        json.append("\"notes\":[");

        List<Note> notes = library.getNotes();
        for (int i = 0; i < notes.size(); i++) {
            Note note = notes.get(i);
            json.append("{");
            json.append("\"id\":").append(escapeJSON(note.getId())).append(",");
            json.append("\"title\":").append(escapeJSON(note.getTitle())).append(",");
            json.append("\"parentId\":").append(note.getParentId() != null ? escapeJSON(note.getParentId()) : "null").append(",");
            json.append("\"content\":").append(escapeJSON(note.getContent())).append(",");
            json.append("\"tags\":").append(escapeJSON(String.join(",", note.getTags()))).append(",");
            json.append("\"dependencies\":").append(escapeJSON(String.join(",", note.getDependencies()))).append(",");
            json.append("\"created\":").append(note.getCreated()).append(",");
            json.append("\"updated\":").append(note.getUpdated());
            json.append("}");

            if (i < notes.size() - 1) {
                json.append(",");
            }
        }

        json.append("]}");
        return json.toString();
    }

    /**
     * Parse library from JSON string
     */
    private Library fromJSON(String json) {
        // Use native JSON.parse for simplicity
        JSObject obj = parseJSON(json);
        Library library = new Library();

        JSObject meta = getProperty(obj, "meta");
        library.setName(getStringProperty(meta, "name"));
        library.setVersion((int) getNumberProperty(meta, "version"));
        library.setExported(getStringProperty(meta, "exported"));
        library.setAuthor(getStringProperty(meta, "author"));

        JSObject[] notesArray = getArrayProperty(obj, "notes");
        List<Note> notes = new ArrayList<>();
        for (JSObject noteObj : notesArray) {
            Note note = new Note();
            note.setId(getStringProperty(noteObj, "id"));
            note.setTitle(getStringProperty(noteObj, "title"));

            String parentId = getStringProperty(noteObj, "parentId");
            note.setParentId("null".equals(parentId) ? null : parentId);

            note.setContent(getStringProperty(noteObj, "content"));
            note.setCreated(getNumberProperty(noteObj, "created"));
            note.setUpdated(getNumberProperty(noteObj, "updated"));

            // Parse tags and dependencies
            String tagsStr = getStringProperty(noteObj, "tags");
            if (tagsStr != null && !tagsStr.isEmpty()) {
                for (String tag : tagsStr.split(",")) {
                    if (!tag.trim().isEmpty()) {
                        note.getTags().add(tag.trim());
                    }
                }
            }

            String depsStr = getStringProperty(noteObj, "dependencies");
            if (depsStr != null && !depsStr.isEmpty()) {
                for (String dep : depsStr.split(",")) {
                    if (!dep.trim().isEmpty()) {
                        note.getDependencies().add(dep.trim());
                    }
                }
            }

            notes.add(note);
        }

        library.setNotes(notes);
        return library;
    }

    /**
     * Escape string for JSON
     */
    private String escapeJSON(String str) {
        if (str == null) return "null";
        return "\"" + str
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            + "\"";
    }

    /**
     * Sanitize filename
     */
    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }

    // JSO helper methods
    @JSBody(params = {"json"}, script = "return JSON.parse(json);")
    private static native JSObject parseJSON(String json);

    @JSBody(params = {"obj", "key"}, script = "return obj[key];")
    private static native JSObject getProperty(JSObject obj, String key);

    @JSBody(params = {"obj", "key"}, script = "return obj[key] || '';")
    private static native String getStringProperty(JSObject obj, String key);

    @JSBody(params = {"obj", "key"}, script = "return obj[key] || 0;")
    private static native double getNumberProperty(JSObject obj, String key);

    @JSBody(params = {"obj", "key"}, script = "return obj[key] || [];")
    private static native JSObject[] getArrayProperty(JSObject obj, String key);

    @JSBody(params = {"filename", "content"}, script =
        "var blob = new Blob([content], {type: 'application/json'});" +
        "var url = URL.createObjectURL(blob);" +
        "var a = document.createElement('a');" +
        "a.href = url;" +
        "a.download = filename;" +
        "a.click();" +
        "URL.revokeObjectURL(url);")
    private static native void downloadFile(String filename, String content);

    @JSBody(script = "return new Date().toISOString();")
    private static native String getCurrentISODate();

    @JSBody(script =
        "return 'note_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);")
    private static native String generateId();
}
