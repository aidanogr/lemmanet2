package com.lemmanet.client.storage;

import com.lemmanet.client.Logger;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import com.lemmanet.client.model.UndoTreeJSO;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSPromise;

import java.util.function.Consumer;

/**
 * Repository for UndoTree persistence
 */
public class UndoTreeRepository {
    private static final String STORE_NAME = "undoTrees";

    private final IDBDatabase database;

    public UndoTreeRepository(IDBDatabase database) {
        this.database = database;
    }

    /**
     * Save an undo tree
     */
    public void save(UndoTree tree, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("UndoTreeRepository", "save");

        // Serialize tree to JSON
        String jsonData = serializeTree(tree);

        UndoTreeJSO jso = createJSO();
        jso.setNoteId(tree.getNoteId());
        jso.setData(jsonData);
        jso.setUpdated(System.currentTimeMillis());

        JSPromise<JSObject> promise = database.put(STORE_NAME, jso);
        promise.then(result -> {
            Logger.info("UndoTreeRepository", "save", "UndoTree saved for note: " + tree.getNoteId());
            Logger.exit("UndoTreeRepository", "save");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            Logger.error("UndoTreeRepository", "save", "Failed to save undo tree: " + error);
            onError.accept("Failed to save undo tree: " + error);
            return null;
        });
    }

    /**
     * Get an undo tree for a note
     */
    public void get(String noteId, Consumer<UndoTree> onSuccess, Consumer<String> onError) {
        Logger.enter("UndoTreeRepository", "get");

        JSPromise<JSObject> promise = database.get(STORE_NAME, noteId);
        promise.then(result -> {
            if (result != null) {
                UndoTreeJSO jso = result.cast();
                String jsonData = jso.getData();

                // Deserialize from JSON
                UndoTree tree = deserializeTree(jsonData, noteId);

                Logger.info("UndoTreeRepository", "get", "UndoTree loaded for note: " + noteId);
                Logger.exit("UndoTreeRepository", "get");
                onSuccess.accept(tree);
            } else {
                Logger.warn("UndoTreeRepository", "get", "UndoTree not found for note: " + noteId);
                onError.accept("UndoTree not found");
            }
            return null;
        }).catchError(error -> {
            Logger.error("UndoTreeRepository", "get", "Failed to get undo tree: " + error);
            onError.accept("Failed to get undo tree: " + error);
            return null;
        });
    }

    /**
     * Delete undo tree for a note
     */
    public void delete(String noteId, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("UndoTreeRepository", "delete");

        JSPromise<JSObject> promise = database.delete(STORE_NAME, noteId);
        promise.then(result -> {
            Logger.info("UndoTreeRepository", "delete", "UndoTree deleted for note: " + noteId);
            Logger.exit("UndoTreeRepository", "delete");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            Logger.error("UndoTreeRepository", "delete", "Failed to delete undo tree: " + error);
            onError.accept("Failed to delete undo tree: " + error);
            return null;
        });
    }

    // Helper methods

    @JSBody(script = "return {};")
    private static native UndoTreeJSO createJSO();

    /**
     * Serialize UndoTree to JSON (simplified - stores only essential data)
     */
    private String serializeTree(UndoTree tree) {
        // For now, we'll use a simple approach - just store the current content
        // A full implementation would serialize the entire tree structure
        String content = tree.getCurrentContent();
        return "{\"content\":\"" + escapeJson(content != null ? content : "") + "\"}";
    }

    /**
     * Deserialize UndoTree from JSON
     */
    private UndoTree deserializeTree(String jsonData, String noteId) {
        // Simple deserialization - create a new tree with the stored content
        UndoTree tree = new UndoTree(noteId);
        String content = extractContent(jsonData);
        tree.initialize(content);
        return tree;
    }

    /**
     * Escape JSON string
     */
    private String escapeJson(String str) {
        return str.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "\\r")
                  .replace("\t", "\\t");
    }

    /**
     * Extract content from JSON
     */
    @JSBody(params = {"json"}, script =
        "try {" +
        "  var obj = JSON.parse(json);" +
        "  return obj.content || '';" +
        "} catch (e) {" +
        "  return '';" +
        "}")
    private static native String extractContent(String json);
}
