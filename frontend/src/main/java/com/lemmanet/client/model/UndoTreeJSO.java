package com.lemmanet.client.model;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

/**
 * JavaScript overlay for UndoTree storage in IndexedDB
 */
public interface UndoTreeJSO extends JSObject {

    @JSProperty
    String getNoteId();

    @JSProperty
    void setNoteId(String noteId);

    @JSProperty
    String getData();

    @JSProperty
    void setData(String data);

    @JSProperty
    double getUpdated();

    @JSProperty
    void setUpdated(double updated);
}
