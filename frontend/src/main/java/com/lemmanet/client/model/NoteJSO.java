package com.lemmanet.client.model;

import org.teavm.jso.JSObject;
import org.teavm.jso.JSProperty;

/**
 * JSO interface for Note objects in IndexedDB
 */
public interface NoteJSO extends JSObject {

    @JSProperty
    String getId();

    @JSProperty
    void setId(String id);

    @JSProperty
    String getTitle();

    @JSProperty
    void setTitle(String title);

    @JSProperty
    String getParentId();

    @JSProperty
    void setParentId(String parentId);

    @JSProperty
    String getContent();

    @JSProperty
    void setContent(String content);

    @JSProperty
    String getTags();

    @JSProperty
    void setTags(String tags);

    @JSProperty
    String getDependencies();

    @JSProperty
    void setDependencies(String dependencies);

    @JSProperty
    double getCreated();

    @JSProperty
    void setCreated(double created);

    @JSProperty
    double getUpdated();

    @JSProperty
    void setUpdated(double updated);
}
