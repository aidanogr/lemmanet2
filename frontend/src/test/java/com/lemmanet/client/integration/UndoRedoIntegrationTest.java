package com.lemmanet.client.integration;

import com.lemmanet.client.editor.UndoNode;
import com.lemmanet.client.editor.UndoTree;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for undo/redo functionality
 */
public class UndoRedoIntegrationTest {

    private UndoTree tree;

    @BeforeEach
    public void setUp() {
        tree = new UndoTree("test_note");
        tree.initialize("Initial content");
    }

    @Test
    public void testLinearEditingSession() {
        // Simulate a typical editing session
        tree.push("Initial content with first edit");
        tree.push("Initial content with first edit and second edit");
        tree.push("Initial content with first edit and second edit and third edit");

        assertEquals("Initial content with first edit and second edit and third edit",
            tree.getCurrentContent());

        // Undo twice
        tree.undo();
        assertEquals("Initial content with first edit and second edit",
            tree.getCurrentContent());

        tree.undo();
        assertEquals("Initial content with first edit",
            tree.getCurrentContent());

        // Redo once
        tree.redo();
        assertEquals("Initial content with first edit and second edit",
            tree.getCurrentContent());
    }

    @Test
    public void testBranchingScenario() {
        // Create initial path
        tree.push("Version A");
        tree.push("Version A-1");

        // Undo and create alternate branch
        tree.undo();
        assertEquals("Version A", tree.getCurrentContent());

        tree.push("Version B");
        assertEquals("Version B", tree.getCurrentContent());

        // Now we should have a branch
        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        assertEquals(1, rootNode.getChildIds().size());

        // Navigate to first child's children
        String firstChildId = rootNode.getChildIds().get(0);
        UndoNode firstChild = tree.getNodes().get(firstChildId);
        assertEquals(2, firstChild.getChildIds().size(), "Should have 2 branches");
    }

    @Test
    public void testMultipleBranchNavigation() {
        // Create multiple branches at root
        tree.push("Branch 1");
        tree.undo();

        tree.push("Branch 2");
        tree.undo();

        tree.push("Branch 3");

        // Root should have 3 children
        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        assertEquals(3, rootNode.getChildIds().size());

        // Use temporal undo to navigate between branches
        tree.temporalUndo();
        assertEquals("Branch 2", tree.getCurrentContent());

        tree.temporalUndo();
        assertEquals("Branch 1", tree.getCurrentContent());

        tree.temporalRedo();
        assertEquals("Branch 2", tree.getCurrentContent());

        tree.temporalRedo();
        assertEquals("Branch 3", tree.getCurrentContent());
    }

    @Test
    public void testDeepTreeNavigation() {
        // Build a deep tree
        tree.push("Level 1");
        tree.push("Level 2");
        tree.push("Level 3");
        tree.push("Level 4");
        tree.push("Level 5");

        // Undo to middle
        tree.undo();
        tree.undo();
        assertEquals("Level 3", tree.getCurrentContent());

        // Create branch
        tree.push("Level 3 - Alt");

        // Verify we're on the new branch
        assertEquals("Level 3 - Alt", tree.getCurrentContent());

        // Temporal undo should take us to the original Level 4
        tree.temporalUndo();
        assertEquals("Level 4", tree.getCurrentContent());
    }

    @Test
    public void testContentPreservation() {
        String longContent = generateLongContent();
        tree.push(longContent);

        assertEquals(longContent, tree.getCurrentContent());

        tree.undo();
        assertEquals("Initial content", tree.getCurrentContent());

        tree.redo();
        assertEquals(longContent, tree.getCurrentContent());
    }

    @Test
    public void testRapidEditing() {
        // Simulate rapid successive edits
        for (int i = 1; i <= 20; i++) {
            tree.push("Edit " + i);
        }

        assertEquals("Edit 20", tree.getCurrentContent());

        // Undo all the way back
        for (int i = 19; i >= 1; i--) {
            tree.undo();
            assertEquals("Edit " + i, tree.getCurrentContent());
        }

        tree.undo();
        assertEquals("Initial content", tree.getCurrentContent());
    }

    @Test
    public void testBranchingWithDeepHistory() {
        // Create main branch
        for (int i = 1; i <= 5; i++) {
            tree.push("Main " + i);
        }

        // Go back and create alternate branch
        tree.undo();
        tree.undo();
        tree.undo();
        assertEquals("Main 2", tree.getCurrentContent());

        for (int i = 1; i <= 3; i++) {
            tree.push("Alt " + i);
        }

        assertEquals("Alt 3", tree.getCurrentContent());

        // Navigate between branches using temporal operations
        tree.temporalUndo();
        assertTrue(tree.getCurrentContent().startsWith("Main") ||
                   tree.getCurrentContent().startsWith("Alt"));
    }

    @Test
    public void testEmptyAndNullContent() {
        tree.push("");
        assertEquals("", tree.getCurrentContent());

        tree.push(null);
        assertNull(tree.getCurrentContent());

        tree.undo();
        assertEquals("", tree.getCurrentContent());

        tree.undo();
        assertEquals("Initial content", tree.getCurrentContent());
    }

    @Test
    public void testUndoRedoBoundaries() {
        // Test undo at root
        UndoNode result = tree.undo();
        assertNull(result, "Cannot undo past root");

        // Test redo at leaf
        tree.push("Edit 1");
        result = tree.redo();
        assertNull(result, "Cannot redo at leaf");
    }

    @Test
    public void testComplexBranchingScenario() {
        // Create a complex tree structure
        tree.push("1");
        tree.push("1.1");
        tree.undo();
        tree.push("1.2");
        tree.undo();
        tree.push("1.3");

        tree.undo();
        tree.undo();

        tree.push("2");
        tree.push("2.1");

        // Verify the structure
        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        assertEquals(2, rootNode.getChildIds().size());

        // First child should have 3 children
        String firstChildId = rootNode.getChildIds().get(0);
        UndoNode firstChild = tree.getNodes().get(firstChildId);
        assertEquals(3, firstChild.getChildIds().size());
    }

    @Test
    public void testLongEditingSession() {
        // Simulate a long editing session with many operations
        StringBuilder content = new StringBuilder("Start");

        for (int i = 0; i < 50; i++) {
            content.append(" -> ").append(i);
            tree.push(content.toString());
        }

        // Verify final state
        assertTrue(tree.getCurrentContent().contains("-> 49"));

        // Undo many times
        for (int i = 0; i < 25; i++) {
            tree.undo();
        }

        assertTrue(tree.getCurrentContent().contains("-> 24"));

        // Redo back
        for (int i = 0; i < 10; i++) {
            tree.redo();
        }

        assertTrue(tree.getCurrentContent().contains("-> 34"));
    }

    @Test
    public void testTreeIntegrity() {
        // Build tree and verify integrity
        tree.push("A");
        tree.push("B");
        tree.push("C");

        UndoNode current = tree.getCurrentNode();
        assertNotNull(current);

        // Walk up the tree
        String parentId = current.getParentId();
        UndoNode parent = tree.getNodes().get(parentId);
        assertNotNull(parent);
        assertEquals("B", parent.getContent());

        // Walk to grandparent
        String grandparentId = parent.getParentId();
        UndoNode grandparent = tree.getNodes().get(grandparentId);
        assertNotNull(grandparent);
        assertEquals("A", grandparent.getContent());
    }

    // Helper methods

    private String generateLongContent() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            sb.append("This is line ").append(i).append(" of the content.\n");
        }
        return sb.toString();
    }
}
