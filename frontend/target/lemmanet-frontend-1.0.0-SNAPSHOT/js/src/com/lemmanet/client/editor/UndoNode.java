package com.lemmanet.client.editor;

import java.util.ArrayList;
import java.util.List;

/**
 * A node in the undo tree
 */
public class UndoNode {
    private String id;
    private String content;
    private String parentId;
    private List<String> childIds;
    private long timestamp;

    public UndoNode() {
        this.id = generateId();
        this.childIds = new ArrayList<>();
        this.timestamp = System.currentTimeMillis();
    }

    public UndoNode(String content) {
        this();
        this.content = content;
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public List<String> getChildIds() {
        return childIds;
    }

    public void setChildIds(List<String> childIds) {
        this.childIds = childIds;
    }

    public void addChild(String childId) {
        if (!this.childIds.contains(childId)) {
            this.childIds.add(childId);
        }
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * Generate a unique ID for the node
     */
    private static String generateId() {
        return "undo_" + System.currentTimeMillis() + "_" + ((int) (Math.random() * 10000));
    }
}
