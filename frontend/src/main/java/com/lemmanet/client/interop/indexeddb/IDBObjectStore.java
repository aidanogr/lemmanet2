package com.lemmanet.client.interop.indexeddb;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

/**
 * JSO wrapper for IDB object store operations
 */
public interface IDBObjectStore extends JSObject {

    /**
     * Create an index on the object store
     *
     * @param indexName Index name
     * @param keyPath Key path for the index
     */
    @JSBody(params = {"indexName", "keyPath"}, script =
        "this.createIndex(indexName, keyPath);")
    void createIndex(String indexName, String keyPath);
}
