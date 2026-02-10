package com.lemmanet.client.model;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

/**
 * JavaScript overlay for Attachment storage in IndexedDB
 */
public interface AttachmentJSO extends JSObject {

    @JSProperty
    String getId();

    @JSProperty
    void setId(String id);

    @JSProperty
    String getNoteId();

    @JSProperty
    void setNoteId(String noteId);

    @JSProperty
    String getName();

    @JSProperty
    void setName(String name);

    @JSProperty
    String getType();

    @JSProperty
    void setType(String type);

    @JSProperty
    String getMimeType();

    @JSProperty
    void setMimeType(String mimeType);

    @JSProperty
    double getSize();

    @JSProperty
    void setSize(double size);

    @JSProperty
    String getBlobData();

    @JSProperty
    void setBlobData(String blobData);

    @JSProperty
    String getUrl();

    @JSProperty
    void setUrl(String url);

    @JSProperty
    double getCreatedAt();

    @JSProperty
    void setCreatedAt(double createdAt);
}
