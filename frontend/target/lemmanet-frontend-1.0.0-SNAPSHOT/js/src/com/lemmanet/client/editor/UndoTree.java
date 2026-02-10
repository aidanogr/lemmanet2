package com.lemmanet.client.editor;

import java.util.HashMap;
import java.util.Map;

/**
 * Tree structure for managing undo/redo history with branching
 */
public class UndoTree {
    private String noteId;
    private String rootId;
    private String currentId;
    private Map<String, UndoNode> nodes;

    public UndoTree(String noteId) {
        this.noteId = noteId;
        this.nodes = new HashMap<>();
    }

    /**
     * Initialize with a root node
     */
    public void initialize(String initialContent) {
        UndoNode root = new UndoNode(initialContent);
        this.rootId = root.getId();
        this.currentId = root.getId();
        this.nodes.put(root.getId(), root);
    }

    /**
     * Push a new state (creates a new node)
     */
    public void push(String content) {
        UndoNode newNode = new UndoNode(content);
        newNode.setParentId(currentId);

        // Add as child to current node
        UndoNode currentNode = nodes.get(currentId);
        if (currentNode != null) {
            currentNode.addChild(newNode.getId());
        }

        nodes.put(newNode.getId(), newNode);
        currentId = newNode.getId();
    }

    /**
     * Undo (move to parent in current branch)
     */
    public UndoNode undo() {
        UndoNode current = nodes.get(currentId);
        if (current != null && current.getParentId() != null) {
            currentId = current.getParentId();
            return nodes.get(currentId);
        }
        return null;
    }

    /**
     * Redo (move to most recent child)
     */
    public UndoNode redo() {
        UndoNode current = nodes.get(currentId);
        if (current != null && !current.getChildIds().isEmpty()) {
            // Move to the most recent child (last in list)
            String childId = current.getChildIds().get(current.getChildIds().size() - 1);
            currentId = childId;
            return nodes.get(currentId);
        }
        return null;
    }

    /**
     * Temporal undo (move to previous sibling or parent's previous sibling)
     */
    public UndoNode temporalUndo() {
        UndoNode current = nodes.get(currentId);
        if (current == null || current.getParentId() == null) {
            return null;
        }

        UndoNode parent = nodes.get(current.getParentId());
        if (parent == null) {
            return null;
        }

        // Find current node's index in parent's children
        int currentIndex = parent.getChildIds().indexOf(currentId);
        if (currentIndex > 0) {
            // Move to previous sibling
            String prevSiblingId = parent.getChildIds().get(currentIndex - 1);
            currentId = prevSiblingId;
            return nodes.get(currentId);
        } else {
            // Move to parent
            currentId = parent.getId();
            return parent;
        }
    }

    /**
     * Temporal redo (move to next sibling or first child)
     */
    public UndoNode temporalRedo() {
        UndoNode current = nodes.get(currentId);
        if (current == null) {
            return null;
        }

        // First try to find next sibling
        if (current.getParentId() != null) {
            UndoNode parent = nodes.get(current.getParentId());
            if (parent != null) {
                int currentIndex = parent.getChildIds().indexOf(currentId);
                if (currentIndex >= 0 && currentIndex < parent.getChildIds().size() - 1) {
                    // Move to next sibling
                    String nextSiblingId = parent.getChildIds().get(currentIndex + 1);
                    currentId = nextSiblingId;
                    return nodes.get(currentId);
                }
            }
        }

        // If no next sibling, try to move to first child
        if (!current.getChildIds().isEmpty()) {
            String firstChildId = current.getChildIds().get(0);
            currentId = firstChildId;
            return nodes.get(currentId);
        }

        return null;
    }

    /**
     * Get current state content
     */
    public String getCurrentContent() {
        UndoNode current = nodes.get(currentId);
        return current != null ? current.getContent() : null;
    }

    /**
     * Get current node
     */
    public UndoNode getCurrentNode() {
        return nodes.get(currentId);
    }

    // Getters and setters
    public String getNoteId() {
        return noteId;
    }

    public void setNoteId(String noteId) {
        this.noteId = noteId;
    }

    public String getRootId() {
        return rootId;
    }

    public void setRootId(String rootId) {
        this.rootId = rootId;
    }

    public String getCurrentId() {
        return currentId;
    }

    public void setCurrentId(String currentId) {
        this.currentId = currentId;
    }

    public Map<String, UndoNode> getNodes() {
        return nodes;
    }

    public void setNodes(Map<String, UndoNode> nodes) {
        this.nodes = nodes;
    }
}
