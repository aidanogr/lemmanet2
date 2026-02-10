package com.lemmanet.client.functional;

import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.UndoNode;
import com.lemmanet.client.model.Note;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Functional tests for editor workflows
 */
public class EditorWorkflowTest {

    private Note currentNote;
    private UndoTree undoTree;

    @BeforeEach
    public void setUp() {
        currentNote = new Note();
        currentNote.setTitle("Test Note");
        currentNote.setContent("");

        undoTree = new UndoTree(currentNote.getId());
        undoTree.initialize(currentNote.getContent());
    }

    @Test
    public void testBasicTypingWorkflow() {
        // User starts typing
        String content1 = "H";
        undoTree.push(content1);
        assertEquals(content1, undoTree.getCurrentContent());

        String content2 = "He";
        undoTree.push(content2);
        assertEquals(content2, undoTree.getCurrentContent());

        String content3 = "Hel";
        undoTree.push(content3);
        assertEquals(content3, undoTree.getCurrentContent());

        String content4 = "Hell";
        undoTree.push(content4);
        assertEquals(content4, undoTree.getCurrentContent());

        String content5 = "Hello";
        undoTree.push(content5);
        assertEquals(content5, undoTree.getCurrentContent());

        // User presses Ctrl+Z five times
        undoTree.undo(); // Back to "Hell"
        assertEquals("Hell", undoTree.getCurrentContent());

        undoTree.undo(); // Back to "Hel"
        assertEquals("Hel", undoTree.getCurrentContent());

        undoTree.undo(); // Back to "He"
        assertEquals("He", undoTree.getCurrentContent());

        undoTree.undo(); // Back to "H"
        assertEquals("H", undoTree.getCurrentContent());

        undoTree.undo(); // Back to ""
        assertEquals("", undoTree.getCurrentContent());
    }

    @Test
    public void testUndoAfterDelete() {
        // Type some text
        undoTree.push("Hello World");
        assertEquals("Hello World", undoTree.getCurrentContent());

        // Delete "World"
        undoTree.push("Hello ");
        assertEquals("Hello ", undoTree.getCurrentContent());

        // Delete "Hello "
        undoTree.push("");
        assertEquals("", undoTree.getCurrentContent());

        // Undo deletions
        undoTree.undo();
        assertEquals("Hello ", undoTree.getCurrentContent());

        undoTree.undo();
        assertEquals("Hello World", undoTree.getCurrentContent());
    }

    @Test
    public void testUndoRedoBranching() {
        // Type something
        undoTree.push("First version");
        assertEquals("First version", undoTree.getCurrentContent());

        // Undo
        undoTree.undo();
        assertEquals("", undoTree.getCurrentContent());

        // Type something different (creates branch)
        undoTree.push("Second version");
        assertEquals("Second version", undoTree.getCurrentContent());

        // Now we have a branched history
        // Root has two children: "First version" and "Second version"

        // We can't redo to "First version" because we're on a different branch
        UndoNode redoResult = undoTree.redo();
        assertNull(redoResult, "Cannot redo when at leaf of current branch");

        // But we can use temporal undo to navigate to other branch
        UndoNode tempResult = undoTree.temporalUndo();
        assertNotNull(tempResult);
        assertEquals("First version", undoTree.getCurrentContent());
    }

    @Test
    public void testMultipleBranchingScenario() {
        // Create multiple versions at root
        undoTree.push("Version 1");
        undoTree.undo();

        undoTree.push("Version 2");
        undoTree.undo();

        undoTree.push("Version 3");

        // Now root has 3 children
        // Current is at "Version 3"
        assertEquals("Version 3", undoTree.getCurrentContent());

        // Temporal undo goes to previous sibling
        undoTree.temporalUndo();
        String content = undoTree.getCurrentContent();
        assertTrue(content.equals("Version 2") || content.equals("Version 1"),
            "Should be at a sibling version, got: " + content);

        // Can navigate between branches
        assertNotEquals("Version 3", undoTree.getCurrentContent());
    }

    @Test
    public void testEditingAfterUndo() {
        // Type original text
        undoTree.push("Original text here");

        // Undo
        undoTree.undo();
        assertEquals("", undoTree.getCurrentContent());

        // Edit again
        undoTree.push("New text");
        assertEquals("New text", undoTree.getCurrentContent());

        // Original text should still be accessible via temporal navigation
        undoTree.temporalUndo();
        assertEquals("Original text here", undoTree.getCurrentContent());
    }

    @Test
    public void testLongEditingSession() {
        // Simulate a real editing session with many changes
        String[] edits = {
            "# My Note",
            "# My Note\n\n",
            "# My Note\n\nThis is",
            "# My Note\n\nThis is a",
            "# My Note\n\nThis is a paragraph",
            "# My Note\n\nThis is a paragraph.",
            "# My Note\n\nThis is a paragraph.\n\n",
            "# My Note\n\nThis is a paragraph.\n\n- Item 1",
            "# My Note\n\nThis is a paragraph.\n\n- Item 1\n- Item 2"
        };

        for (String edit : edits) {
            undoTree.push(edit);
        }

        // Should be at last edit
        assertEquals(edits[edits.length - 1], undoTree.getCurrentContent());

        // Undo several times
        for (int i = 0; i < 4; i++) {
            undoTree.undo();
        }

        // Should be at 5th edit
        assertEquals(edits[4], undoTree.getCurrentContent());

        // Redo twice
        undoTree.redo();
        undoTree.redo();

        // Should be at 7th edit
        assertEquals(edits[6], undoTree.getCurrentContent());
    }

    @Test
    public void testPasteOperation() {
        // Type some text
        undoTree.push("Hello");

        // Paste large text
        String pastedText = "Hello\n\nThis is a large pasted text with multiple paragraphs.\n\nParagraph 2.";
        undoTree.push(pastedText);

        assertEquals(pastedText, undoTree.getCurrentContent());

        // Undo paste
        undoTree.undo();
        assertEquals("Hello", undoTree.getCurrentContent());

        // Redo paste
        undoTree.redo();
        assertEquals(pastedText, undoTree.getCurrentContent());
    }

    @Test
    public void testCutOperation() {
        // Start with text
        undoTree.push("This is some text to cut");

        // Cut part of it
        undoTree.push("This is some ");

        assertEquals("This is some ", undoTree.getCurrentContent());

        // Undo cut
        undoTree.undo();
        assertEquals("This is some text to cut", undoTree.getCurrentContent());
    }

    @Test
    public void testSelectAllDelete() {
        // Type content
        undoTree.push("Line 1\nLine 2\nLine 3");

        // Select all and delete
        undoTree.push("");

        assertEquals("", undoTree.getCurrentContent());

        // Undo to restore everything
        undoTree.undo();
        assertEquals("Line 1\nLine 2\nLine 3", undoTree.getCurrentContent());
    }

    @Test
    public void testUndoAtStart() {
        // Try to undo when there's nothing to undo
        UndoNode result = undoTree.undo();
        assertNull(result, "Cannot undo from initial state");
        assertEquals("", undoTree.getCurrentContent());
    }

    @Test
    public void testRedoAtEnd() {
        // Make a change
        undoTree.push("Some text");

        // Try to redo when at the end
        UndoNode result = undoTree.redo();
        assertNull(result, "Cannot redo when at leaf");
        assertEquals("Some text", undoTree.getCurrentContent());
    }

    @Test
    public void testEmptyContent() {
        // Push empty content
        undoTree.push("");
        assertEquals("", undoTree.getCurrentContent());

        // Push non-empty
        undoTree.push("Text");
        assertEquals("Text", undoTree.getCurrentContent());

        // Push empty again
        undoTree.push("");
        assertEquals("", undoTree.getCurrentContent());

        // Undo should work
        undoTree.undo();
        assertEquals("Text", undoTree.getCurrentContent());
    }

    @Test
    public void testNullContent() {
        // Push null content
        undoTree.push(null);
        assertNull(undoTree.getCurrentContent());

        // Push actual content
        undoTree.push("Real content");
        assertEquals("Real content", undoTree.getCurrentContent());

        // Undo back to null
        undoTree.undo();
        assertNull(undoTree.getCurrentContent());
    }

    @Test
    public void testVeryLargeContent() {
        // Create very large content
        StringBuilder large = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            large.append("This is line ").append(i).append("\n");
        }
        String largeContent = large.toString();

        // Push large content
        undoTree.push(largeContent);
        assertEquals(largeContent, undoTree.getCurrentContent());

        // Undo
        undoTree.undo();
        assertEquals("", undoTree.getCurrentContent());

        // Redo
        undoTree.redo();
        assertEquals(largeContent, undoTree.getCurrentContent());
    }

    @Test
    public void testSpecialCharacters() {
        String special = "Special chars: \n\t\"'<>&$€¥£@#%^&*()[]{}";
        undoTree.push(special);
        assertEquals(special, undoTree.getCurrentContent());

        undoTree.undo();
        assertEquals("", undoTree.getCurrentContent());

        undoTree.redo();
        assertEquals(special, undoTree.getCurrentContent());
    }

    @Test
    public void testUnicodeContent() {
        String unicode = "Unicode: 你好 こんにちは مرحبا Привет 😀🎉";
        undoTree.push(unicode);
        assertEquals(unicode, undoTree.getCurrentContent());

        undoTree.undo();
        undoTree.redo();
        assertEquals(unicode, undoTree.getCurrentContent());
    }

    @Test
    public void testLatexEditing() {
        // Type LaTeX content
        String latex1 = "$x^2$";
        undoTree.push(latex1);
        assertEquals(latex1, undoTree.getCurrentContent());

        String latex2 = "$x^2 + y^2 = z^2$";
        undoTree.push(latex2);
        assertEquals(latex2, undoTree.getCurrentContent());

        String latex3 = "$x^2 + y^2 = z^2$\n\n$$\\int_0^1 x^2 dx$$";
        undoTree.push(latex3);
        assertEquals(latex3, undoTree.getCurrentContent());

        // Undo back
        undoTree.undo();
        assertEquals(latex2, undoTree.getCurrentContent());

        undoTree.undo();
        assertEquals(latex1, undoTree.getCurrentContent());
    }

    @Test
    public void testRapidTypingAndUndo() {
        // Rapidly type and undo (simulating real user behavior)
        for (int i = 0; i < 20; i++) {
            undoTree.push("Rapid edit " + i);
        }

        // Rapidly undo
        for (int i = 0; i < 10; i++) {
            UndoNode result = undoTree.undo();
            assertNotNull(result, "Should be able to undo");
        }

        // Should be at edit 9
        assertEquals("Rapid edit 9", undoTree.getCurrentContent());

        // Rapidly redo
        for (int i = 0; i < 5; i++) {
            UndoNode result = undoTree.redo();
            assertNotNull(result, "Should be able to redo");
        }

        // Should be at edit 14
        assertEquals("Rapid edit 14", undoTree.getCurrentContent());
    }
}
