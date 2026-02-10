package com.lemmanet.client.integration;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.LaTeXShortcuts;
import com.lemmanet.client.ui.commands.CommandRegistry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests that verify components are properly wired together
 * and catch initialization order errors
 */
public class ComponentWiringTest {

    @Test
    public void testInitializationOrderMatters() {
        // Test that components can be initialized in correct order

        // Step 1: Storage layer (must be first)
        NoteCache cache = null;
        try {
            cache = new NoteCache(10 * 1024 * 1024);
            assertNotNull(cache, "Storage layer should initialize");
        } catch (Exception e) {
            fail("Storage layer failed to initialize: " + e.getMessage());
        }

        // Step 2: Model layer (depends on storage)
        Note note = null;
        try {
            note = new Note();
            assertNotNull(note, "Model layer should initialize");
            assertNotNull(note.getId(), "Note should have ID");
        } catch (Exception e) {
            fail("Model layer failed to initialize: " + e.getMessage());
        }

        // Step 3: Editor layer (depends on model)
        UndoTree undoTree = null;
        try {
            undoTree = new UndoTree(note.getId());
            undoTree.initialize("");
            assertNotNull(undoTree, "Editor layer should initialize");
        } catch (Exception e) {
            fail("Editor layer failed to initialize: " + e.getMessage());
        }

        // Step 4: UI layer (depends on all above)
        CommandRegistry registry = null;
        try {
            registry = new CommandRegistry();
            assertNotNull(registry, "UI layer should initialize");
        } catch (Exception e) {
            fail("UI layer failed to initialize: " + e.getMessage());
        }

        // Verify all components work together
        assertNotNull(cache);
        assertNotNull(note);
        assertNotNull(undoTree);
        assertNotNull(registry);
    }

    @Test
    public void testComponentsCannotBeNull() {
        // Test that critical components reject null inputs

        // NoteCache should handle null gracefully
        NoteCache cache = new NoteCache(1024);

        Note note = new Note();
        cache.put(null, note); // Null key
        assertEquals(0, cache.size(), "Should not cache with null key");

        cache.put(note.getId(), null); // Null value
        assertEquals(0, cache.size(), "Should not cache null value");

        Note retrieved = cache.get(null); // Get with null key
        assertNull(retrieved, "Should return null for null key");
    }

    @Test
    public void testCriticalClassesCanBeInstantiated() {
        // Test that all critical classes can be instantiated without errors

        List<Class<?>> criticalClasses = Arrays.asList(
            Note.class,
            NoteCache.class,
            UndoTree.class,
            CommandRegistry.class
        );

        for (Class<?> clazz : criticalClasses) {
            try {
                if (clazz == Note.class) {
                    Note instance = new Note();
                    assertNotNull(instance, clazz.getSimpleName() + " should be instantiable");
                } else if (clazz == NoteCache.class) {
                    NoteCache instance = new NoteCache(1024);
                    assertNotNull(instance, clazz.getSimpleName() + " should be instantiable");
                } else if (clazz == UndoTree.class) {
                    UndoTree instance = new UndoTree("test");
                    instance.initialize("");
                    assertNotNull(instance, clazz.getSimpleName() + " should be instantiable");
                } else if (clazz == CommandRegistry.class) {
                    CommandRegistry instance = new CommandRegistry();
                    assertNotNull(instance, clazz.getSimpleName() + " should be instantiable");
                }
            } catch (Exception e) {
                fail("Failed to instantiate " + clazz.getSimpleName() + ": " + e.getMessage());
            }
        }
    }

    @Test
    public void testStaticUtilitiesAreAccessible() {
        // Test that static utility classes work without initialization

        try {
            // LaTeXShortcuts should work immediately
            Map<String, String> shortcuts = LaTeXShortcuts.getAllShortcuts();
            assertNotNull(shortcuts, "LaTeX shortcuts should be accessible");
            assertTrue(shortcuts.size() > 0, "Should have shortcuts");

            // Individual shortcut queries should work
            boolean hasFrac = LaTeXShortcuts.isShortcut("\\frac");
            assertTrue(hasFrac, "Should recognize \\frac");

            String fracExpansion = LaTeXShortcuts.getExpansion("\\frac");
            assertNotNull(fracExpansion, "Should have expansion for \\frac");

        } catch (Exception e) {
            fail("Static utilities failed: " + e.getMessage());
        }
    }

    @Test
    public void testCircularDependencyDetection() {
        // Test that we can detect circular dependencies in notes

        Map<String, Note> database = new HashMap<>();

        Note noteA = new Note("a", "A");
        Note noteB = new Note("b", "B");
        Note noteC = new Note("c", "C");

        // Create circular dependency chain: A -> B -> C -> A
        List<String> depsA = new ArrayList<>();
        depsA.add("b");
        noteA.setDependencies(depsA);

        List<String> depsB = new ArrayList<>();
        depsB.add("c");
        noteB.setDependencies(depsB);

        List<String> depsC = new ArrayList<>();
        depsC.add("a");
        noteC.setDependencies(depsC);

        database.put("a", noteA);
        database.put("b", noteB);
        database.put("c", noteC);

        // Detect circular dependency
        boolean circular = hasCircularDependency(database, "a", new HashSet<>());
        assertTrue(circular, "Should detect circular dependency");
    }

    @Test
    public void testOrphanedResourceCleanup() {
        // Test detecting orphaned resources

        Map<String, Note> database = new HashMap<>();
        Map<String, UndoTree> undoTrees = new HashMap<>();

        // Create note with undo tree
        Note note = new Note();
        database.put(note.getId(), note);

        UndoTree tree = new UndoTree(note.getId());
        tree.initialize("content");
        undoTrees.put(note.getId(), tree);

        assertEquals(1, database.size());
        assertEquals(1, undoTrees.size());

        // Delete note but leave undo tree
        database.remove(note.getId());

        // Detect orphaned undo tree
        List<String> orphanedTrees = new ArrayList<>();
        for (String treeId : undoTrees.keySet()) {
            if (!database.containsKey(treeId)) {
                orphanedTrees.add(treeId);
            }
        }

        assertEquals(1, orphanedTrees.size(),
            "Should detect orphaned undo tree");
    }

    @Test
    public void testCacheMemoryPressure() {
        // Test that cache handles memory pressure correctly

        NoteCache cache = new NoteCache(50 * 1024); // 50KB

        int notesAdded = 0;
        int notesFailed = 0;

        // Try to add many large notes
        for (int i = 0; i < 100; i++) {
            try {
                Note note = new Note();
                note.setTitle("Note " + i);

                // Create large content
                StringBuilder content = new StringBuilder();
                for (int j = 0; j < 500; j++) {
                    content.append("Large content line ").append(j).append("\n");
                }
                note.setContent(content.toString());

                cache.put(note.getId(), note);
                notesAdded++;
            } catch (Exception e) {
                notesFailed++;
            }
        }

        // Cache should have handled memory pressure
        assertTrue(cache.getCurrentSizeBytes() <= cache.getMaxSizeBytes(),
            "Cache should not exceed memory limit");

        assertTrue(cache.size() < 100,
            "Cache should have evicted notes due to memory pressure");

        assertTrue(notesFailed == 0,
            "Cache operations should not throw exceptions");
    }

    @Test
    public void testConcurrentDataStructures() {
        // Test that data structures handle concurrent-like access

        Map<String, Note> database = new HashMap<>();
        NoteCache cache = new NoteCache(10 * 1024);

        // Simulate rapid additions
        for (int i = 0; i < 50; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            database.put(note.getId(), note);
            cache.put(note.getId(), note);
        }

        // Simulate rapid retrievals
        int found = 0;
        for (String id : new ArrayList<>(database.keySet())) {
            Note fromDb = database.get(id);
            if (fromDb != null) found++;
        }

        assertEquals(50, found, "All notes should be retrievable");

        // Simulate rapid deletions
        List<String> toDelete = new ArrayList<>(database.keySet()).subList(0, 25);
        for (String id : toDelete) {
            database.remove(id);
            cache.remove(id);
        }

        assertEquals(25, database.size(), "Half should be deleted");
    }

    @Test
    public void testResourceLimits() {
        // Test handling of extreme resource usage

        // Test very large note
        Note largeNote = new Note();
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 100000; i++) {
            huge.append("x");
        }
        largeNote.setContent(huge.toString());
        assertTrue(largeNote.getContent().length() > 90000,
            "Should handle very large content");

        // Test very deep hierarchy
        Map<String, Note> database = new HashMap<>();
        Note parent = new Note("root", "Root");
        database.put(parent.getId(), parent);

        for (int i = 0; i < 100; i++) {
            Note child = new Note("level_" + i, "Level " + i);
            child.setParentId(parent.getId());
            database.put(child.getId(), child);
            parent = child;
        }

        assertEquals(101, database.size(), "Should handle deep hierarchy");

        // Test many tags
        Note taggedNote = new Note();
        List<String> manyTags = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            manyTags.add("tag_" + i);
        }
        taggedNote.setTags(manyTags);
        assertEquals(1000, taggedNote.getTags().size(),
            "Should handle many tags");
    }

    @Test
    public void testNullPointerSafety() {
        // Test that common operations don't throw NullPointerException

        Note note = new Note();

        // Set fields to null
        note.setParentId(null);
        note.setContent(null);

        // Operations should not crash
        assertNull(note.getParentId());
        assertNull(note.getContent());

        // Tags and dependencies should handle null
        note.setTags(null);
        note.setDependencies(null);

        // Cache operations with null
        NoteCache cache = new NoteCache(1024);
        cache.put(null, note);
        cache.put("key", null);
        cache.get(null);
        cache.remove(null);

        // No assertions needed - just checking no NPE thrown
    }

    @Test
    public void testDataIntegrityAfterOperations() {
        // Test that data remains consistent after multiple operations

        Map<String, Note> database = new HashMap<>();

        // Create and modify notes
        for (int i = 0; i < 10; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content " + i);
            database.put(note.getId(), note);
        }

        // Modify all notes
        for (Note note : database.values()) {
            note.setTitle(note.getTitle() + " (modified)");
            note.touch();
        }

        // Verify all modifications
        for (Note note : database.values()) {
            assertTrue(note.getTitle().contains("(modified)"),
                "All notes should be modified");
            assertTrue(note.getUpdated() >= note.getCreated(),
                "Updated should be >= created");
        }

        // Verify no data corruption
        assertEquals(10, database.size(), "Should still have 10 notes");
    }

    @Test
    public void testCommandRegistryThreadSafety() {
        // Test that command registry can handle rapid registrations

        CommandRegistry registry = new CommandRegistry();
        int initialSize = registry.getAllCommands().size();

        // Rapidly register commands
        for (int i = 0; i < 50; i++) {
            final int index = i;
            registry.register(new com.lemmanet.client.ui.commands.Command() {
                @Override
                public String getLabel() {
                    return "Command " + index;
                }

                @Override
                public String getDescription() {
                    return "Description " + index;
                }

                @Override
                public String getShortcut() {
                    return "";
                }

                @Override
                public void execute() {
                }
            });
        }

        assertEquals(initialSize + 50, registry.getAllCommands().size(),
            "Should have all registered commands");
    }

    // Helper method for circular dependency detection
    private boolean hasCircularDependency(Map<String, Note> database, String noteId, Set<String> visited) {
        if (visited.contains(noteId)) {
            return true; // Found cycle
        }

        Note note = database.get(noteId);
        if (note == null || note.getDependencies() == null) {
            return false;
        }

        visited.add(noteId);

        for (String depId : note.getDependencies()) {
            if (hasCircularDependency(database, depId, new HashSet<>(visited))) {
                return true;
            }
        }

        return false;
    }
}
