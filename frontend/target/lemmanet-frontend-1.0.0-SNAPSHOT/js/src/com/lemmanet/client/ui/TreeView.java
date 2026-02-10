package com.lemmanet.client.ui;

import com.lemmanet.client.Logger;
import com.lemmanet.client.model.Note;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

import java.util.*;

/**
 * TreeView component for rendering note hierarchy
 */
public class TreeView {
    private static final String TREE_CONTAINER_ID = "tree-container";

    private HTMLElement container;
    private String selectedNoteId;
    private Set<String> expandedNodes;
    private Map<String, List<Note>> childrenCache;
    private Runnable onNoteSelected;
    private ContextMenu contextMenu;
    private TreeOperations treeOperations;

    public TreeView() {
        this.expandedNodes = new HashSet<>();
        this.childrenCache = new HashMap<>();
        HTMLDocument document = Window.current().getDocument();
        this.container = document.getElementById(TREE_CONTAINER_ID);

        if (this.container == null) {
            throw new RuntimeException("Tree container element not found!");
        }

        this.contextMenu = new ContextMenu();
    }

    /**
     * Set the tree operations handler for context menu actions
     */
    public void setTreeOperations(TreeOperations operations) {
        this.treeOperations = operations;
    }

    /**
     * Set callback for when a note is selected
     */
    public void setOnNoteSelected(Runnable callback) {
        this.onNoteSelected = callback;
    }

    /**
     * Trigger the note selected callback (used by Enter key)
     */
    public void triggerNoteSelected() {
        if (onNoteSelected != null) {
            onNoteSelected.run();
        }
    }

    /**
     * Get the currently selected note ID
     */
    public String getSelectedNoteId() {
        return selectedNoteId;
    }

    /**
     * Select a note in the tree
     */
    public void selectNote(String noteId) {
        this.selectedNoteId = noteId;
        // Trigger re-render to update visual selection
        // Will be called when we have the full note list
    }

    /**
     * Render the complete tree
     */
    public void render(List<Note> allNotes) {
        Logger.enter("TreeView", "render");
        Logger.info("TreeView", "render", "Rendering tree with " + allNotes.size() + " notes");

        // Clear previous render
        clearContainer();

        // Build children cache
        childrenCache.clear();
        for (Note note : allNotes) {
            String parentId = note.getParentId();
            if (!childrenCache.containsKey(parentId)) {
                childrenCache.put(parentId, new ArrayList<>());
            }
            childrenCache.get(parentId).add(note);
        }

        // Sort children by title
        for (List<Note> children : childrenCache.values()) {
            children.sort(Comparator.comparing(Note::getTitle));
        }

        // Render root nodes (parentId == null)
        List<Note> rootNotes = childrenCache.get(null);
        if (rootNotes != null) {
            for (Note root : rootNotes) {
                renderNode(root, 0);
            }
        }

        Logger.info("TreeView", "render", "Tree rendered successfully");
        Logger.exit("TreeView", "render");
    }

    /**
     * Render a single node and its children
     */
    private void renderNode(Note note, int level) {
        HTMLElement nodeElement = createNodeElement(note, level);
        container.appendChild(nodeElement);

        // Render children if expanded
        if (expandedNodes.contains(note.getId())) {
            List<Note> children = childrenCache.get(note.getId());
            if (children != null) {
                for (Note child : children) {
                    renderNode(child, level + 1);
                }
            }
        }
    }

    /**
     * Create DOM element for a tree node
     */
    private HTMLElement createNodeElement(Note note, int level) {
        HTMLElement div = createElement("div");
        div.setAttribute("class", getNodeClasses(note));
        div.setAttribute("data-note-id", note.getId());
        div.setAttribute("data-level", String.valueOf(level));

        // Title element
        HTMLElement titleSpan = createElement("span");
        titleSpan.setAttribute("class", "tree-node-title");
        titleSpan.setInnerHTML(escapeHtml(note.getTitle()));
        div.appendChild(titleSpan);

        // Click handler
        addEventListener(div, "click", (ClickHandler) () -> {
            handleNodeClick(note);
        });

        // Right-click handler for context menu
        addContextMenuHandler(div, "contextmenu", (ContextMenuHandler) (event) -> {
            handleContextMenu(event, note);
        });

        return div;
    }

    /**
     * Get CSS classes for a node
     */
    private String getNodeClasses(Note note) {
        StringBuilder classes = new StringBuilder("tree-node");

        // Check if node has children
        List<Note> children = childrenCache.get(note.getId());
        if (children != null && !children.isEmpty()) {
            classes.append(" has-children");
            if (expandedNodes.contains(note.getId())) {
                classes.append(" expanded");
            }
        } else {
            classes.append(" no-children");
        }

        // Check if node is selected
        if (note.getId().equals(selectedNoteId)) {
            classes.append(" active");
        }

        return classes.toString();
    }

    /**
     * Handle click on a tree node
     */
    private void handleNodeClick(Note note) {
        Logger.enter("TreeView", "handleNodeClick");
        Logger.info("TreeView", "handleNodeClick", "Node clicked: " + note.getTitle());

        // Select the note first
        this.selectedNoteId = note.getId();

        // Check if node has children - toggle expand/collapse
        List<Note> children = childrenCache.get(note.getId());
        if (children != null && !children.isEmpty()) {
            if (expandedNodes.contains(note.getId())) {
                expandedNodes.remove(note.getId());
            } else {
                expandedNodes.add(note.getId());
            }
            // Re-render to show expand/collapse
            List<Note> allNotes = com.lemmanet.client.AppState.noteRepository.getCachedNotes();
            if (allNotes != null) {
                render(allNotes);
            }
        }

        // Trigger callback to load note into editor
        if (onNoteSelected != null) {
            onNoteSelected.run();
        }
        Logger.exit("TreeView", "handleNodeClick");
    }

    /**
     * Handle context menu (right-click) on a tree node
     */
    private void handleContextMenu(org.teavm.jso.dom.events.MouseEvent event, Note note) {
        // Prevent default context menu
        preventDefaultAndStop(event);

        // Select the node
        this.selectedNoteId = note.getId();

        // Re-render to show selection
        List<Note> allNotes = com.lemmanet.client.LemmaNetApp.getCachedNotes();
        if (allNotes != null) {
            render(allNotes);
        }

        // Build context menu items
        if (treeOperations != null) {
            List<ContextMenu.MenuItem> items = new ArrayList<>();

            // Check if node has children
            List<Note> children = childrenCache.get(note.getId());
            boolean hasChildren = children != null && !children.isEmpty();

            items.add(new ContextMenu.MenuItem("New Child Note", () -> treeOperations.appendChild()));
            items.add(new ContextMenu.MenuItem("New Root Note", () -> treeOperations.createNewRoot()));
            items.add(ContextMenu.MenuItem.divider());
            items.add(new ContextMenu.MenuItem("Rename", () -> treeOperations.renameNote()));
            items.add(new ContextMenu.MenuItem("Move", () -> treeOperations.moveNote()));
            items.add(new ContextMenu.MenuItem("Delete", () -> treeOperations.deleteNote()));
            items.add(ContextMenu.MenuItem.divider());
            items.add(new ContextMenu.MenuItem("Export as Library", () -> treeOperations.exportLibrary()));
            items.add(new ContextMenu.MenuItem("Import Library", () -> treeOperations.importLibrary()));

            // Show menu at mouse position
            contextMenu.show(getClientX(event), getClientY(event), items);
        }
    }

    /**
     * Get a note by traversing the tree
     */
    public Note findNote(List<Note> allNotes, String noteId) {
        for (Note note : allNotes) {
            if (note.getId().equals(noteId)) {
                return note;
            }
        }
        return null;
    }

    /**
     * Get siblings of the current note
     */
    public List<Note> getSiblings(List<Note> allNotes, String noteId) {
        Note current = findNote(allNotes, noteId);
        if (current == null) return new ArrayList<>();

        String parentId = current.getParentId();
        List<Note> siblings = childrenCache.get(parentId);
        return siblings != null ? new ArrayList<>(siblings) : new ArrayList<>();
    }

    /**
     * Get parent of the current note
     */
    public Note getParent(List<Note> allNotes, String noteId) {
        Note current = findNote(allNotes, noteId);
        if (current == null || current.getParentId() == null) {
            return null;
        }
        return findNote(allNotes, current.getParentId());
    }

    /**
     * Get first child of the current note
     */
    public Note getFirstChild(List<Note> allNotes, String noteId) {
        List<Note> children = childrenCache.get(noteId);
        if (children == null || children.isEmpty()) {
            return null;
        }
        return children.get(0);
    }

    /**
     * Get all visible nodes in display order (depth-first traversal respecting expanded state)
     */
    public List<Note> getVisibleNodesInOrder(List<Note> allNotes) {
        List<Note> visibleNodes = new ArrayList<>();

        // Get root nodes
        List<Note> rootNotes = childrenCache.get(null);
        if (rootNotes != null) {
            for (Note root : rootNotes) {
                addVisibleNodesRecursive(root, visibleNodes);
            }
        }

        return visibleNodes;
    }

    /**
     * Recursively add visible nodes to the list
     */
    private void addVisibleNodesRecursive(Note note, List<Note> result) {
        result.add(note);

        // Add children if this node is expanded
        if (expandedNodes.contains(note.getId())) {
            List<Note> children = childrenCache.get(note.getId());
            if (children != null) {
                for (Note child : children) {
                    addVisibleNodesRecursive(child, result);
                }
            }
        }
    }

    /**
     * Clear the tree container
     */
    private void clearContainer() {
        setInnerHTML(container, "");
    }

    /**
     * Expand a node and all its ancestors
     */
    public void expandToNode(List<Note> allNotes, String noteId) {
        Note note = findNote(allNotes, noteId);
        while (note != null && note.getParentId() != null) {
            expandedNodes.add(note.getParentId());
            note = findNote(allNotes, note.getParentId());
        }
    }

    /**
     * Check if a node is expanded
     */
    public boolean isExpanded(String noteId) {
        return expandedNodes.contains(noteId);
    }

    /**
     * Toggle expand/collapse state of a node
     */
    public void toggleExpand(String noteId) {
        if (expandedNodes.contains(noteId)) {
            expandedNodes.remove(noteId);
        } else {
            expandedNodes.add(noteId);
        }
    }

    /**
     * Event handler functor
     */
    @org.teavm.jso.JSFunctor
    public interface ClickHandler extends org.teavm.jso.JSObject {
        void onClick();
    }

    /**
     * Context menu event handler functor
     */
    @org.teavm.jso.JSFunctor
    public interface ContextMenuHandler extends org.teavm.jso.JSObject {
        void onContextMenu(org.teavm.jso.dom.events.MouseEvent event);
    }

    // JSO helper methods
    @JSBody(params = {"tagName"}, script = "return document.createElement(tagName);")
    private static native HTMLElement createElement(String tagName);

    @JSBody(params = {"element", "html"}, script = "element.innerHTML = html;")
    private static native void setInnerHTML(HTMLElement element, String html);

    @JSBody(params = {"element", "event", "handler"}, script =
        "element.addEventListener(event, handler);")
    private static native void addEventListener(HTMLElement element, String event, ClickHandler handler);

    @JSBody(params = {"element", "event", "handler"}, script =
        "element.addEventListener(event, handler);")
    private static native void addContextMenuHandler(HTMLElement element, String event, ContextMenuHandler handler);

    @JSBody(params = {"event"}, script =
        "event.preventDefault(); event.stopPropagation();")
    private static native void preventDefaultAndStop(org.teavm.jso.dom.events.MouseEvent event);

    @JSBody(params = {"event"}, script = "return event.clientX;")
    private static native int getClientX(org.teavm.jso.dom.events.MouseEvent event);

    @JSBody(params = {"event"}, script = "return event.clientY;")
    private static native int getClientY(org.teavm.jso.dom.events.MouseEvent event);

    @JSBody(params = {"text"}, script =
        "return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');")
    private static native String escapeHtml(String text);
}
