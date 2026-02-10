package com.lemmanet.client.ui;

import com.lemmanet.client.LemmaNetApp;
import com.lemmanet.client.Logger;
import com.lemmanet.client.model.Note;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.KeyboardEvent;

import java.util.List;

/**
 * Handles vim-style tree navigation (j/k/h/l)
 * Only active when editor is NOT focused (global keyboard handler)
 */
public class TreeNavigator {
    private TreeView treeView;
    private boolean enabled = true;

    public TreeNavigator(TreeView treeView) {
        this.treeView = treeView;
        setupKeyboardHandler();
    }

    /**
     * Set up global keyboard event handler
     */
    private void setupKeyboardHandler() {
        Window.current().getDocument().addEventListener("keydown", (Event evt) -> {
            KeyboardEvent keyEvent = (KeyboardEvent) evt;

            if (!enabled) {
                return;
            }

            // Check if we're focused in an input element or CodeMirror
            if (isInputFocused()) {
                return;
            }

            String key = keyEvent.getKey();
            boolean handled = false;

            switch (key) {
                case "j":
                    handled = navigateDown();
                    break;
                case "k":
                    handled = navigateUp();
                    break;
                case "h":
                    handled = collapseOrMoveUp();
                    break;
                case "l":
                    handled = expandOrMoveDown();
                    break;
                case "Enter":
                    handled = openNote();
                    break;
            }

            if (handled) {
                keyEvent.preventDefault();
            }
        });
    }

    /**
     * Navigate to next visible node in the tree (J)
     */
    private boolean navigateDown() {
        Logger.enter("TreeNavigator", "navigateDown");
        String currentId = treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.exit("TreeNavigator", "navigateDown", false);
            return false;
        }

        List<Note> allNotes = com.lemmanet.client.AppState.noteRepository.getCachedNotes();
        if (allNotes == null) {
            Logger.exit("TreeNavigator", "navigateDown", false);
            return false;
        }

        // Get all visible nodes in display order
        List<Note> visibleNodes = treeView.getVisibleNodesInOrder(allNotes);
        if (visibleNodes.isEmpty()) {
            Logger.exit("TreeNavigator", "navigateDown", false);
            return false;
        }

        // Find current note in visible nodes
        int currentIndex = -1;
        for (int i = 0; i < visibleNodes.size(); i++) {
            if (visibleNodes.get(i).getId().equals(currentId)) {
                currentIndex = i;
                break;
            }
        }

        // Move to next visible node
        if (currentIndex >= 0 && currentIndex < visibleNodes.size() - 1) {
            Note nextNode = visibleNodes.get(currentIndex + 1);
            selectNote(nextNode);
            Logger.info("TreeNavigator", "navigateDown", "Navigated to: " + nextNode.getTitle());
            Logger.exit("TreeNavigator", "navigateDown", true);
            return true;
        }

        Logger.exit("TreeNavigator", "navigateDown", false);
        return false;
    }

    /**
     * Navigate to previous visible node in the tree (K)
     */
    private boolean navigateUp() {
        Logger.enter("TreeNavigator", "navigateUp");
        String currentId = treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.exit("TreeNavigator", "navigateUp", false);
            return false;
        }

        List<Note> allNotes = com.lemmanet.client.AppState.noteRepository.getCachedNotes();
        if (allNotes == null) {
            Logger.exit("TreeNavigator", "navigateUp", false);
            return false;
        }

        // Get all visible nodes in display order
        List<Note> visibleNodes = treeView.getVisibleNodesInOrder(allNotes);
        if (visibleNodes.isEmpty()) {
            Logger.exit("TreeNavigator", "navigateUp", false);
            return false;
        }

        // Find current note in visible nodes
        int currentIndex = -1;
        for (int i = 0; i < visibleNodes.size(); i++) {
            if (visibleNodes.get(i).getId().equals(currentId)) {
                currentIndex = i;
                break;
            }
        }

        // Move to previous visible node
        if (currentIndex > 0) {
            Note prevNode = visibleNodes.get(currentIndex - 1);
            selectNote(prevNode);
            Logger.info("TreeNavigator", "navigateUp", "Navigated to: " + prevNode.getTitle());
            Logger.exit("TreeNavigator", "navigateUp", true);
            return true;
        }

        Logger.exit("TreeNavigator", "navigateUp", false);
        return false;
    }

    /**
     * Collapse current node and move to parent, or move up if no children (H)
     */
    private boolean collapseOrMoveUp() {
        Logger.enter("TreeNavigator", "collapseOrMoveUp");
        String currentId = treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.exit("TreeNavigator", "collapseOrMoveUp", false);
            return false;
        }

        List<Note> allNotes = com.lemmanet.client.AppState.noteRepository.getCachedNotes();
        if (allNotes == null) {
            Logger.exit("TreeNavigator", "collapseOrMoveUp", false);
            return false;
        }

        Note currentNote = treeView.findNote(allNotes, currentId);
        if (currentNote == null) {
            Logger.exit("TreeNavigator", "collapseOrMoveUp", false);
            return false;
        }

        // Check if node has children
        Note firstChild = treeView.getFirstChild(allNotes, currentId);
        if (firstChild != null && treeView.isExpanded(currentId)) {
            // Has children and is expanded - collapse and move to parent
            treeView.toggleExpand(currentId);

            Note parent = treeView.getParent(allNotes, currentId);
            if (parent != null) {
                selectNote(parent);
                Logger.info("TreeNavigator", "collapseOrMoveUp", "Collapsed and moved to parent: " + parent.getTitle());
                Logger.exit("TreeNavigator", "collapseOrMoveUp", true);
                return true;
            } else {
                // No parent, just collapsed
                treeView.render(allNotes);
                Logger.info("TreeNavigator", "collapseOrMoveUp", "Collapsed root node");
                Logger.exit("TreeNavigator", "collapseOrMoveUp", true);
                return true;
            }
        } else {
            // No children or already collapsed - move up (like K)
            Logger.exit("TreeNavigator", "collapseOrMoveUp");
            return navigateUp();
        }
    }

    /**
     * Expand current node and move to first child in one action (L)
     */
    private boolean expandOrMoveDown() {
        Logger.enter("TreeNavigator", "expandOrMoveDown");
        String currentId = treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.exit("TreeNavigator", "expandOrMoveDown", false);
            return false;
        }

        List<Note> allNotes = com.lemmanet.client.AppState.noteRepository.getCachedNotes();
        if (allNotes == null) {
            Logger.exit("TreeNavigator", "expandOrMoveDown", false);
            return false;
        }

        Note currentNote = treeView.findNote(allNotes, currentId);
        if (currentNote == null) {
            Logger.exit("TreeNavigator", "expandOrMoveDown", false);
            return false;
        }

        // Check if node has children
        Note firstChild = treeView.getFirstChild(allNotes, currentId);
        if (firstChild != null) {
            // Expand if not already expanded
            if (!treeView.isExpanded(currentId)) {
                treeView.toggleExpand(currentId);
                treeView.expandToNode(allNotes, firstChild.getId());
                Logger.info("TreeNavigator", "expandOrMoveDown", "Expanded node");
            }

            // Move to first child
            selectNote(firstChild);
            Logger.info("TreeNavigator", "expandOrMoveDown", "Moved to first child: " + firstChild.getTitle());
            Logger.exit("TreeNavigator", "expandOrMoveDown", true);
            return true;
        } else {
            // No children, move down
            Logger.exit("TreeNavigator", "expandOrMoveDown");
            return navigateDown();
        }
    }

    /**
     * Select a note and trigger the selection callback
     */
    private void selectNote(Note note) {
        List<Note> allNotes = com.lemmanet.client.AppState.noteRepository.getCachedNotes();
        treeView.selectNote(note.getId());
        treeView.expandToNode(allNotes, note.getId());
        treeView.render(allNotes);
    }

    /**
     * Open/load the currently selected note into the editor (Enter key)
     */
    private boolean openNote() {
        Logger.enter("TreeNavigator", "openNote");
        String currentId = treeView.getSelectedNoteId();
        if (currentId == null) {
            Logger.exit("TreeNavigator", "openNote", false);
            return false;
        }

        // Trigger the onNoteSelected callback to load the note
        treeView.triggerNoteSelected();

        // Focus the editor so user can immediately start typing
        FocusManager.focusEditorStatic();

        Logger.info("TreeNavigator", "openNote", "Opened note for editing");
        Logger.exit("TreeNavigator", "openNote", true);
        return true;
    }

    /**
     * Check if an input element or CodeMirror is focused
     */
    @JSBody(script =
        "var active = document.activeElement;" +
        "if (!active) return false;" +
        "var tagName = active.tagName.toLowerCase();" +
        "if (tagName === 'input' || tagName === 'textarea') return true;" +
        "if (active.classList.contains('cm-content')) return true;" +
        "if (active.closest('.cm-editor')) return true;" +
        "return false;")
    private static native boolean isInputFocused();

    /**
     * Enable tree navigation
     */
    public void enable() {
        this.enabled = true;
    }

    /**
     * Disable tree navigation (useful when in a dialog/prompt)
     */
    public void disable() {
        this.enabled = false;
    }
}
