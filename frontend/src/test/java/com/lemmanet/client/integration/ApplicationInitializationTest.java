package com.lemmanet.client.integration;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.Library;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.UndoTreeManager;
import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.editor.LaTeXShortcuts;
import com.lemmanet.client.ui.commands.CommandRegistry;
import com.lemmanet.client.ui.commands.Command;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests that verify the full application initialization process
 * and integration between real components
 */
public class ApplicationInitializationTest {

    @Test
    public void testApplicationCanInitializeBasicComponents() {
        // Test that we can create all core components without errors

        // 1. Create note cache (storage layer)
        NoteCache cache = null;
        try {
            cache = new NoteCache(10 * 1024 * 1024); // 10MB
            assertNotNull(cache);
            assertEquals(0, cache.size());
        } catch (Exception e) {
            fail("Failed to initialize NoteCache: " + e.getMessage());
        }

        // 2. Create command registry (UI layer)
        CommandRegistry commandRegistry = null;
        try {
            commandRegistry = new CommandRegistry();
            assertNotNull(commandRegistry);
            assertTrue(commandRegistry.getAllCommands().size() > 0,
                "Command registry should have default commands");
        } catch (Exception e) {
            fail("Failed to initialize CommandRegistry: " + e.getMessage());
        }

        // 3. Verify LaTeX shortcuts are available
        try {
            assertNotNull(LaTeXShortcuts.getAllShortcuts());
            assertTrue(LaTeXShortcuts.getAllShortcuts().size() > 0,
                "LaTeX shortcuts should be initialized");
        } catch (Exception e) {
            fail("Failed to access LaTeX shortcuts: " + e.getMessage());
        }
    }

    @Test
    public void testComponentDependencies() {
        // Test that components can work together

        // Create note cache
        NoteCache cache = new NoteCache(5 * 1024 * 1024);

        // Create a note
        Note note = new Note();
        note.setTitle("Test Note");
        note.setContent("Test content");

        // Cache the note
        cache.put(note.getId(), note);

        // Retrieve it
        Note retrieved = cache.get(note.getId());
        assertNotNull(retrieved, "Should be able to retrieve cached note");
        assertEquals(note.getId(), retrieved.getId());

        // Create undo tree for the note
        UndoTree undoTree = new UndoTree(note.getId());
        undoTree.initialize(note.getContent());

        assertEquals(note.getContent(), undoTree.getCurrentContent(),
            "Undo tree should be initialized with note content");
    }

    @Test
    public void testNoteModelIntegrity() {
        // Test that Note model maintains data integrity

        Note note = new Note();

        // Verify required fields are initialized
        assertNotNull(note.getId(), "Note ID should be auto-generated");
        assertNotNull(note.getTitle(), "Note title should have default value");
        assertNotNull(note.getTags(), "Tags list should be initialized");
        assertNotNull(note.getDependencies(), "Dependencies list should be initialized");
        assertTrue(note.getCreated() > 0, "Created timestamp should be set");
        assertTrue(note.getUpdated() > 0, "Updated timestamp should be set");

        // Verify we can set all fields without errors
        try {
            note.setTitle("New Title");
            note.setContent("New Content");
            note.setParentId("parent_123");

            List<String> tags = new ArrayList<>();
            tags.add("tag1");
            note.setTags(tags);

            List<String> deps = new ArrayList<>();
            deps.add("dep1");
            note.setDependencies(deps);

            note.touch();

            assertTrue(note.getUpdated() >= note.getCreated(),
                "Updated timestamp should be >= created");
        } catch (Exception e) {
            fail("Note model should handle all field updates: " + e.getMessage());
        }
    }

    @Test
    public void testUndoTreeInitialization() {
        // Test that undo tree initializes correctly

        String noteId = "test_note_123";
        String initialContent = "Initial content";

        UndoTree undoTree = new UndoTree(noteId);
        assertNotNull(undoTree);

        undoTree.initialize(initialContent);

        assertNotNull(undoTree.getRootId(), "Root should be initialized");
        assertNotNull(undoTree.getCurrentId(), "Current should be initialized");
        assertEquals(undoTree.getRootId(), undoTree.getCurrentId(),
            "Current should start at root");
        assertEquals(initialContent, undoTree.getCurrentContent(),
            "Should have initial content");

        // Verify undo tree structure
        assertNotNull(undoTree.getNodes(), "Nodes map should exist");
        assertTrue(undoTree.getNodes().size() > 0, "Should have at least root node");
    }

    @Test
    public void testCommandRegistryHasRequiredCommands() {
        // Test that command registry initializes with required commands

        CommandRegistry registry = new CommandRegistry();
        List<Command> commands = registry.getAllCommands();

        assertNotNull(commands);
        assertTrue(commands.size() >= 2,
            "Should have at least Focus Tree and Focus Editor commands");

        // Verify commands have required properties
        for (Command cmd : commands) {
            assertNotNull(cmd.getLabel(), "Command label should not be null");
            assertNotNull(cmd.getDescription(), "Command description should not be null");
            assertNotNull(cmd.getShortcut(), "Command shortcut should not be null");
            assertFalse(cmd.getLabel().isEmpty(), "Command label should not be empty");

            // Verify isEnabled works
            try {
                boolean enabled = cmd.isEnabled();
                // Just checking it doesn't throw
            } catch (Exception e) {
                fail("Command.isEnabled() should not throw: " + e.getMessage());
            }
        }

        // Verify we can get enabled commands
        List<Command> enabled = registry.getEnabledCommands();
        assertNotNull(enabled);
    }

    @Test
    public void testLatexShortcutsAvailability() {
        // Test that LaTeX shortcuts are properly initialized

        Map<String, String> shortcuts = LaTeXShortcuts.getAllShortcuts();

        assertNotNull(shortcuts);
        assertTrue(shortcuts.size() > 0, "Should have LaTeX shortcuts");

        // Verify common shortcuts
        assertTrue(LaTeXShortcuts.isShortcut("\\frac"), "Should have \\frac");
        assertTrue(LaTeXShortcuts.isShortcut("\\sum"), "Should have \\sum");
        assertTrue(LaTeXShortcuts.isShortcut("\\int"), "Should have \\int");

        // Verify expansions are valid
        for (Map.Entry<String, String> entry : shortcuts.entrySet()) {
            assertNotNull(entry.getKey(), "Shortcut key should not be null");
            assertNotNull(entry.getValue(), "Shortcut expansion should not be null");
            assertFalse(entry.getKey().isEmpty(), "Shortcut key should not be empty");
            assertFalse(entry.getValue().isEmpty(), "Shortcut expansion should not be empty");
        }
    }

    @Test
    public void testLibraryModelIntegrity() {
        // Test that Library model works correctly

        Library library = new Library();

        // Verify defaults
        assertEquals(1, library.getVersion(), "Default version should be 1");

        // Test setting properties
        library.setName("Test Library");
        library.setRootNoteId("root_123");
        library.setAuthor("Test Author");
        library.setVersion(2);

        assertEquals("Test Library", library.getName());
        assertEquals("root_123", library.getRootNoteId());
        assertEquals("Test Author", library.getAuthor());
        assertEquals(2, library.getVersion());

        // Test with notes
        List<Note> notes = new ArrayList<>();
        Note note1 = new Note();
        note1.setTitle("Note 1");
        notes.add(note1);

        library.setNotes(notes);
        assertEquals(1, library.getNotes().size());
    }

    @Test
    public void testFullNoteLifecycle() {
        // Test complete note lifecycle: create -> edit -> cache -> undo

        // 1. Create note
        Note note = new Note();
        assertNotNull(note.getId());
        note.setTitle("Lifecycle Test");
        note.setContent("");

        // 2. Add to cache
        NoteCache cache = new NoteCache(1024 * 1024);
        cache.put(note.getId(), note);

        // 3. Create undo tree
        UndoTree undoTree = new UndoTree(note.getId());
        undoTree.initialize(note.getContent());

        // 4. Edit content
        undoTree.push("First edit");
        note.setContent(undoTree.getCurrentContent());

        undoTree.push("Second edit");
        note.setContent(undoTree.getCurrentContent());

        assertEquals("Second edit", note.getContent());

        // 5. Undo
        undoTree.undo();
        note.setContent(undoTree.getCurrentContent());
        assertEquals("First edit", note.getContent());

        // 6. Update cache
        cache.put(note.getId(), note);

        // 7. Retrieve from cache
        Note cached = cache.get(note.getId());
        assertNotNull(cached);
        assertEquals("First edit", cached.getContent());
    }

    @Test
    public void testNoteHierarchyIntegrity() {
        // Test that note hierarchy relationships work correctly

        Map<String, Note> database = new HashMap<>();

        // Create root
        Note root = new Note();
        root.setTitle("Root");
        database.put(root.getId(), root);

        // Create children
        Note child1 = new Note();
        child1.setTitle("Child 1");
        child1.setParentId(root.getId());
        database.put(child1.getId(), child1);

        Note child2 = new Note();
        child2.setTitle("Child 2");
        child2.setParentId(root.getId());
        database.put(child2.getId(), child2);

        // Verify relationships
        assertEquals(3, database.size());
        assertNull(root.getParentId(), "Root should have no parent");
        assertEquals(root.getId(), child1.getParentId());
        assertEquals(root.getId(), child2.getParentId());

        // Verify we can find children
        List<Note> children = new ArrayList<>();
        for (Note note : database.values()) {
            if (root.getId().equals(note.getParentId())) {
                children.add(note);
            }
        }
        assertEquals(2, children.size(), "Root should have 2 children");
    }

    @Test
    public void testCacheLRUEviction() {
        // Test that cache LRU eviction works correctly

        // Small cache to force eviction
        NoteCache cache = new NoteCache(10 * 1024); // 10KB

        // Add notes with content
        List<Note> notes = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            // Add some content to increase size
            StringBuilder content = new StringBuilder();
            for (int j = 0; j < 100; j++) {
                content.append("Content line ").append(j).append("\n");
            }
            note.setContent(content.toString());
            notes.add(note);
            cache.put(note.getId(), note);
        }

        // Some notes should have been evicted
        assertTrue(cache.size() < 20, "Cache should have evicted some notes");
        assertTrue(cache.getCurrentSizeBytes() <= cache.getMaxSizeBytes(),
            "Cache should not exceed max size");

        // Most recent notes should still be in cache
        Note lastNote = notes.get(notes.size() - 1);
        assertNotNull(cache.get(lastNote.getId()),
            "Most recently added note should be in cache");
    }

    @Test
    public void testMultipleUndoTreesIndependence() {
        // Test that multiple undo trees work independently

        // Create two notes with separate undo trees
        Note note1 = new Note();
        note1.setTitle("Note 1");
        UndoTree tree1 = new UndoTree(note1.getId());
        tree1.initialize("");

        Note note2 = new Note();
        note2.setTitle("Note 2");
        UndoTree tree2 = new UndoTree(note2.getId());
        tree2.initialize("");

        // Edit note1
        tree1.push("Note 1 content");

        // Edit note2
        tree2.push("Note 2 content");

        // Verify independence
        assertEquals("Note 1 content", tree1.getCurrentContent());
        assertEquals("Note 2 content", tree2.getCurrentContent());

        // Undo note1
        tree1.undo();
        assertEquals("", tree1.getCurrentContent());

        // Note2 should be unaffected
        assertEquals("Note 2 content", tree2.getCurrentContent());
    }

    @Test
    public void testNoteTagsAndDependenciesIntegration() {
        // Test that tags and dependencies work together

        Map<String, Note> database = new HashMap<>();

        // Create prerequisite note
        Note prereq = new Note();
        prereq.setTitle("Prerequisite");
        List<String> prereqTags = new ArrayList<>();
        prereqTags.add("fundamental");
        prereq.setTags(prereqTags);
        database.put(prereq.getId(), prereq);

        // Create dependent note
        Note dependent = new Note();
        dependent.setTitle("Advanced Topic");

        List<String> tags = new ArrayList<>();
        tags.add("advanced");
        dependent.setTags(tags);

        List<String> deps = new ArrayList<>();
        deps.add(prereq.getId());
        dependent.setDependencies(deps);

        database.put(dependent.getId(), dependent);

        // Verify we can query by tags
        List<Note> fundamentalNotes = new ArrayList<>();
        for (Note note : database.values()) {
            if (note.getTags() != null && note.getTags().contains("fundamental")) {
                fundamentalNotes.add(note);
            }
        }
        assertEquals(1, fundamentalNotes.size());

        // Verify dependencies exist
        for (String depId : dependent.getDependencies()) {
            assertTrue(database.containsKey(depId),
                "Dependency should exist in database");
        }
    }

    @Test
    public void testCommandRegistryCanAddCustomCommands() {
        // Test that command registry supports extension

        CommandRegistry registry = new CommandRegistry();
        int initialSize = registry.getAllCommands().size();

        // Add custom command
        Command customCommand = new Command() {
            @Override
            public String getLabel() {
                return "Custom Command";
            }

            @Override
            public String getDescription() {
                return "A custom test command";
            }

            @Override
            public String getShortcut() {
                return "Ctrl+T";
            }

            @Override
            public void execute() {
                // Custom action
            }
        };

        registry.register(customCommand);

        assertEquals(initialSize + 1, registry.getAllCommands().size(),
            "Registry should have one more command");

        assertTrue(registry.getAllCommands().contains(customCommand),
            "Registry should contain custom command");
    }

    @Test
    public void testNoteCacheAndDatabaseIntegration() {
        // Test integration between cache and database simulation

        Map<String, Note> database = new HashMap<>();
        NoteCache cache = new NoteCache(50 * 1024);

        // Create and save note
        Note note = new Note();
        note.setTitle("Test Note");
        note.setContent("Test Content");

        // Save to database
        database.put(note.getId(), note);

        // Load to cache
        cache.put(note.getId(), note);

        // Modify note
        note.setTitle("Modified Title");
        database.put(note.getId(), note);

        // Cache and database should have same reference in Java
        Note fromCache = cache.get(note.getId());
        Note fromDb = database.get(note.getId());

        assertEquals("Modified Title", fromCache.getTitle());
        assertEquals("Modified Title", fromDb.getTitle());
    }

    @Test
    public void testErrorRecoveryScenarios() {
        // Test that components handle errors gracefully

        NoteCache cache = new NoteCache(1024);

        // Try to get non-existent note
        Note notFound = cache.get("nonexistent");
        assertNull(notFound, "Should return null for non-existent note");

        // Try to put null note
        cache.put("test", null);
        assertFalse(cache.contains("test"), "Should not cache null note");

        // Try to put with null ID
        Note note = new Note();
        cache.put(null, note);
        // Should not crash

        // Create undo tree with empty content
        UndoTree tree = new UndoTree("test");
        tree.initialize(null);
        assertNull(tree.getCurrentContent(), "Should handle null content");

        tree.push("");
        assertEquals("", tree.getCurrentContent(), "Should handle empty content");
    }
}
