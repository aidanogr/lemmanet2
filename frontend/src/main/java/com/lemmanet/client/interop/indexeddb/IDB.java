package com.lemmanet.client.interop.indexeddb;

import org.teavm.jso.JSBody;
import org.teavm.jso.core.JSPromise;

/**
 * Helper class for IDB static methods
 */
public class IDB {
    /**
     * Open or create a database with upgrade callback
     *
     * @param name Database name
     * @param version Schema version
     * @param upgradeCallback Callback for schema upgrades
     * @return Promise that resolves to IDBDatabase
     */
    @JSBody(params = {"name", "version", "upgradeCallback"}, script =
        "return window.idb.openDB(name, version, {" +
        "  upgrade(db, oldVersion, newVersion, transaction) {" +
        "    upgradeCallback(db);" +
        "  }" +
        "});")
    public static native JSPromise<IDBDatabase> openDB(String name, int version, IDBDatabase.UpgradeCallback upgradeCallback);
}
