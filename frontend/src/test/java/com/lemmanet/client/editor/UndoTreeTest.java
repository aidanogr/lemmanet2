package com.lemmanet.client.editor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for UndoTree
 */
public class UndoTreeTest {

    private UndoTree tree;

    @BeforeEach
    public void setUp() {
        tree = new UndoTree("note_123");
        tree.initialize("initial content");
    }

    @Test
    public void testTreeInitialization() {
        assertEquals("note_123", tree.getNoteId());
        assertNotNull(tree.getRootId());
        assertNotNull(tree.getCurrentId());
        assertEquals(tree.getRootId(), tree.getCurrentId(), "Current should start at root");
        assertEquals("initial content", tree.getCurrentContent());
    }

    @Test
    public void testPushState() {
        tree.push("second state");

        assertEquals("second state", tree.getCurrentContent());
        assertNotEquals(tree.getRootId(), tree.getCurrentId(), "Current should move from root");
    }

    @Test
    public void testLinearUndo() {
        tree.push("second state");
        tree.push("third state");

        assertEquals("third state", tree.getCurrentContent());

        UndoNode undoResult = tree.undo();
        assertNotNull(undoResult);
        assertEquals("second state", tree.getCurrentContent());

        undoResult = tree.undo();
        assertNotNull(undoResult);
        assertEquals("initial content", tree.getCurrentContent());
    }

    @Test
    public void testUndoPastRoot() {
        UndoNode undoResult = tree.undo();
        assertNull(undoResult, "Cannot undo past root");
        assertEquals("initial content", tree.getCurrentContent());
    }

    @Test
    public void testLinearRedo() {
        tree.push("second state");
        tree.push("third state");
        tree.undo();
        tree.undo();

        assertEquals("initial content", tree.getCurrentContent());

        UndoNode redoResult = tree.redo();
        assertNotNull(redoResult);
        assertEquals("second state", tree.getCurrentContent());

        redoResult = tree.redo();
        assertNotNull(redoResult);
        assertEquals("third state", tree.getCurrentContent());
    }

    @Test
    public void testRedoAtLeaf() {
        tree.push("second state");

        UndoNode redoResult = tree.redo();
        assertNull(redoResult, "Cannot redo when at leaf node");
        assertEquals("second state", tree.getCurrentContent());
    }

    @Test
    public void testBranching() {
        tree.push("second state");
        tree.undo();
        tree.push("alternate second state");

        UndoNode currentNode = tree.getCurrentNode();
        assertNotNull(currentNode);
        assertEquals("alternate second state", currentNode.getContent());

        // Root should now have 2 children
        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        assertEquals(2, rootNode.getChildIds().size(), "Root should have 2 children after branching");
    }

    @Test
    public void testTemporalUndoWithSiblings() {
        // Create branch
        tree.push("second state");
        tree.undo();
        tree.push("alternate second state");

        // Now we're at "alternate second state"
        // Temporal undo should take us to "second state" (previous sibling)
        UndoNode result = tree.temporalUndo();
        assertNotNull(result);
        assertEquals("second state", tree.getCurrentContent());
    }

    @Test
    public void testTemporalUndoToParent() {
        tree.push("second state");

        // Temporal undo from first child should go to parent
        UndoNode result = tree.temporalUndo();
        assertNotNull(result);
        assertEquals("initial content", tree.getCurrentContent());
    }

    @Test
    public void testTemporalRedoToNextSibling() {
        // Create siblings
        tree.push("child 1");
        tree.undo();
        tree.push("child 2");
        tree.undo(); // Back to root

        // Move to child 1
        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        String firstChildId = rootNode.getChildIds().get(0);
        tree.setCurrentId(firstChildId);

        // Temporal redo should go to child 2 (next sibling)
        UndoNode result = tree.temporalRedo();
        assertNotNull(result);
        assertEquals("child 2", tree.getCurrentContent());
    }

    @Test
    public void testTemporalRedoToFirstChild() {
        tree.push("second state");
        tree.undo(); // Back to root

        // Temporal redo from parent should go to first child
        UndoNode result = tree.temporalRedo();
        assertNotNull(result);
        assertEquals("second state", tree.getCurrentContent());
    }

    @Test
    public void testComplexTreeNavigation() {
        // Build a complex tree
        tree.push("level 1a");          // Root -> 1a
        tree.push("level 2a");          // 1a -> 2a
        tree.undo();                    // Back to 1a
        tree.push("level 2b");          // 1a -> 2b (branch)
        tree.undo();
        tree.undo();                    // Back to root
        tree.push("level 1b");          // Root -> 1b (branch)

        // Should be at "level 1b"
        assertEquals("level 1b", tree.getCurrentContent());

        // Temporal undo should go to level 1a
        tree.temporalUndo();
        assertEquals("level 1a", tree.getCurrentContent());

        // Regular redo should go to most recent child (2b)
        tree.redo();
        assertEquals("level 2b", tree.getCurrentContent());
    }

    @Test
    public void testGetCurrentNode() {
        tree.push("second state");

        UndoNode currentNode = tree.getCurrentNode();
        assertNotNull(currentNode);
        assertEquals("second state", currentNode.getContent());
        assertEquals(tree.getCurrentId(), currentNode.getId());
    }

    @Test
    public void testTreeStructure() {
        tree.push("second state");
        tree.push("third state");

        // Verify tree structure
        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        assertNotNull(rootNode);
        assertEquals(1, rootNode.getChildIds().size());

        String secondId = rootNode.getChildIds().get(0);
        UndoNode secondNode = tree.getNodes().get(secondId);
        assertNotNull(secondNode);
        assertEquals("second state", secondNode.getContent());
        assertEquals(tree.getRootId(), secondNode.getParentId());
        assertEquals(1, secondNode.getChildIds().size());

        String thirdId = secondNode.getChildIds().get(0);
        UndoNode thirdNode = tree.getNodes().get(thirdId);
        assertNotNull(thirdNode);
        assertEquals("third state", thirdNode.getContent());
        assertEquals(secondId, thirdNode.getParentId());
    }

    @Test
    public void testNullContentHandling() {
        tree.push(null);
        assertNull(tree.getCurrentContent());

        tree.undo();
        assertEquals("initial content", tree.getCurrentContent());
    }

    @Test
    public void testEmptyContentHandling() {
        tree.push("");
        assertEquals("", tree.getCurrentContent());

        tree.undo();
        assertEquals("initial content", tree.getCurrentContent());
    }

    @Test
    public void testMultipleBranches() {
        // Create multiple branches at root
        tree.push("branch 1");
        tree.undo();
        tree.push("branch 2");
        tree.undo();
        tree.push("branch 3");
        tree.undo();

        UndoNode rootNode = tree.getNodes().get(tree.getRootId());
        assertEquals(3, rootNode.getChildIds().size(), "Root should have 3 branches");
    }
}
