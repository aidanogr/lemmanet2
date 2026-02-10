package com.lemmanet.client.model;

import org.teavm.jso.JSBody;

/**
 * Represents an attachment (image, PDF, or iframe)
 */
public class Attachment {
    private String id;
    private String noteId;
    private String name;
    private String type; // "image", "pdf", "iframe"
    private String mimeType;
    private long size;
    private String blobData; // Base64 encoded for storage
    private String url; // For iframe type
    private long createdAt;

    public Attachment() {
        this.id = generateId();
        this.createdAt = System.currentTimeMillis();
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNoteId() {
        return noteId;
    }

    public void setNoteId(String noteId) {
        this.noteId = noteId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public long getSize() {
        return size;
    }

    public void setSize(long size) {
        this.size = size;
    }

    public String getBlobData() {
        return blobData;
    }

    public void setBlobData(String blobData) {
        this.blobData = blobData;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Convert to JSO for IndexedDB storage
     */
    public AttachmentJSO toJSO() {
        AttachmentJSO jso = createJSO();
        jso.setId(id);
        jso.setNoteId(noteId);
        jso.setName(name);
        jso.setType(type);
        jso.setMimeType(mimeType);
        jso.setSize(size);
        jso.setBlobData(blobData);
        jso.setUrl(url);
        jso.setCreatedAt(createdAt);
        return jso;
    }

    @JSBody(script = "return {};")
    private static native AttachmentJSO createJSO();

    /**
     * Create from JSO
     */
    public static Attachment fromJSO(AttachmentJSO jso) {
        Attachment attachment = new Attachment();
        attachment.setId(jso.getId());
        attachment.setNoteId(jso.getNoteId());
        attachment.setName(jso.getName());
        attachment.setType(jso.getType());
        attachment.setMimeType(jso.getMimeType());
        attachment.setSize((long) jso.getSize());
        attachment.setBlobData(jso.getBlobData());
        attachment.setUrl(jso.getUrl());
        attachment.setCreatedAt((long) jso.getCreatedAt());
        return attachment;
    }

    /**
     * Generate a unique ID
     */
    private static String generateId() {
        return "att_" + System.currentTimeMillis() + "_" + ((int) (Math.random() * 10000));
    }
}
