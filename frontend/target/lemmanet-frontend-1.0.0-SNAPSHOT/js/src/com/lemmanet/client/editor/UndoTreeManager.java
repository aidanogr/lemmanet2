package com.lemmanet.client.editor;

import com.lemmanet.client.AppState;
import com.lemmanet.client.Logger;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.KeyboardEvent;

import java.util.function.Consumer;

/**
 * Manages undo/redo tree for an editor
 * Uses AppState to access editorManager and undoTreeRepository
 */
public class UndoTreeManager {
    private UndoTree currentTree;
    private String currentNoteId;
    private long lastPushTime = 0;
    private static final long PUSH_DEBOUNCE_MS = 500;

    public UndoTreeManager() {
        setupKeyboardHandler();
    }

    /**
     * Load undo tree for a note
     */
    public void loadTree(String noteId, String initialContent) {
        Logger.enter("UndoTreeManager", "loadTree");
        this.currentNoteId = noteId;

        // Try to load from repository
        AppState.undoTreeRepository.get(noteId,
            tree -> {
                this.currentTree = tree;
                Logger.info("UndoTreeManager", "loadTree", "Loaded existing undo tree");
            },
            error -> {
                // Create new tree
                Logger.info("UndoTreeManager", "loadTree", "Creating new undo tree");
                this.currentTree = new UndoTree(noteId);
                this.currentTree.initialize(initialContent);
            }
        );

        Logger.exit("UndoTreeManager", "loadTree");
    }

    /**
     * Push current editor state to undo tree (debounced)
     */
    public void pushState() {
        long now = System.currentTimeMillis();
        if (now - lastPushTime < PUSH_DEBOUNCE_MS) {
            return; // Debounce
        }

        lastPushTime = now;

        if (currentTree != null) {
            String content = AppState.editorManager.getContent();
            currentTree.push(content);

            // Save to repository (async, don't wait)
            AppState.undoTreeRepository.save(currentTree,
                () -> Logger.info("UndoTreeManager", "pushState", "Tree saved"),
                error -> Logger.error("UndoTreeManager", "pushState", "Failed to save: " + error)
            );
        }
    }

    /**
     * Perform undo
     */
    private void undo() {
        Logger.info("UndoTreeManager", "undo", "Performing undo");
        if (currentTree != null) {
            UndoNode previous = currentTree.undo();
            if (previous != null) {
                AppState.editorManager.loadContent(previous.getContent());
                saveTree();
            }
        }
    }

    /**
     * Perform redo
     */
    private void redo() {
        Logger.info("UndoTreeManager", "redo", "Performing redo");
        if (currentTree != null) {
            UndoNode next = currentTree.redo();
            if (next != null) {
                AppState.editorManager.loadContent(next.getContent());
                saveTree();
            }
        }
    }

    /**
     * Perform temporal undo (branch switching)
     */
    private void temporalUndo() {
        Logger.info("UndoTreeManager", "temporalUndo", "Performing temporal undo");
        if (currentTree != null) {
            UndoNode previous = currentTree.temporalUndo();
            if (previous != null) {
                AppState.editorManager.loadContent(previous.getContent());
                saveTree();
            }
        }
    }

    /**
     * Perform temporal redo (branch switching)
     */
    private void temporalRedo() {
        Logger.info("UndoTreeManager", "temporalRedo", "Performing temporal redo");
        if (currentTree != null) {
            UndoNode next = currentTree.temporalRedo();
            if (next != null) {
                AppState.editorManager.loadContent(next.getContent());
                saveTree();
            }
        }
    }

    /**
     * Save current tree to repository
     */
    private void saveTree() {
        if (currentTree != null) {
            AppState.undoTreeRepository.save(currentTree,
                () -> {},
                error -> Logger.error("UndoTreeManager", "saveTree", "Failed: " + error)
            );
        }
    }

    /**
     * Setup keyboard handler for undo/redo
     * Using capture phase to intercept BEFORE CodeMirror
     */
    private void setupKeyboardHandler() {
        addCaptureEventListener("keydown", (Event evt) -> {
            KeyboardEvent keyEvent = (KeyboardEvent) evt;

            boolean isCtrl = keyEvent.isCtrlKey() || keyEvent.isMetaKey();
            boolean isShift = keyEvent.isShiftKey();
            String key = keyEvent.getKey().toLowerCase();

            boolean handled = false;

            if (isCtrl && !isShift && key.equals("z")) {
                // Ctrl+Z - Linear undo
                undo();
                handled = true;
            } else if (isCtrl && isShift && key.equals("z")) {
                // Ctrl+Shift+Z - Redo
                redo();
                handled = true;
            } else if (isCtrl && !isShift && key.equals("t")) {
                // Ctrl+T - Temporal undo
                temporalUndo();
                handled = true;
            } else if (isCtrl && isShift && key.equals("t")) {
                // Ctrl+Shift+T - Temporal redo
                temporalRedo();
                handled = true;
            }

            if (handled) {
                keyEvent.preventDefault();
                keyEvent.stopPropagation();
            }
        });
    }

    /**
     * Add event listener in capture phase
     */
    @JSBody(params = {"eventType", "handler"}, script =
        "document.addEventListener(eventType, handler, true);")
    private static native void addCaptureEventListener(String eventType, org.teavm.jso.dom.events.EventListener<?> handler);
}
