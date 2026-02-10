package com.lemmanet.client.model;

import org.teavm.jso.JSBody;

import java.util.ArrayList;
import java.util.List;

/**
 * Core Note model
 */
public class Note {
    private String id;
    private String title;
    private String parentId;
    private String content;
    private List<String> tags;
    private List<String> dependencies;
    private double created;
    private double updated;

    public Note() {
        this.id = safeGenerateId();
        this.title = "Untitled";
        this.content = "";
        this.tags = new ArrayList<>();
        this.dependencies = new ArrayList<>();
        this.created = safeCurrentTimeMillis();
        this.updated = this.created;
    }

    public Note(String id, String title) {
        this.id = id;
        this.title = title;
        this.content = "";
        this.tags = new ArrayList<>();
        this.dependencies = new ArrayList<>();
        this.created = safeCurrentTimeMillis();
        this.updated = this.created;
    }

    /**
     * Update the timestamp
     */
    public void touch() {
        this.updated = safeCurrentTimeMillis();
    }

    /**
     * Convert to JSO for IndexedDB storage
     */
    public NoteJSO toJSO() {
        NoteJSO jso = createJSO();
        jso.setId(this.id);
        jso.setTitle(this.title);
        jso.setParentId(this.parentId);
        jso.setContent(this.content);
        jso.setTags(String.join(",", this.tags));
        jso.setDependencies(String.join(",", this.dependencies));
        jso.setCreated(this.created);
        jso.setUpdated(this.updated);
        return jso;
    }

    /**
     * Create Note from JSO
     */
    public static Note fromJSO(NoteJSO jso) {
        Note note = new Note();
        note.id = jso.getId();
        note.title = jso.getTitle();
        note.parentId = jso.getParentId();
        note.content = jso.getContent() != null ? jso.getContent() : "";

        // Parse tags
        String tagsStr = jso.getTags();
        note.tags = new ArrayList<>();
        if (tagsStr != null && !tagsStr.isEmpty()) {
            for (String tag : tagsStr.split(",")) {
                if (!tag.trim().isEmpty()) {
                    note.tags.add(tag.trim());
                }
            }
        }

        // Parse dependencies
        String depsStr = jso.getDependencies();
        note.dependencies = new ArrayList<>();
        if (depsStr != null && !depsStr.isEmpty()) {
            for (String dep : depsStr.split(",")) {
                if (!dep.trim().isEmpty()) {
                    note.dependencies.add(dep.trim());
                }
            }
        }

        note.created = jso.getCreated();
        note.updated = jso.getUpdated();
        return note;
    }

    // Getters and setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public List<String> getDependencies() {
        return dependencies;
    }

    public void setDependencies(List<String> dependencies) {
        this.dependencies = dependencies;
    }

    public double getCreated() {
        return created;
    }

    public void setCreated(double created) {
        this.created = created;
    }

    public double getUpdated() {
        return updated;
    }

    public void setUpdated(double updated) {
        this.updated = updated;
    }

    // Helper methods
    @JSBody(script = "return {};")
    private static native NoteJSO createJSO();

    @JSBody(script = "return Date.now();")
    private static native double currentTimeMillis();

    @JSBody(script =
        "return 'note_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);")
    private static native String generateId();

    /**
     * Check if we're running in a test environment
     */
    private static boolean isTestEnvironment() {
        try {
            Class.forName("org.junit.jupiter.api.Test");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Safe wrapper for currentTimeMillis that works in tests
     */
    private static double safeCurrentTimeMillis() {
        if (isTestEnvironment()) {
            return System.currentTimeMillis();
        }
        return currentTimeMillis();
    }

    /**
     * Safe wrapper for generateId that works in tests
     */
    private static String safeGenerateId() {
        if (isTestEnvironment()) {
            return "note_" + System.currentTimeMillis() + "_" + Math.random();
        }
        return generateId();
    }
}
