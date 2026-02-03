package com.lemmanet.client.interop.indexeddb;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.JSFunctor;

/**
 * JSO wrapper for the idb library (IndexedDB with Promises)
 */
public interface IDBDatabase extends JSObject {

    /**
     * Get a value from object store
     *
     * @param storeName Object store name
     * @param key Record key
     * @return Promise that resolves to the value
     */
    @JSBody(params = {"storeName", "key"}, script =
        "return this.get(storeName, key);")
    JSPromise<JSObject> get(String storeName, String key);

    /**
     * Get all values from object store
     *
     * @param storeName Object store name
     * @return Promise that resolves to array of values
     */
    @JSBody(params = {"storeName"}, script =
        "return this.getAll(storeName);")
    JSPromise<JSObject> getAll(String storeName);

    /**
     * Put a value into object store
     *
     * @param storeName Object store name
     * @param value Value to store
     * @return Promise that resolves when complete
     */
    @JSBody(params = {"storeName", "value"}, script =
        "return this.put(storeName, value);")
    JSPromise<JSObject> put(String storeName, JSObject value);

    /**
     * Delete a value from object store
     *
     * @param storeName Object store name
     * @param key Record key
     * @return Promise that resolves when complete
     */
    @JSBody(params = {"storeName", "key"}, script =
        "return this.delete(storeName, key);")
    JSPromise<JSObject> delete(String storeName, String key);

    /**
     * Close the database connection
     */
    @JSBody(script = "this.close();")
    void close();

    /**
     * Callback for database upgrades
     */
    @JSFunctor
    interface UpgradeCallback extends JSObject {
        void onUpgrade(IDBUpgradeDB db);
    }
}
