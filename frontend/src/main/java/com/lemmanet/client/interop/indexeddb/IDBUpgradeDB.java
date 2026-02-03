package com.lemmanet.client.interop.indexeddb;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

/**
 * JSO wrapper for IDB upgrade database operations
 */
public interface IDBUpgradeDB extends JSObject {

    /**
     * Create an object store
     *
     * @param storeName Store name
     * @param keyPath Key path (e.g., "id")
     * @return The created object store
     */
    @JSBody(params = {"storeName", "keyPath"}, script =
        "return this.createObjectStore(storeName, { keyPath: keyPath });")
    IDBObjectStore createObjectStore(String storeName, String keyPath);

    /**
     * Check if object store exists
     *
     * @param storeName Store name
     * @return true if exists
     */
    @JSBody(params = {"storeName"}, script =
        "return this.objectStoreNames.contains(storeName);")
    boolean objectStoreExists(String storeName);
}
