package com.lemmanet.client.storage;

import com.lemmanet.client.Logger;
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
     * @return Promise that resolves to the database when ready
     */
    public JSPromise<IDBDatabase> resolveDatabase() {
        Logger.enter("IndexedDBWrapper", "initialize");
        JSPromise<IDBDatabase> promise = IDB.openDB(DB_NAME, DB_VERSION, this::upgradeDatabase);

        return promise.then(db -> {
            this.database = db;
            Logger.info("IndexedDBWrapper", "initialize", "IndexedDB initialized: " + DB_NAME + " v" + DB_VERSION);
            Logger.exit("IndexedDBWrapper", "initialize");
            return db;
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
        Logger.enter("IndexedDBWrapper", "upgradeDatabase");
        Logger.info("IndexedDBWrapper", "upgradeDatabase", "Upgrading database schema...");

        // Create notes object store
        if (!db.objectStoreExists("notes")) {
            IDBObjectStore notesStore = db.createObjectStore("notes", "id");
            notesStore.createIndex("parent_id", "parentId");
            notesStore.createIndex("updated", "updated");
            Logger.info("IndexedDBWrapper", "upgradeDatabase", "Created 'notes' object store");
        }

        // Create attachments object store
        if (!db.objectStoreExists("attachments")) {
            db.createObjectStore("attachments", "id");
            Logger.info("IndexedDBWrapper", "upgradeDatabase", "Created 'attachments' object store");
        }

        // Create todos object store
        if (!db.objectStoreExists("todos")) {
            db.createObjectStore("todos", "id");
            Logger.info("IndexedDBWrapper", "upgradeDatabase", "Created 'todos' object store");
        }

        // Create undoTrees object store
        if (!db.objectStoreExists("undoTrees")) {
            db.createObjectStore("undoTrees", "noteId");
            Logger.info("IndexedDBWrapper", "upgradeDatabase", "Created 'undoTrees' object store");
        }

        // Create settings object store
        if (!db.objectStoreExists("settings")) {
            db.createObjectStore("settings", "key");
            Logger.info("IndexedDBWrapper", "upgradeDatabase", "Created 'settings' object store");
        }

        // Create syncMeta object store
        if (!db.objectStoreExists("syncMeta")) {
            db.createObjectStore("syncMeta", "key");
            Logger.info("IndexedDBWrapper", "upgradeDatabase", "Created 'syncMeta' object store");
        }

        Logger.info("IndexedDBWrapper", "upgradeDatabase", "Database schema upgrade complete");
        Logger.exit("IndexedDBWrapper", "upgradeDatabase");
    }
}
