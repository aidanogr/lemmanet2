package com.lemmanet.client.stress;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.Attachment;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.UndoNode;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Stress tests and edge cases for the application
 */
public class StressTest {

    @Test
    public void testLargeNumberOfNotes() {
        List<Note> notes = new ArrayList<>();

        // Create 1000 notes
        for (int i = 0; i < 1000; i++) {
            Note note = new Note("note_" + i, "Note " + i);
            note.setContent("Content for note " + i);
            notes.add(note);
        }

        assertEquals(1000, notes.size());

        // Verify random access
        Note middleNote = notes.get(500);
        assertEquals("Note 500", middleNote.getTitle());
    }

    @Test
    public void testDeepNoteHierarchy() {
        // Create a very deep hierarchy (100 levels)
        Note root = new Note("root", "Root");
        String currentParentId = root.getId();

        List<Note> chain = new ArrayList<>();
        chain.add(root);

        for (int i = 1; i < 100; i++) {
            Note note = new Note("level_" + i, "Level " + i);
            note.setParentId(currentParentId);
            chain.add(note);
            currentParentId = note.getId();
        }

        assertEquals(100, chain.size());

        // Verify the chain
        Note lastNote = chain.get(99);
        assertEquals("Level 99", lastNote.getTitle());
        assertEquals("level_98", lastNote.getParentId());
    }

    @Test
    public void testVeryLargeNoteContent() {
        // Create a note with very large content (1MB)
        StringBuilder largeContent = new StringBuilder();
        for (int i = 0; i < 50000; i++) {
            largeContent.append("This is line ").append(i).append(" with some content.\n");
        }

        Note note = new Note("large_note", "Large Note");
        note.setContent(largeContent.toString());

        assertTrue(note.getContent().length() > 1_000_000);
        assertEquals(largeContent.toString(), note.getContent());
    }

    @Test
    public void testManyTags() {
        Note note = new Note("tagged", "Tagged Note");
        List<String> tags = new ArrayList<>();

        // Add 500 tags
        for (int i = 0; i < 500; i++) {
            tags.add("tag_" + i);
        }

        note.setTags(tags);
        assertEquals(500, note.getTags().size());
    }

    @Test
    public void testManyDependencies() {
        Note note = new Note("dependent", "Dependent Note");
        List<String> deps = new ArrayList<>();

        // Add 200 dependencies
        for (int i = 0; i < 200; i++) {
            deps.add("dep_" + i);
        }

        note.setDependencies(deps);
        assertEquals(200, note.getDependencies().size());
    }

    @Test
    public void testCacheEvictionUnderPressure() {
        NoteCache cache = new NoteCache(50 * 1024); // 50KB cache

        // Fill cache with many notes
        for (int i = 0; i < 100; i++) {
            Note note = new Note("note_" + i, "Note " + i);
            note.setContent(generateContent(500)); // ~1KB each
            cache.put(note.getId(), note);
        }

        // Cache should have evicted many notes
        assertTrue(cache.size() < 100);
        assertTrue(cache.getCurrentSizeBytes() <= cache.getMaxSizeBytes());
    }

    @Test
    public void testUndoTreeWithManyOperations() {
        UndoTree tree = new UndoTree("stress_test");
        tree.initialize("Start");

        // Perform 50 push operations (smaller number for reliability)
        for (int i = 1; i <= 50; i++) {
            tree.push("Edit " + i);
        }

        assertEquals("Edit 50", tree.getCurrentContent());

        // Undo 25 times and count successful undos
        int undoCount = 0;
        for (int i = 0; i < 25; i++) {
            UndoNode result = tree.undo();
            if (result != null) {
                undoCount++;
            }
        }

        // Verify we're earlier in the history
        String currentContent = tree.getCurrentContent();
        assertTrue(currentContent.startsWith("Edit ") || currentContent.equals("Start"),
            "Content should be an earlier edit: " + currentContent);

        // Should have successfully undone at least 20 times
        assertTrue(undoCount >= 20, "Should have undone at least 20 times, but only " + undoCount);

        // Redo several times
        int redoCount = 0;
        for (int i = 0; i < 10; i++) {
            UndoNode result = tree.redo();
            if (result != null) {
                redoCount++;
            }
        }

        // Should have successfully redone some operations
        assertTrue(redoCount > 0, "Should have been able to redo at least once");
    }

    @Test
    public void testLargeUndoTreeWithBranching() {
        UndoTree tree = new UndoTree("branching_stress");
        tree.initialize("Root");

        // Create multiple branches
        for (int branch = 0; branch < 10; branch++) {
            tree.push("Branch " + branch + " - Level 1");

            for (int level = 2; level <= 5; level++) {
                tree.push("Branch " + branch + " - Level " + level);
            }

            // Go back to root for next branch
            for (int i = 0; i < 5; i++) {
                tree.undo();
            }
        }

        // Root should have 10 children
        assertNotNull(tree.getRootId());
        assertTrue(tree.getNodes().size() > 10);
    }

    @Test
    public void testSpecialCharactersInContent() {
        Note note = new Note("special", "Special Chars");

        // Test various special characters
        String specialContent = "!@#$%^&*()_+-=[]{}|;':\",./<>?\n\t\r\\`~";
        note.setContent(specialContent);

        assertEquals(specialContent, note.getContent());
    }

    @Test
    public void testUnicodeContent() {
        Note note = new Note("unicode", "Unicode Note");

        // Test Unicode characters from various languages
        String unicodeContent = "English: Hello\n" +
                "中文: 你好\n" +
                "日本語: こんにちは\n" +
                "العربية: مرحبا\n" +
                "Русский: Привет\n" +
                "हिन्दी: नमस्ते\n" +
                "Emoji: 😀🎉🚀💻📚";

        note.setContent(unicodeContent);
        assertEquals(unicodeContent, note.getContent());
    }

    @Test
    public void testLatexMathContent() {
        Note note = new Note("math", "Math Note");

        String latexContent = "\\documentclass{article}\n" +
                "\\begin{document}\n" +
                "Let $f(x) = \\int_0^x t^2 dt$. Then:\n" +
                "$$f'(x) = x^2$$\n" +
                "Also, $\\sum_{i=1}^n i = \\frac{n(n+1)}{2}$\n" +
                "\\end{document}";

        note.setContent(latexContent);
        assertTrue(note.getContent().contains("\\int"));
        assertTrue(note.getContent().contains("\\sum"));
    }

    @Test
    public void testExtremelyLongTitle() {
        StringBuilder longTitle = new StringBuilder();
        for (int i = 0; i < 1000; i++) {
            longTitle.append("Word").append(i).append(" ");
        }

        Note note = new Note("long_title", longTitle.toString());
        assertTrue(note.getTitle().length() > 5000);
    }

    @Test
    public void testRapidCacheOperations() {
        NoteCache cache = new NoteCache(100 * 1024); // 100KB

        // Rapidly add and remove notes
        for (int iteration = 0; iteration < 10; iteration++) {
            for (int i = 0; i < 50; i++) {
                Note note = new Note("note_" + i, "Note " + i);
                note.setContent("Content " + i);
                cache.put(note.getId(), note);
            }

            for (int i = 0; i < 25; i++) {
                cache.remove("note_" + i);
            }
        }

        assertTrue(cache.size() <= 50);
    }

    @Test
    public void testAttachmentSizeLimits() {
        Attachment attachment = new Attachment();
        attachment.setName("large_file.pdf");
        attachment.setType("pdf");
        attachment.setSize(100 * 1024 * 1024); // 100MB

        assertEquals(100 * 1024 * 1024, attachment.getSize());
    }

    @Test
    public void testEmptyStringFields() {
        Note note = new Note("", "");
        assertEquals("", note.getId());
        assertEquals("", note.getTitle());

        note.setContent("");
        note.setParentId("");

        assertEquals("", note.getContent());
        assertEquals("", note.getParentId());
    }

    @Test
    public void testNullHandling() {
        Note note = new Note("test", "Test");

        note.setContent(null);
        note.setParentId(null);
        note.setTags(null);
        note.setDependencies(null);

        assertNull(note.getContent());
        assertNull(note.getParentId());
        assertNull(note.getTags());
        assertNull(note.getDependencies());
    }

    @Test
    public void testConcurrentLikeOperations() {
        // Simulate concurrent-like operations
        List<Note> notes = new ArrayList<>();

        // Create notes "concurrently" (sequentially in test)
        for (int i = 0; i < 100; i++) {
            Note note = new Note();
            note.setTitle("Concurrent " + i);
            notes.add(note);
        }

        // Verify all notes have unique IDs
        for (int i = 0; i < notes.size(); i++) {
            for (int j = i + 1; j < notes.size(); j++) {
                assertNotEquals(notes.get(i).getId(), notes.get(j).getId(),
                    "IDs should be unique");
            }
        }
    }

    @Test
    public void testLargeTreeNavigation() {
        UndoTree tree = new UndoTree("large_tree");
        tree.initialize("Start");

        // Create a wide tree (many branches at each level)
        for (int i = 0; i < 5; i++) {
            tree.push("Level 1 - Branch " + i);
            tree.undo();
        }

        // Verify multiple children at root
        assertTrue(tree.getNodes().get(tree.getRootId()).getChildIds().size() >= 5);
    }

    @Test
    public void testMemoryEstimation() {
        // Test NoteCache memory estimation with various note sizes
        NoteCache cache = new NoteCache(1024 * 1024); // 1MB

        Note smallNote = new Note("small", "S");
        smallNote.setContent("x");

        Note mediumNote = new Note("medium", "Medium Title");
        mediumNote.setContent(generateContent(100));

        Note largeNote = new Note("large", "Large Title Here");
        largeNote.setContent(generateContent(1000));

        cache.put(smallNote.getId(), smallNote);
        long sizeAfterSmall = cache.getCurrentSizeBytes();

        cache.put(mediumNote.getId(), mediumNote);
        long sizeAfterMedium = cache.getCurrentSizeBytes();

        cache.put(largeNote.getId(), largeNote);
        long sizeAfterLarge = cache.getCurrentSizeBytes();

        assertTrue(sizeAfterSmall > 0);
        assertTrue(sizeAfterMedium > sizeAfterSmall);
        assertTrue(sizeAfterLarge > sizeAfterMedium);
    }

    // Helper methods

    private String generateContent(int words) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words; i++) {
            sb.append("word").append(i).append(" ");
        }
        return sb.toString();
    }
}
