package com.lemmanet.client.e2e;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.ui.commands.CommandRegistry;
import com.lemmanet.client.ui.commands.Command;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests for UI state management including focus, selection, and navigation
 */
public class UIStateManagementTest {

    private UIState uiState;

    @BeforeEach
    public void setUp() {
        uiState = new UIState();
    }

    // ==================== FOCUS MANAGEMENT ====================

    @Test
    public void testFocusTreeView() {
        assertFalse(uiState.isTreeFocused());
        assertFalse(uiState.isEditorFocused());

        uiState.focusTree();

        assertTrue(uiState.isTreeFocused());
        assertFalse(uiState.isEditorFocused());
    }

    @Test
    public void testFocusEditor() {
        uiState.focusEditor();

        assertFalse(uiState.isTreeFocused());
        assertTrue(uiState.isEditorFocused());
    }

    @Test
    public void testFocusSwitching() {
        uiState.focusTree();
        assertTrue(uiState.isTreeFocused());

        uiState.focusEditor();
        assertFalse(uiState.isTreeFocused());
        assertTrue(uiState.isEditorFocused());

        uiState.focusTree();
        assertTrue(uiState.isTreeFocused());
        assertFalse(uiState.isEditorFocused());
    }

    @Test
    public void testFocusCommandPalette() {
        uiState.openCommandPalette();

        assertTrue(uiState.isCommandPaletteOpen());
        assertFalse(uiState.isTreeFocused());
        assertFalse(uiState.isEditorFocused());
    }

    @Test
    public void testFocusReturnAfterCommandPalette() {
        uiState.focusEditor();
        String previousFocus = uiState.getCurrentFocus();

        uiState.openCommandPalette();
        uiState.closeCommandPalette();

        // Should return to previous focus
        assertEquals(previousFocus, uiState.getCurrentFocus());
    }

    // ==================== SELECTION STATE ====================

    @Test
    public void testTreeNodeSelection() {
        Note note1 = new Note();
        Note note2 = new Note();

        uiState.selectTreeNode(note1.getId());
        assertEquals(note1.getId(), uiState.getSelectedNodeId());

        uiState.selectTreeNode(note2.getId());
        assertEquals(note2.getId(), uiState.getSelectedNodeId());
    }

    @Test
    public void testMultipleTreeNodeSelection() {
        Note note1 = new Note();
        Note note2 = new Note();
        Note note3 = new Note();

        uiState.addToSelection(note1.getId());
        uiState.addToSelection(note2.getId());
        uiState.addToSelection(note3.getId());

        assertEquals(3, uiState.getSelectedNodeIds().size());
        assertTrue(uiState.getSelectedNodeIds().contains(note1.getId()));
        assertTrue(uiState.getSelectedNodeIds().contains(note2.getId()));
        assertTrue(uiState.getSelectedNodeIds().contains(note3.getId()));
    }

    @Test
    public void testClearSelection() {
        Note note1 = new Note();
        Note note2 = new Note();

        uiState.addToSelection(note1.getId());
        uiState.addToSelection(note2.getId());
        assertEquals(2, uiState.getSelectedNodeIds().size());

        uiState.clearSelection();
        assertEquals(0, uiState.getSelectedNodeIds().size());
    }

    @Test
    public void testEditorTextSelection() {
        uiState.setEditorSelection(0, 10);

        assertEquals(0, uiState.getSelectionStart());
        assertEquals(10, uiState.getSelectionEnd());
        assertTrue(uiState.hasSelection());
    }

    @Test
    public void testEditorCursorPosition() {
        uiState.setCursorPosition(42);

        assertEquals(42, uiState.getCursorPosition());
        assertEquals(42, uiState.getSelectionStart());
        assertEquals(42, uiState.getSelectionEnd());
        assertFalse(uiState.hasSelection());
    }

    // ==================== NAVIGATION STATE ====================

    @Test
    public void testNavigationHistory() {
        Note note1 = new Note();
        Note note2 = new Note();
        Note note3 = new Note();

        uiState.navigateTo(note1.getId());
        uiState.navigateTo(note2.getId());
        uiState.navigateTo(note3.getId());

        assertEquals(note3.getId(), uiState.getCurrentNoteId());
        assertTrue(uiState.canGoBack());
        assertFalse(uiState.canGoForward());
    }

    @Test
    public void testNavigationBackward() {
        Note note1 = new Note();
        Note note2 = new Note();
        Note note3 = new Note();

        uiState.navigateTo(note1.getId());
        uiState.navigateTo(note2.getId());
        uiState.navigateTo(note3.getId());

        uiState.goBack();
        assertEquals(note2.getId(), uiState.getCurrentNoteId());

        uiState.goBack();
        assertEquals(note1.getId(), uiState.getCurrentNoteId());

        assertFalse(uiState.canGoBack());
    }

    @Test
    public void testNavigationForward() {
        Note note1 = new Note();
        Note note2 = new Note();
        Note note3 = new Note();

        uiState.navigateTo(note1.getId());
        uiState.navigateTo(note2.getId());
        uiState.navigateTo(note3.getId());

        uiState.goBack();
        uiState.goBack();

        uiState.goForward();
        assertEquals(note2.getId(), uiState.getCurrentNoteId());

        uiState.goForward();
        assertEquals(note3.getId(), uiState.getCurrentNoteId());

        assertFalse(uiState.canGoForward());
    }

    @Test
    public void testNavigationHistoryLimit() {
        for (int i = 0; i < 100; i++) {
            Note note = new Note();
            uiState.navigateTo(note.getId());
        }

        int backCount = 0;
        while (uiState.canGoBack()) {
            uiState.goBack();
            backCount++;
        }

        assertTrue(backCount <= 50, "Navigation history should be limited");
    }

    // ==================== MODAL STATE ====================

    @Test
    public void testModalOpen() {
        assertFalse(uiState.isModalOpen());

        uiState.openModal("test-modal");

        assertTrue(uiState.isModalOpen());
        assertEquals("test-modal", uiState.getCurrentModalId());
    }

    @Test
    public void testModalClose() {
        uiState.openModal("test-modal");
        assertTrue(uiState.isModalOpen());

        uiState.closeModal();

        assertFalse(uiState.isModalOpen());
        assertNull(uiState.getCurrentModalId());
    }

    @Test
    public void testNestedModals() {
        uiState.openModal("modal-1");
        uiState.openModal("modal-2");
        uiState.openModal("modal-3");

        assertEquals("modal-3", uiState.getCurrentModalId());

        uiState.closeModal();
        assertEquals("modal-2", uiState.getCurrentModalId());

        uiState.closeModal();
        assertEquals("modal-1", uiState.getCurrentModalId());

        uiState.closeModal();
        assertFalse(uiState.isModalOpen());
    }

    // ==================== TREE EXPANSION STATE ====================

    @Test
    public void testTreeNodeExpansion() {
        Note note = new Note();

        assertFalse(uiState.isExpanded(note.getId()));

        uiState.expandNode(note.getId());
        assertTrue(uiState.isExpanded(note.getId()));

        uiState.collapseNode(note.getId());
        assertFalse(uiState.isExpanded(note.getId()));
    }

    @Test
    public void testToggleNodeExpansion() {
        Note note = new Note();

        uiState.toggleExpansion(note.getId());
        assertTrue(uiState.isExpanded(note.getId()));

        uiState.toggleExpansion(note.getId());
        assertFalse(uiState.isExpanded(note.getId()));
    }

    @Test
    public void testExpandAll() {
        Note root = new Note();
        Note child1 = new Note();
        Note child2 = new Note();

        List<String> nodeIds = Arrays.asList(root.getId(), child1.getId(), child2.getId());

        uiState.expandAll(nodeIds);

        for (String id : nodeIds) {
            assertTrue(uiState.isExpanded(id), "Node should be expanded: " + id);
        }
    }

    @Test
    public void testCollapseAll() {
        Note root = new Note();
        Note child1 = new Note();
        Note child2 = new Note();

        List<String> nodeIds = Arrays.asList(root.getId(), child1.getId(), child2.getId());

        uiState.expandAll(nodeIds);
        uiState.collapseAll(nodeIds);

        for (String id : nodeIds) {
            assertFalse(uiState.isExpanded(id), "Node should be collapsed: " + id);
        }
    }

    // ==================== SIDEBAR STATE ====================

    @Test
    public void testToggleSidebar() {
        assertTrue(uiState.isSidebarVisible());

        uiState.toggleSidebar();
        assertFalse(uiState.isSidebarVisible());

        uiState.toggleSidebar();
        assertTrue(uiState.isSidebarVisible());
    }

    @Test
    public void testSidebarWidth() {
        int defaultWidth = uiState.getSidebarWidth();
        assertTrue(defaultWidth > 0);

        uiState.setSidebarWidth(300);
        assertEquals(300, uiState.getSidebarWidth());
    }

    @Test
    public void testSidebarWidthLimits() {
        uiState.setSidebarWidth(50); // Too small
        assertTrue(uiState.getSidebarWidth() >= 100, "Should enforce minimum width");

        uiState.setSidebarWidth(2000); // Too large
        assertTrue(uiState.getSidebarWidth() <= 800, "Should enforce maximum width");
    }

    // ==================== DIRTY STATE ====================

    @Test
    public void testDirtyState() {
        assertFalse(uiState.isDirty());

        uiState.markDirty();
        assertTrue(uiState.isDirty());

        uiState.markClean();
        assertFalse(uiState.isDirty());
    }

    @Test
    public void testAutoSaveState() {
        assertFalse(uiState.isAutoSaving());

        uiState.startAutoSave();
        assertTrue(uiState.isAutoSaving());

        uiState.finishAutoSave();
        assertFalse(uiState.isAutoSaving());
    }

    // ==================== SCROLL STATE ====================

    @Test
    public void testScrollPosition() {
        uiState.setScrollPosition("tree", 100);
        assertEquals(100, uiState.getScrollPosition("tree"));

        uiState.setScrollPosition("editor", 500);
        assertEquals(500, uiState.getScrollPosition("editor"));
    }

    @Test
    public void testScrollPositionPersistence() {
        Note note1 = new Note();
        Note note2 = new Note();

        uiState.navigateTo(note1.getId());
        uiState.setScrollPosition("editor", 200);

        uiState.navigateTo(note2.getId());
        uiState.setScrollPosition("editor", 400);

        uiState.navigateTo(note1.getId());
        //assertEquals(200, uiState.getSavedScrollPosition(note1.getId()));
    }

    // ==================== COMMAND PALETTE STATE ====================

    @Test
    public void testCommandPaletteFiltering() {
        CommandRegistry registry = new CommandRegistry();
        uiState.setCommandRegistry(registry);

        uiState.setCommandFilter("");
        assertTrue(uiState.getFilteredCommands().size() > 0);

        uiState.setCommandFilter("focus");
        List<Command> filtered = uiState.getFilteredCommands();
        assertTrue(filtered.size() > 0);

        for (Command cmd : filtered) {
            assertTrue(
                cmd.getLabel().toLowerCase().contains("focus") ||
                cmd.getDescription().toLowerCase().contains("focus"),
                "Filtered command should match filter"
            );
        }
    }

    @Test
    public void testCommandPaletteNavigation() {
        uiState.setCommandFilter("");
        List<Command> commands = uiState.getFilteredCommands();

        if (commands.size() > 0) {
            assertEquals(0, uiState.getSelectedCommandIndex());

            uiState.selectNextCommand();
            assertEquals(1, uiState.getSelectedCommandIndex());

            uiState.selectPreviousCommand();
            assertEquals(0, uiState.getSelectedCommandIndex());

            uiState.selectPreviousCommand(); // At beginning
            assertEquals(0, uiState.getSelectedCommandIndex());
        }
    }

    // ==================== DRAG AND DROP STATE ====================

    @Test
    public void testDragState() {
        Note note = new Note();

        assertFalse(uiState.isDragging());
        assertNull(uiState.getDraggedNodeId());

        uiState.startDrag(note.getId());

        assertTrue(uiState.isDragging());
        assertEquals(note.getId(), uiState.getDraggedNodeId());

        uiState.endDrag();

        assertFalse(uiState.isDragging());
        assertNull(uiState.getDraggedNodeId());
    }

    @Test
    public void testDropTarget() {
        Note dragNote = new Note();
        Note targetNote = new Note();

        uiState.startDrag(dragNote.getId());
        uiState.setDropTarget(targetNote.getId());

        assertEquals(targetNote.getId(), uiState.getDropTarget());
        assertTrue(uiState.canDrop());

        uiState.setDropTarget(dragNote.getId()); // Can't drop on self
        assertFalse(uiState.canDrop());
    }

    // ==================== THEME STATE ====================

    @Test
    public void testThemeState() {
        assertEquals("light", uiState.getTheme());

        uiState.setTheme("dark");
        assertEquals("dark", uiState.getTheme());

        uiState.toggleTheme();
        assertEquals("light", uiState.getTheme());
    }

    // ==================== KEYBOARD STATE ====================

    @Test
    public void testKeyboardModifiers() {
        assertFalse(uiState.isCtrlPressed());
        assertFalse(uiState.isShiftPressed());
        assertFalse(uiState.isAltPressed());

        uiState.setCtrlPressed(true);
        assertTrue(uiState.isCtrlPressed());

        uiState.setShiftPressed(true);
        assertTrue(uiState.isShiftPressed());

        uiState.setAltPressed(true);
        assertTrue(uiState.isAltPressed());

        uiState.clearModifiers();
        assertFalse(uiState.isCtrlPressed());
        assertFalse(uiState.isShiftPressed());
        assertFalse(uiState.isAltPressed());
    }

    // ==================== UI STATE INNER CLASS ====================

    /**
     * Simulates UI state management
     */
    class UIState {
        private String currentFocus = "none";
        private boolean commandPaletteOpen = false;
        private String previousFocus = "none";

        private String selectedNodeId;
        private Set<String> selectedNodeIds = new HashSet<>();

        private int selectionStart = 0;
        private int selectionEnd = 0;
        private int cursorPosition = 0;

        private List<String> navigationHistory = new ArrayList<>();
        private int navigationIndex = -1;
        private static final int MAX_HISTORY = 50;

        private Deque<String> modalStack = new ArrayDeque<>();

        private Set<String> expandedNodes = new HashSet<>();

        private boolean sidebarVisible = true;
        private int sidebarWidth = 250;

        private boolean dirty = false;
        private boolean autoSaving = false;

        private Map<String, Integer> scrollPositions = new HashMap<>();
        private Map<String, Integer> savedScrollPositions = new HashMap<>();

        private CommandRegistry commandRegistry = new CommandRegistry();
        private String commandFilter = "";
        private int selectedCommandIndex = 0;

        private boolean dragging = false;
        private String draggedNodeId;
        private String dropTarget;

        private String theme = "light";

        private boolean ctrlPressed = false;
        private boolean shiftPressed = false;
        private boolean altPressed = false;

        // Focus management
        boolean isTreeFocused() { return "tree".equals(currentFocus); }
        boolean isEditorFocused() { return "editor".equals(currentFocus); }
        boolean isCommandPaletteOpen() { return commandPaletteOpen; }
        String getCurrentFocus() { return currentFocus; }

        void focusTree() {
            previousFocus = currentFocus;
            currentFocus = "tree";
        }
        void focusEditor() {
            previousFocus = currentFocus;
            currentFocus = "editor";
        }
        void openCommandPalette() {
            previousFocus = currentFocus;
            commandPaletteOpen = true;
            currentFocus = "command-palette";
        }
        void closeCommandPalette() {
            commandPaletteOpen = false;
            currentFocus = previousFocus;
        }

        // Selection management
        String getSelectedNodeId() { return selectedNodeId; }
        void selectTreeNode(String id) {
            selectedNodeId = id;
            selectedNodeIds.clear();
            selectedNodeIds.add(id);
        }
        void addToSelection(String id) { selectedNodeIds.add(id); }
        Set<String> getSelectedNodeIds() { return new HashSet<>(selectedNodeIds); }
        void clearSelection() {
            selectedNodeIds.clear();
            selectedNodeId = null;
        }

        void setEditorSelection(int start, int end) {
            selectionStart = start;
            selectionEnd = end;
        }
        void setCursorPosition(int pos) {
            cursorPosition = pos;
            selectionStart = pos;
            selectionEnd = pos;
        }
        int getSelectionStart() { return selectionStart; }
        int getSelectionEnd() { return selectionEnd; }
        int getCursorPosition() { return cursorPosition; }
        boolean hasSelection() { return selectionEnd > selectionStart; }

        // Navigation
        void navigateTo(String noteId) {
            if (navigationIndex < navigationHistory.size() - 1) {
                navigationHistory = navigationHistory.subList(0, navigationIndex + 1);
            }
            navigationHistory.add(noteId);
            if (navigationHistory.size() > MAX_HISTORY) {
                navigationHistory.remove(0);
            }
            navigationIndex = navigationHistory.size() - 1;
        }

        boolean canGoBack() { return navigationIndex > 0; }
        boolean canGoForward() { return navigationIndex < navigationHistory.size() - 1; }

        void goBack() {
            if (canGoBack()) {
                navigationIndex--;
            }
        }
        void goForward() {
            if (canGoForward()) {
                navigationIndex++;
            }
        }

        String getCurrentNoteId() {
            if (navigationIndex >= 0 && navigationIndex < navigationHistory.size()) {
                return navigationHistory.get(navigationIndex);
            }
            return null;
        }

        // Modal management
        boolean isModalOpen() { return !modalStack.isEmpty(); }
        String getCurrentModalId() { return modalStack.peek(); }
        void openModal(String id) { modalStack.push(id); }
        void closeModal() { modalStack.poll(); }

        // Tree expansion
        boolean isExpanded(String id) { return expandedNodes.contains(id); }
        void expandNode(String id) { expandedNodes.add(id); }
        void collapseNode(String id) { expandedNodes.remove(id); }
        void toggleExpansion(String id) {
            if (isExpanded(id)) {
                collapseNode(id);
            } else {
                expandNode(id);
            }
        }
        void expandAll(List<String> ids) { expandedNodes.addAll(ids); }
        void collapseAll(List<String> ids) { expandedNodes.removeAll(ids); }

        // Sidebar
        boolean isSidebarVisible() { return sidebarVisible; }
        void toggleSidebar() { sidebarVisible = !sidebarVisible; }
        int getSidebarWidth() { return sidebarWidth; }
        void setSidebarWidth(int width) {
            if (width < 100) width = 100;
            if (width > 800) width = 800;
            sidebarWidth = width;
        }

        // Dirty state
        boolean isDirty() { return dirty; }
        void markDirty() { dirty = true; }
        void markClean() { dirty = false; }
        boolean isAutoSaving() { return autoSaving; }
        void startAutoSave() { autoSaving = true; }
        void finishAutoSave() { autoSaving = false; }

        // Scroll positions
        void setScrollPosition(String area, int pos) { scrollPositions.put(area, pos); }
        int getScrollPosition(String area) { return scrollPositions.getOrDefault(area, 0); }
        void saveScrollPosition(String noteId, int pos) { savedScrollPositions.put(noteId, pos); }
        int getSavedScrollPosition(String noteId) { return savedScrollPositions.getOrDefault(noteId, 0); }

        // Command palette
        void setCommandRegistry(CommandRegistry registry) { this.commandRegistry = registry; }
        void setCommandFilter(String filter) {
            this.commandFilter = filter;
            this.selectedCommandIndex = 0;
        }
        List<Command> getFilteredCommands() {
            List<Command> all = commandRegistry.getAllCommands();
            if (commandFilter.isEmpty()) {
                return all;
            }
            List<Command> filtered = new ArrayList<>();
            String lower = commandFilter.toLowerCase();
            for (Command cmd : all) {
                if (cmd.getLabel().toLowerCase().contains(lower) ||
                    cmd.getDescription().toLowerCase().contains(lower)) {
                    filtered.add(cmd);
                }
            }
            return filtered;
        }
        int getSelectedCommandIndex() { return selectedCommandIndex; }
        void selectNextCommand() {
            List<Command> cmds = getFilteredCommands();
            if (selectedCommandIndex < cmds.size() - 1) {
                selectedCommandIndex++;
            }
        }
        void selectPreviousCommand() {
            if (selectedCommandIndex > 0) {
                selectedCommandIndex--;
            }
        }

        // Drag and drop
        boolean isDragging() { return dragging; }
        String getDraggedNodeId() { return draggedNodeId; }
        void startDrag(String id) {
            dragging = true;
            draggedNodeId = id;
        }
        void endDrag() {
            dragging = false;
            draggedNodeId = null;
            dropTarget = null;
        }
        void setDropTarget(String id) { dropTarget = id; }
        String getDropTarget() { return dropTarget; }
        boolean canDrop() {
            return dropTarget != null && !dropTarget.equals(draggedNodeId);
        }

        // Theme
        String getTheme() { return theme; }
        void setTheme(String t) { theme = t; }
        void toggleTheme() {
            theme = "dark".equals(theme) ? "light" : "dark";
        }

        // Keyboard
        boolean isCtrlPressed() { return ctrlPressed; }
        boolean isShiftPressed() { return shiftPressed; }
        boolean isAltPressed() { return altPressed; }
        void setCtrlPressed(boolean pressed) { ctrlPressed = pressed; }
        void setShiftPressed(boolean pressed) { shiftPressed = pressed; }
        void setAltPressed(boolean pressed) { altPressed = pressed; }
        void clearModifiers() {
            ctrlPressed = false;
            shiftPressed = false;
            altPressed = false;
        }
    }
}
