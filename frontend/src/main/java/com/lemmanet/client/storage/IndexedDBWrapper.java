package com.lemmanet.client.storage;

import com.lemmanet.client.Utils;
import com.lemmanet.client.interop.indexeddb.IDB;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import com.lemmanet.client.interop.indexeddb.IDBObjectStore;
import com.lemmanet.client.interop.indexeddb.IDBUpgradeDB;
import org.teavm.jso.JSBody;
import org.teavm.jso.core.JSPromise;

/**
 * Wrapper for IndexedDB initialization and schema management
 */
public class IndexedDBWrapper {
    private static final String DB_NAME = "lemmanet";
    private static final int DB_VERSION = 1;

    private IDBDatabase database;

    /**
     * Initialize the database with schema
     *
     * @param onSuccess Callback when database is ready
     * @param onError Callback on error
     */
    public void initialize(Runnable onSuccess, ErrorCallback onError) {
        JSPromise<IDBDatabase> promise = IDB.openDB(DB_NAME, DB_VERSION, this::upgradeDatabase);

        promise.then(db -> {
            this.database = db;
            Utils.log("IndexedDB initialized: " + DB_NAME + " v" + DB_VERSION);
            onSuccess.run();
            return null;
        }).catchError(error -> {
            Utils.log("IndexedDB initialization failed: " + error);
            onError.onError("Failed to initialize database");
            return null;
        });
    }

    /**
     * Get the database instance
     */
    public IDBDatabase getDatabase() {
        return database;
    }

    /**
     * Upgrade callback - creates schema
     */
    private void upgradeDatabase(IDBUpgradeDB db) {
        Utils.log("Upgrading database schema...");

        // Create notes object store
        if (!db.objectStoreExists("notes")) {
            IDBObjectStore notesStore = db.createObjectStore("notes", "id");
            notesStore.createIndex("parent_id", "parentId");
            notesStore.createIndex("updated", "updated");
            Utils.log("Created 'notes' object store");
        }

        // Create attachments object store
        if (!db.objectStoreExists("attachments")) {
            db.createObjectStore("attachments", "id");
            Utils.log("Created 'attachments' object store");
        }

        // Create todos object store
        if (!db.objectStoreExists("todos")) {
            db.createObjectStore("todos", "id");
            Utils.log("Created 'todos' object store");
        }

        // Create undoTrees object store
        if (!db.objectStoreExists("undoTrees")) {
            db.createObjectStore("undoTrees", "noteId");
            Utils.log("Created 'undoTrees' object store");
        }

        // Create settings object store
        if (!db.objectStoreExists("settings")) {
            db.createObjectStore("settings", "key");
            Utils.log("Created 'settings' object store");
        }

        // Create syncMeta object store
        if (!db.objectStoreExists("syncMeta")) {
            db.createObjectStore("syncMeta", "key");
            Utils.log("Created 'syncMeta' object store");
        }

        Utils.log("Database schema upgrade complete");
    }

    /**
     * Error callback interface
     */
    public interface ErrorCallback {
        void onError(String message);
    }
}
