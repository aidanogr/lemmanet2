package com.lemmanet.client.e2e;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.Library;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.LaTeXShortcuts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Performance and stress tests for the application
 */
public class PerformanceTest {

    private Map<String, Note> database;
    private NoteCache cache;

    @BeforeEach
    public void setUp() {
        database = new HashMap<>();
        cache = new NoteCache(100 * 1024 * 1024); // 100MB
    }

    // ==================== LARGE DATASET TESTS ====================

    @Test
    public void testCreateManyNotes() {
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content " + i);
            database.put(note.getId(), note);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(10000, database.size());
        assertTrue(duration < 5000, "Should create 10000 notes in under 5 seconds");
    }

    @Test
    public void testSearchInLargeDataset() {
        // Create dataset
        for (int i = 0; i < 5000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("This is content for note number " + i);
            database.put(note.getId(), note);
        }

        // Add special notes
        Note special1 = new Note();
        special1.setTitle("Special Note");
        special1.setContent("This has the NEEDLE keyword");
        database.put(special1.getId(), special1);

        // Search for keyword
        long startTime = System.currentTimeMillis();

        List<Note> results = new ArrayList<>();
        String query = "NEEDLE";
        for (Note note : database.values()) {
            if (note.getContent() != null && note.getContent().contains(query)) {
                results.add(note);
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(1, results.size());
        assertTrue(duration < 1000, "Should search 5000 notes in under 1 second");
    }

    @Test
    public void testDeepHierarchyPerformance() {
        long startTime = System.currentTimeMillis();

        Note parent = new Note();
        parent.setTitle("Root");
        database.put(parent.getId(), parent);

        // Create deep hierarchy (500 levels)
        for (int i = 0; i < 500; i++) {
            Note child = new Note();
            child.setTitle("Level " + i);
            child.setParentId(parent.getId());
            database.put(child.getId(), child);
            parent = child;
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(501, database.size());
        assertTrue(duration < 2000, "Should create 500-level hierarchy in under 2 seconds");
    }

    @Test
    public void testTraverseDeepHierarchy() {
        // Create hierarchy
        Note root = new Note();
        root.setTitle("Root");
        database.put(root.getId(), root);

        Note parent = root;
        for (int i = 0; i < 100; i++) {
            Note child = new Note();
            child.setTitle("Level " + i);
            child.setParentId(parent.getId());
            database.put(child.getId(), child);
            parent = child;
        }

        // Traverse to root
        long startTime = System.currentTimeMillis();

        int depth = 0;
        Note current = parent;
        while (current.getParentId() != null) {
            current = database.get(current.getParentId());
            depth++;
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(100, depth);
        assertTrue(duration < 100, "Should traverse 100 levels in under 100ms");
    }

    @Test
    public void testWideHierarchyPerformance() {
        long startTime = System.currentTimeMillis();

        Note root = new Note();
        root.setTitle("Root");
        database.put(root.getId(), root);

        // Create 1000 children under root
        for (int i = 0; i < 1000; i++) {
            Note child = new Note();
            child.setTitle("Child " + i);
            child.setParentId(root.getId());
            database.put(child.getId(), child);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        // Count children
        int childCount = 0;
        for (Note note : database.values()) {
            if (root.getId().equals(note.getParentId())) {
                childCount++;
            }
        }

        assertEquals(1000, childCount);
        assertTrue(duration < 2000, "Should create 1000 children in under 2 seconds");
    }

    // ==================== CACHE PERFORMANCE ====================

    @Test
    public void testCachePerformanceWithManyNotes() {
        // Add many notes to cache
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 1000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content ".repeat(100)); // ~800 bytes each
            cache.put(note.getId(), note);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(cache.size() > 0);
        assertTrue(duration < 1000, "Should cache 1000 notes in under 1 second");
    }

    @Test
    public void testCacheEvictionPerformance() {
        cache = new NoteCache(1 * 1024 * 1024); // 1MB cache

        long startTime = System.currentTimeMillis();

        // Add notes until eviction happens
        for (int i = 0; i < 200; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content ".repeat(500)); // ~4KB each
            cache.put(note.getId(), note);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(cache.size() < 200, "Cache should have evicted some notes");
        assertTrue(cache.getCurrentSizeBytes() <= cache.getMaxSizeBytes());
        assertTrue(duration < 2000, "Cache operations should be fast");
    }

    @Test
    public void testCacheLookupPerformance() {
        // Populate cache
        List<String> noteIds = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content " + i);
            cache.put(note.getId(), note);
            noteIds.add(note.getId());
        }

        // Test random lookups
        Random random = new Random(42);
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10000; i++) {
            String id = noteIds.get(random.nextInt(noteIds.size()));
            Note note = cache.get(id);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(duration < 100, "10000 cache lookups should be under 100ms");
    }

    // ==================== UNDO TREE PERFORMANCE ====================

    @Test
    public void testUndoTreeWithManyOperations() {
        Note note = new Note();
        UndoTree tree = new UndoTree(note.getId());
        tree.initialize("");

        long startTime = System.currentTimeMillis();

        // Perform 1000 edits
        for (int i = 0; i < 1000; i++) {
            tree.push("Content version " + i);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals("Content version 999", tree.getCurrentContent());
        assertTrue(duration < 2000, "1000 undo tree operations in under 2 seconds");
    }

    @Test
    public void testUndoPerformance() {
        Note note = new Note();
        UndoTree tree = new UndoTree(note.getId());
        tree.initialize("");

        // Create history
        for (int i = 0; i < 500; i++) {
            tree.push("Version " + i);
        }

        // Test undo performance
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 250; i++) {
            tree.undo();
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals("Version 249", tree.getCurrentContent());
        assertTrue(duration < 500, "250 undos should be under 500ms");
    }

    @Test
    public void testBranchingUndoTreePerformance() {
        Note note = new Note();
        UndoTree tree = new UndoTree(note.getId());
        tree.initialize("");

        long startTime = System.currentTimeMillis();

        // Create multiple branches
        for (int branch = 0; branch < 10; branch++) {
            // Go back to root
            while (tree.undo() != null) {}

            // Create new branch
            for (int i = 0; i < 100; i++) {
                tree.push("Branch " + branch + " Version " + i);
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(tree.getNodes().size() > 100);
        assertTrue(duration < 3000, "Branching operations should be fast");
    }

    // ==================== TAG OPERATIONS ====================

    @Test
    public void testManyTagsPerNote() {
        Note note = new Note();
        List<String> tags = new ArrayList<>();

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 1000; i++) {
            tags.add("tag_" + i);
        }
        note.setTags(tags);

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(1000, note.getTags().size());
        assertTrue(duration < 100, "Adding 1000 tags should be fast");
    }

    @Test
    public void testTagSearchPerformance() {
        // Create notes with tags
        for (int i = 0; i < 1000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);

            List<String> tags = new ArrayList<>();
            tags.add("tag_" + (i % 10)); // 10 different tags
            tags.add("common");
            note.setTags(tags);

            database.put(note.getId(), note);
        }

        // Search by tag
        long startTime = System.currentTimeMillis();

        List<Note> results = new ArrayList<>();
        String searchTag = "tag_5";
        for (Note note : database.values()) {
            if (note.getTags() != null && note.getTags().contains(searchTag)) {
                results.add(note);
            }
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(100, results.size());
        assertTrue(duration < 500, "Tag search should be fast");
    }

    // ==================== DEPENDENCY OPERATIONS ====================

    @Test
    public void testComplexDependencyGraph() {
        long startTime = System.currentTimeMillis();

        // Create 100 notes with complex dependencies
        List<Note> notes = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);

            List<String> deps = new ArrayList<>();
            // Each note depends on a few previous notes
            for (int j = Math.max(0, i - 5); j < i; j++) {
                if (j < notes.size()) {
                    deps.add(notes.get(j).getId());
                }
            }
            note.setDependencies(deps);

            notes.add(note);
            database.put(note.getId(), note);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(100, database.size());
        assertTrue(duration < 1000, "Creating complex dependency graph should be fast");
    }

    @Test
    public void testCircularDependencyDetection() {
        // Create notes
        Note a = new Note("a", "A");
        Note b = new Note("b", "B");
        Note c = new Note("c", "C");
        Note d = new Note("d", "D");

        database.put("a", a);
        database.put("b", b);
        database.put("c", c);
        database.put("d", d);

        // Create complex circular dependency: a -> b -> c -> d -> b
        a.getDependencies().add("b");
        b.getDependencies().add("c");
        c.getDependencies().add("d");
        d.getDependencies().add("b");

        // Detect cycle
        long startTime = System.currentTimeMillis();

        boolean hasCycle = detectCycle("a", new HashSet<>());

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(hasCycle);
        assertTrue(duration < 100, "Cycle detection should be fast");
    }

    // ==================== LARGE CONTENT ====================

    @Test
    public void testVeryLargeNoteContent() {
        Note note = new Note();

        long startTime = System.currentTimeMillis();

        // Create 10MB content
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 100000; i++) {
            huge.append("This is line number ").append(i).append("\n");
        }
        note.setContent(huge.toString());

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(note.getContent().length() > 1000000);
        assertTrue(duration < 2000, "Setting large content should be fast");
    }

    @Test
    public void testUndoTreeWithLargeContent() {
        Note note = new Note();
        UndoTree tree = new UndoTree(note.getId());
        tree.initialize("");

        String largeContent = "X".repeat(100000); // 100KB

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 100; i++) {
            tree.push(largeContent + i);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(tree.getNodes().size() >= 100);
        assertTrue(duration < 5000, "Should handle large content efficiently");
    }

    // ==================== LIBRARY OPERATIONS ====================

    @Test
    public void testExportLargeLibrary() {
        // Create large library
        for (int i = 0; i < 1000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content ".repeat(100));
            database.put(note.getId(), note);
        }

        long startTime = System.currentTimeMillis();

        // Export
        List<Note> notes = new ArrayList<>(database.values());
        Library library = new Library("Large Library", notes.get(0).getId(), notes);
        library.setAuthor("Test");
        library.setVersion(1);

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(1000, library.getNotes().size());
        assertTrue(duration < 2000, "Exporting 1000 notes should be fast");
    }

    @Test
    public void testImportLargeLibrary() {
        // Create library
        List<Note> notes = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content " + i);
            notes.add(note);
        }

        Library library = new Library("Test Library", notes.get(0).getId(), notes);

        long startTime = System.currentTimeMillis();

        // Import
        for (Note note : library.getNotes()) {
            database.put(note.getId(), note);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(1000, database.size());
        assertTrue(duration < 1000, "Importing 1000 notes should be fast");
    }

    // ==================== LATEX PERFORMANCE ====================

    @Test
    public void testLatexShortcutLookupPerformance() {
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10000; i++) {
            LaTeXShortcuts.isShortcut("\\frac");
            LaTeXShortcuts.isShortcut("\\sum");
            LaTeXShortcuts.isShortcut("\\int");
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(duration < 500, "30000 shortcut lookups should be under 500ms");
    }

    @Test
    public void testLatexExpansionPerformance() {
        long startTime = System.currentTimeMillis();

        Map<String, String> all = LaTeXShortcuts.getAllShortcuts();
        for (String shortcut : all.keySet()) {
            String expansion = LaTeXShortcuts.getExpansion(shortcut);
            assertNotNull(expansion);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertTrue(duration < 100, "Getting all expansions should be fast");
    }

    // ==================== CONCURRENT-LIKE OPERATIONS ====================

    @Test
    public void testRapidNoteCreationAndDeletion() {
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 1000; i++) {
            Note note = new Note();
            note.setTitle("Temp " + i);
            database.put(note.getId(), note);
        }

        List<String> toDelete = new ArrayList<>(database.keySet());
        for (String id : toDelete) {
            database.remove(id);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(0, database.size());
        assertTrue(duration < 2000, "Rapid create/delete should be fast");
    }

    @Test
    public void testRapidNoteUpdates() {
        Note note = new Note();
        database.put(note.getId(), note);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < 10000; i++) {
            note.setTitle("Title " + i);
            note.setContent("Content " + i);
            note.touch();
            database.put(note.getId(), note);
        }

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals("Title 9999", note.getTitle());
        assertTrue(duration < 2000, "10000 updates should be under 2 seconds");
    }

    @Test
    public void testMemoryUsageWithManyNotes() {
        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        long beforeMemory = runtime.totalMemory() - runtime.freeMemory();

        // Create many notes
        for (int i = 0; i < 5000; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content ".repeat(50));
            database.put(note.getId(), note);
        }

        runtime.gc();
        long afterMemory = runtime.totalMemory() - runtime.freeMemory();
        long memoryUsed = afterMemory - beforeMemory;

        assertEquals(5000, database.size());
        // Memory usage should be reasonable (less than 50MB for 5000 notes)
        assertTrue(memoryUsed < 50 * 1024 * 1024,
            "Memory usage should be reasonable: " + (memoryUsed / 1024 / 1024) + "MB");
    }

    // Helper method for cycle detection
    private boolean detectCycle(String noteId, Set<String> visited) {
        if (visited.contains(noteId)) {
            return true;
        }

        Note note = database.get(noteId);
        if (note == null || note.getDependencies() == null) {
            return false;
        }

        visited.add(noteId);
        for (String depId : note.getDependencies()) {
            if (detectCycle(depId, new HashSet<>(visited))) {
                return true;
            }
        }

        return false;
    }
}
