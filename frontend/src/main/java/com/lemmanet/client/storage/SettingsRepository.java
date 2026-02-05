package com.lemmanet.client.storage;

import com.lemmanet.client.Logger;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSPromise;
import org.teavm.jso.core.JSString;

import java.util.function.Consumer;

/**
 * Repository for application settings stored in IndexedDB
 */
public class SettingsRepository {
    private static final String STORE_NAME = "settings";
    public static final String MRU_NOTE_ID = "mru_note_id";

    private final IDBDatabase database;

    public SettingsRepository(IDBDatabase database) {
        this.database = database;
    }

    /**
     * Get a setting value by key
     */
    public void get(String key, Consumer<String> onSuccess, Consumer<String> onError) {
        Logger.enter("SettingsRepository", "get");
        JSPromise<JSObject> promise = database.get(STORE_NAME, key);
        promise.then(result -> {
            if (result != null) {
                SettingJSO jso = result.cast();
                String value = jso.getValue();
                Logger.info("SettingsRepository", "get", "Setting loaded: " + key + " = " + value);
                Logger.exit("SettingsRepository", "get");
                onSuccess.accept(value);
            } else {
                Logger.exit("SettingsRepository", "get");
                onSuccess.accept(null);
            }
            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to load setting: " + error;
            Logger.error("SettingsRepository", "get", errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * Set a setting value
     */
    public void set(String key, String value, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("SettingsRepository", "set");
        SettingJSO jso = createSettingJSO(key, value);

        JSPromise<JSObject> promise = database.put(STORE_NAME, jso);
        promise.then(result -> {
            Logger.info("SettingsRepository", "set", "Setting saved: " + key + " = " + value);
            Logger.exit("SettingsRepository", "set");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to save setting: " + error;
            Logger.error("SettingsRepository", "set", errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * Delete a setting
     */
    public void delete(String key, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("SettingsRepository", "delete");
        JSPromise<JSObject> promise = database.delete(STORE_NAME, key);
        promise.then(result -> {
            Logger.info("SettingsRepository", "delete", "Setting deleted: " + key);
            Logger.exit("SettingsRepository", "delete");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            String errorMsg = "Failed to delete setting: " + error;
            Logger.error("SettingsRepository", "delete", errorMsg);
            onError.accept(errorMsg);
            return null;
        });
    }

    /**
     * JavaScript object for settings
     */
    public interface SettingJSO extends JSObject {
        @JSBody(script = "return this.key;")
        String getKey();

        @JSBody(params = "value", script = "this.key = value;")
        void setKey(String value);

        @JSBody(script = "return this.value;")
        String getValue();

        @JSBody(params = "value", script = "this.value = value;")
        void setValue(String value);
    }

    /**
     * Create a setting JSO
     */
    @JSBody(params = {"key", "value"}, script = "return { key: key, value: value };")
    private static native SettingJSO createSettingJSO(String key, String value);
}
