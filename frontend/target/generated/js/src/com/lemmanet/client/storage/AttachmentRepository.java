package com.lemmanet.client.storage;

import com.lemmanet.client.Logger;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import com.lemmanet.client.model.Attachment;
import com.lemmanet.client.model.AttachmentJSO;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.core.JSPromise;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Repository for Attachment CRUD operations
 */
public class AttachmentRepository {
    private static final String STORE_NAME = "attachments";
    private static final long MAX_ATTACHMENT_SIZE = 10 * 1024 * 1024; // 10MB

    private final IDBDatabase database;

    public AttachmentRepository(IDBDatabase database) {
        this.database = database;
    }

    /**
     * Save an attachment
     */
    public void save(Attachment attachment, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("AttachmentRepository", "save");

        // Validate size
        if (attachment.getSize() > MAX_ATTACHMENT_SIZE) {
            onError.accept("Attachment size exceeds 10MB limit");
            return;
        }

        AttachmentJSO jso = attachment.toJSO();

        JSPromise<JSObject> promise = database.put(STORE_NAME, jso);
        promise.then(result -> {
            Logger.info("AttachmentRepository", "save", "Attachment saved: " + attachment.getId());
            Logger.exit("AttachmentRepository", "save");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            Logger.error("AttachmentRepository", "save", "Failed to save attachment: " + error);
            onError.accept("Failed to save attachment: " + error);
            return null;
        });
    }

    /**
     * Get an attachment by ID
     */
    public void get(String attachmentId, Consumer<Attachment> onSuccess, Consumer<String> onError) {
        Logger.enter("AttachmentRepository", "get");

        JSPromise<JSObject> promise = database.get(STORE_NAME, attachmentId);
        promise.then(result -> {
            if (result != null) {
                AttachmentJSO jso = result.cast();
                Attachment attachment = Attachment.fromJSO(jso);
                Logger.info("AttachmentRepository", "get", "Attachment loaded: " + attachmentId);
                Logger.exit("AttachmentRepository", "get");
                onSuccess.accept(attachment);
            } else {
                Logger.warn("AttachmentRepository", "get", "Attachment not found: " + attachmentId);
                onError.accept("Attachment not found");
            }
            return null;
        }).catchError(error -> {
            Logger.error("AttachmentRepository", "get", "Failed to get attachment: " + error);
            onError.accept("Failed to get attachment: " + error);
            return null;
        });
    }

    /**
     * Get all attachments for a note
     */
    public void getAllForNote(String noteId, Consumer<List<Attachment>> onSuccess, Consumer<String> onError) {
        Logger.enter("AttachmentRepository", "getAllForNote");

        JSPromise<JSObject> promise = database.getAll(STORE_NAME);
        promise.then(result -> {
            List<Attachment> attachments = new ArrayList<>();

            // Cast result to array
            JSArray<JSObject> results = result.cast();

            for (int i = 0; i < getArrayLength(results); i++) {
                JSObject obj = getArrayItem(results, i);
                AttachmentJSO jso = obj.cast();
                Attachment attachment = Attachment.fromJSO(jso);

                // Filter by noteId
                if (noteId.equals(attachment.getNoteId())) {
                    attachments.add(attachment);
                }
            }

            Logger.info("AttachmentRepository", "getAllForNote", "Found " + attachments.size() + " attachments for note: " + noteId);
            Logger.exit("AttachmentRepository", "getAllForNote");
            onSuccess.accept(attachments);
            return null;
        }).catchError(error -> {
            Logger.error("AttachmentRepository", "getAllForNote", "Failed to get attachments: " + error);
            onError.accept("Failed to get attachments: " + error);
            return null;
        });
    }

    /**
     * Delete an attachment
     */
    public void delete(String attachmentId, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("AttachmentRepository", "delete");

        JSPromise<JSObject> promise = database.delete(STORE_NAME, attachmentId);
        promise.then(result -> {
            Logger.info("AttachmentRepository", "delete", "Attachment deleted: " + attachmentId);
            Logger.exit("AttachmentRepository", "delete");
            onSuccess.run();
            return null;
        }).catchError(error -> {
            Logger.error("AttachmentRepository", "delete", "Failed to delete attachment: " + error);
            onError.accept("Failed to delete attachment: " + error);
            return null;
        });
    }

    /**
     * Delete all attachments for a note
     */
    public void deleteAllForNote(String noteId, Runnable onSuccess, Consumer<String> onError) {
        Logger.enter("AttachmentRepository", "deleteAllForNote");

        getAllForNote(noteId, attachments -> {
            if (attachments.isEmpty()) {
                Logger.info("AttachmentRepository", "deleteAllForNote", "No attachments to delete");
                onSuccess.run();
                return;
            }

            // Delete each attachment
            deleteAttachmentsRecursive(attachments, 0, onSuccess, onError);
        }, onError);
    }

    /**
     * Recursively delete attachments
     */
    private void deleteAttachmentsRecursive(List<Attachment> attachments, int index, Runnable onSuccess, Consumer<String> onError) {
        if (index >= attachments.size()) {
            Logger.info("AttachmentRepository", "deleteAllForNote", "All attachments deleted");
            Logger.exit("AttachmentRepository", "deleteAllForNote");
            onSuccess.run();
            return;
        }

        Attachment attachment = attachments.get(index);
        delete(attachment.getId(),
            () -> deleteAttachmentsRecursive(attachments, index + 1, onSuccess, onError),
            onError
        );
    }

    // Helper methods

    @JSBody(params = {"array"}, script = "return array.length;")
    private static native int getArrayLength(JSArray<JSObject> array);

    @JSBody(params = {"array", "index"}, script = "return array[index];")
    private static native JSObject getArrayItem(JSArray<JSObject> array, int index);
}
