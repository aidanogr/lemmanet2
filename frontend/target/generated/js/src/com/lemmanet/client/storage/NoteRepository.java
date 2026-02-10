package com.lemmanet.client.storage;

import com.lemmanet.client.AppUtilities;
import com.lemmanet.client.Logger;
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
 * Repository for Note CRUD operations with built-in LRU caching
 */
public class NoteRepository {
    private static final String STORE_NAME = "notes";
    private static final long DEFAULT_CACHE_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB

    private final IDBDatabase database;
    private final NoteCache cache;

    public NoteRepository(IDBDatabase database) {
        this(database, DEFAULT_CACHE_SIZE_BYTES);
    }

    public NoteRepository(IDBDatabase database, long cacheSizeBytes) {
        this.database = database;
        this.cache = new NoteCache(cacheSizeBytes);
    }

    /**
     * Save or update a note (updates cache)
     */
    public void save(Note note, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("NoteRepository", "save");
        note.touch();
        NoteJSO jso = note.toJSO();

        JSPromise<JSObject> promise = database.put(STORE_NAME, jso);
        promise.then(result -> {
            Logger.info("NoteRepository", "save", "Note saved: " + note.getId());

            // Update cache
            cache.put(note.getId(), note);

            // Update MRU note ID in settings
            AppUtilities.setMRUNoteSetting(note);

            return null;
        }).catchError(error -> {
            Logger.error("NoteRepository", "save", "Failed to save note: " + error);
            onError.accept("Failed to save note: " + error);
            return null;
        });
    }

    /**
     * Saves notes recursively on success, logs and continues when error
     * TODO should probably do more to handle failure to save
     */
    public void saveMultiple(List<Note> notes, Runnable onComplete, Consumer<String> onError) {
        Logger.enter("LibraryManager", "saveMultiple");
        if (notes.isEmpty()) {
            Logger.exit("LibraryManager", "saveMultiple");
            onComplete.run();
            return;
        }

        Note first = notes.get(0);
        List<Note> remaining = notes.subList(1, notes.size());

        this.save(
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
     * Get a note by ID (checks cache first)
     */
    public void get(String noteId, Consumer<Note> onSuccess, Consumer<String> onError) {
        Logger.enter("NoteRepository", "get");

        // Check cache first
        Note cachedNote = cache.get(noteId);
        if (cachedNote != null) {
            Logger.info("NoteRepository", "get", "Cache hit: " + noteId);
            Logger.exit("NoteRepository", "get");
            onSuccess.accept(cachedNote);
            return;
        }

        // Not in cache, load from DB
        Logger.info("NoteRepository", "get", "Cache miss: " + noteId);
        JSPromise<JSObject> promise = database.get(STORE_NAME, noteId);
        promise.then(result -> {
            if (result != null) {
                NoteJSO jso = result.cast();
                Note note = Note.fromJSO(jso);

                // Add to cache
                cache.put(noteId, note);

                Logger.info("NoteRepository", "get", "Loaded from DB: " + noteId);
                Logger.exit("NoteRepository", "get");
                onSuccess.accept(note);
            } else {
                Logger.error("NoteRepository", "get", "Note not found: " + noteId);
                onError.accept("Note not found: " + noteId);
            }
            return null;
        }).catchError(error -> {
            Logger.error("NoteRepository", "get", "DB error: " + error);
            onError.accept("Failed to load note: " + error);
            return null;
        });
    }

    /**
     * Get all notes (loads into cache)
     */
    public void getAll(Consumer<List<Note>> onSuccess, Consumer<String> onError) {
        Logger.enter("NoteRepository", "getAll");

        JSPromise<JSObject> promise = database.getAll(STORE_NAME);
        promise.then(result -> {
            Logger.debug("DB query successful");
            JSArray<NoteJSO> array = result.cast();
            Logger.debug("Array cast successful, length: " + array.getLength());

            List<Note> notes = new ArrayList<>();

            // Clear cache and reload all notes
            cache.clear();

            for (int i = 0; i < array.getLength(); i++) {
                NoteJSO jso = array.get(i);
                Note note = Note.fromJSO(jso);
                notes.add(note);
                cache.put(note.getId(), note);
            }

            Logger.info("NoteRepository", "getAll", "Loaded " + notes.size() + " notes | " + cache.getStats());
            Logger.exit("NoteRepository", "getAll");
            onSuccess.accept(notes);
            return null;
        }).catchError(error -> {
            Logger.error("NoteRepository", "getAll", "DB error: " + error);
            onError.accept("Failed to load notes: " + error);
            return null;
        });
    }

    /**
     * Delete a note (removes from cache)
     */
    public void delete(String noteId, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("NoteRepository", "delete");

        JSPromise<JSObject> promise = database.delete(STORE_NAME, noteId);
        promise.then(result -> {
            // Remove from cache
            cache.remove(noteId);

            Logger.info("NoteRepository", "delete", "Deleted: " + noteId);
            Logger.exit("NoteRepository", "delete");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            Logger.error("NoteRepository", "delete", "DB error: " + error);
            onError.accept("Failed to delete note: " + error);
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

    /**
     * Get all notes currently in cache (without hitting DB)
     * Useful for tree operations that need quick access
     */
    public List<Note> getCachedNotes() {
        return new ArrayList<>(cache.getAllCached());
    }

    /**
     * Clear the cache
     */
    public void clearCache() {
        cache.clear();
    }

    /**
     * Get cache statistics (memory usage and note count)
     */
    public String getCacheStats() {
        return cache.getStats();
    }
}
