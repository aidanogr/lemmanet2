package com.lemmanet.client.model;

import java.util.List;

/**
 * Library model - represents a note and all its descendants
 */
public class Library {
    private String name;
    private String rootNoteId;
    private int version = 1;
    private String exported;
    private String author;
    private List<Note> notes;

    public Library() {
        this.version = 1;
    }

    public Library(String name, String rootNoteId, List<Note> notes) {
        this.name = name;
        this.rootNoteId = rootNoteId;
        this.notes = notes;
        this.version = 1;
    }

    // Getters and setters
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRootNoteId() {
        return rootNoteId;
    }

    public void setRootNoteId(String rootNoteId) {
        this.rootNoteId = rootNoteId;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public String getExported() {
        return exported;
    }

    public void setExported(String exported) {
        this.exported = exported;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public List<Note> getNotes() {
        return notes;
    }

    public void setNotes(List<Note> notes) {
        this.notes = notes;
    }
}
