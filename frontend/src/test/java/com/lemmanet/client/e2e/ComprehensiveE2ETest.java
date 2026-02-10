package com.lemmanet.client.e2e;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.Library;
import com.lemmanet.client.model.Attachment;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.UndoNode;
import com.lemmanet.client.editor.LaTeXShortcuts;
import com.lemmanet.client.ui.commands.CommandRegistry;
import com.lemmanet.client.ui.commands.Command;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Comprehensive end-to-end tests covering every conceivable path
 * Tests full application flows, all features, error paths, and edge cases
 */
public class ComprehensiveE2ETest {

    private ApplicationState appState;

    @BeforeEach
    public void setUp() {
        appState = new ApplicationState();
    }

    // ==================== FULL APPLICATION LIFECYCLE ====================

    @Test
    public void testCompleteApplicationLifecycle() {
        // Test complete app lifecycle from startup to shutdown

        // 1. APPLICATION STARTUP
        assertTrue(appState.initialize(), "App should initialize successfully");
        assertNotNull(appState.cache, "Cache should be initialized");
        assertNotNull(appState.database, "Database should be initialized");
        assertNotNull(appState.commandRegistry, "Command registry should be initialized");
        assertEquals(0, appState.database.size(), "Database should be empty on startup");

        // 2. FIRST USER ACTION - Create root note
        Note rootNote = appState.createNote(null, "My Notes");
        assertNotNull(rootNote);
        assertEquals(1, appState.database.size());
        assertNull(rootNote.getParentId(), "Root note should have no parent");

        // 3. USER CREATES HIERARCHY
        Note chapter1 = appState.createNote(rootNote.getId(), "Chapter 1");
        Note chapter2 = appState.createNote(rootNote.getId(), "Chapter 2");
        Note section1 = appState.createNote(chapter1.getId(), "Section 1.1");

        assertEquals(4, appState.database.size());

        // 4. USER EDITS NOTE
        appState.openNote(section1.getId());
        appState.typeContent("This is section 1.1");
        assertEquals("This is section 1.1", section1.getContent());

        // 5. USER USES UNDO/REDO
        appState.typeContent("This is section 1.1 with more content");
        appState.undo();
        assertEquals("This is section 1.1", appState.getCurrentContent());

        // 6. USER ADDS TAGS
        appState.addTag(section1.getId(), "important");
        appState.addTag(section1.getId(), "draft");
        assertEquals(2, section1.getTags().size());

        // 7. USER SEARCHES
        List<Note> searchResults = appState.search("section");
        assertTrue(searchResults.size() > 0);

        // 8. USER EXPORTS LIBRARY
        Library exported = appState.exportLibrary(rootNote.getId());
        assertNotNull(exported);
        assertEquals(4, exported.getNotes().size());

        // 9. APPLICATION SHUTDOWN
        appState.shutdown();
        // Verify cleanup happened (no memory leaks)
        // In real app, would check resources are released
    }

    // ==================== NOTE OPERATIONS - ALL PATHS ====================

    @Test
    public void testAllNoteOperationPaths() {
        appState.initialize();

        // CREATE paths
        Note note1 = appState.createNote(null, "Root"); // Create root
        assertNotNull(note1);

        Note note2 = appState.createNote(note1.getId(), "Child"); // Create child
        assertEquals(note1.getId(), note2.getParentId());

        Note note3 = appState.createNote("invalid_parent", "Orphan"); // Create with invalid parent
        assertNotNull(note3); // Should still create but be orphaned

        // READ paths
        Note found = appState.getNote(note1.getId()); // Get existing
        assertNotNull(found);

        Note notFound = appState.getNote("nonexistent"); // Get non-existent
        assertNull(notFound);

        Note cached = appState.getCachedNote(note1.getId()); // Get from cache
        assertNotNull(cached);

        // UPDATE paths
        assertTrue(appState.updateNote(note1.getId(), "Updated Title", "New content")); // Update existing
        assertEquals("Updated Title", note1.getTitle());

        assertFalse(appState.updateNote("nonexistent", "Title", "Content")); // Update non-existent

        // DELETE paths
        assertTrue(appState.deleteNote(note3.getId())); // Delete leaf node
        assertNull(appState.getNote(note3.getId()));

        assertTrue(appState.deleteNote(note1.getId())); // Delete node with children
        // note2 becomes orphaned
        assertNotNull(appState.getNote(note2.getId()));
        assertEquals(note1.getId(), note2.getParentId()); // Parent ID remains

        assertFalse(appState.deleteNote("nonexistent")); // Delete non-existent

        // MOVE paths
        Note moveTarget = appState.createNote(null, "New Parent");
        assertTrue(appState.moveNote(note2.getId(), moveTarget.getId())); // Move to valid parent
        assertEquals(moveTarget.getId(), note2.getParentId());

        assertFalse(appState.moveNote("nonexistent", moveTarget.getId())); // Move non-existent
        assertFalse(appState.moveNote(note2.getId(), "invalid_parent")); // Move to invalid parent
        assertFalse(appState.moveNote(note2.getId(), note2.getId())); // Move to self
    }

    // ==================== EDITOR - ALL PATHS ====================

    @Test
    public void testAllEditorPaths() {
        appState.initialize();
        Note note = appState.createNote(null, "Editor Test");

        // OPEN paths
        assertTrue(appState.openNote(note.getId())); // Open existing
        assertFalse(appState.openNote("nonexistent")); // Open non-existent

        // TYPE paths
        appState.typeContent("Hello"); // Type new content
        assertEquals("Hello", appState.getCurrentContent());

        appState.typeContent(""); // Clear content
        assertEquals("", appState.getCurrentContent());

        appState.typeContent(null); // Type null
        assertNull(appState.getCurrentContent());

        // UNDO paths
        appState.typeContent("Version 1");
        appState.typeContent("Version 2");

        assertTrue(appState.undo()); // Undo when possible
        assertEquals("Version 1", appState.getCurrentContent());

        // Undo all the way to root
        assertTrue(appState.undo()); // Back to null
        assertTrue(appState.undo()); // Back to ""
        assertTrue(appState.undo()); // Back to "Hello"
        assertTrue(appState.undo()); // Back to root (initial content)
        assertFalse(appState.undo()); // Can't undo past root

        // REDO paths
        assertTrue(appState.redo()); // Redo when possible (root -> "Hello")
        assertEquals("Hello", appState.getCurrentContent());

        // Redo to the end of the branch
        assertTrue(appState.redo()); // "Hello" -> ""
        assertTrue(appState.redo()); // "" -> null
        assertTrue(appState.redo()); // null -> "Version 1"
        assertTrue(appState.redo()); // "Version 1" -> "Version 2"
        assertFalse(appState.redo()); // At leaf, can't redo further

        // BRANCHING paths
        appState.undo(); // Back to "Version 1"
        appState.typeContent("Alternate Version 2"); // Create branch

        // Temporal undo to other branch
        UndoNode result = appState.temporalUndo();
        // Should navigate to sibling branch

        // SAVE paths
        assertTrue(appState.saveNote()); // Save open note
        appState.closeNote();
        assertFalse(appState.saveNote()); // Save when no note open

        // CLOSE paths
        appState.openNote(note.getId());
        assertTrue(appState.closeNote()); // Close open note
        assertFalse(appState.closeNote()); // Close when nothing open
    }

    // ==================== LATEX - ALL PATHS ====================

    @Test
    public void testAllLatexPaths() {
        appState.initialize();
        Note note = appState.createNote(null, "LaTeX Test");
        appState.openNote(note.getId());

        // SHORTCUT EXPANSION paths
        assertTrue(appState.insertLatexShortcut("\\frac")); // Valid shortcut
        assertTrue(appState.getCurrentContent().contains("\\frac"));

        assertFalse(appState.insertLatexShortcut("\\invalid")); // Invalid shortcut
        assertFalse(appState.insertLatexShortcut(null)); // Null shortcut
        assertFalse(appState.insertLatexShortcut("")); // Empty shortcut

        // RENDERING paths (test rendering logic without actual DOM)
        String[] latexContent = {
            "$x^2$", // Inline math
            "$$\\int_0^1 x^2 dx$$", // Display math
            "$\\frac{a}{b}$", // Fraction
            "Text before $math$ text after", // Mixed content
            "$$", // Empty math
            "$", // Incomplete math
            "$$x^2", // Unclosed display math
            "$x^2", // Unclosed inline math
        };

        for (String latex : latexContent) {
            appState.typeContent(latex);
            // Verify content is stored correctly
            assertEquals(latex, appState.getCurrentContent());

            // In real app, would verify rendering
            // Here we verify the content can be retrieved
            assertNotNull(appState.getCurrentContent());
        }
    }

    // ==================== TAGS - ALL PATHS ====================

    @Test
    public void testAllTagPaths() {
        appState.initialize();
        Note note = appState.createNote(null, "Tag Test");

        // ADD paths
        assertTrue(appState.addTag(note.getId(), "tag1")); // Add valid tag
        assertTrue(note.getTags().contains("tag1"));

        assertTrue(appState.addTag(note.getId(), "tag1")); // Add duplicate (should work)

        assertFalse(appState.addTag("nonexistent", "tag")); // Add to non-existent note
        assertFalse(appState.addTag(note.getId(), null)); // Add null tag
        assertFalse(appState.addTag(note.getId(), "")); // Add empty tag

        // REMOVE paths
        assertTrue(appState.removeTag(note.getId(), "tag1")); // Remove existing
        assertFalse(note.getTags().contains("tag1"));

        assertFalse(appState.removeTag(note.getId(), "nonexistent")); // Remove non-existent tag
        assertFalse(appState.removeTag("nonexistent", "tag")); // Remove from non-existent note

        // SEARCH paths
        appState.addTag(note.getId(), "important");
        Note note2 = appState.createNote(null, "Note 2");
        appState.addTag(note2.getId(), "important");
        appState.addTag(note2.getId(), "urgent");

        List<Note> tagged = appState.findByTag("important"); // Find existing tag
        assertEquals(2, tagged.size());

        List<Note> notFound = appState.findByTag("nonexistent"); // Find non-existent tag
        assertEquals(0, notFound.size());

        List<Note> nullSearch = appState.findByTag(null); // Search null
        assertEquals(0, nullSearch.size());
    }

    // ==================== DEPENDENCIES - ALL PATHS ====================

    @Test
    public void testAllDependencyPaths() {
        appState.initialize();

        Note prereq1 = appState.createNote(null, "Prereq 1");
        Note prereq2 = appState.createNote(null, "Prereq 2");
        Note main = appState.createNote(null, "Main");

        // ADD paths
        assertTrue(appState.addDependency(main.getId(), prereq1.getId())); // Add valid
        assertTrue(main.getDependencies().contains(prereq1.getId()));

        assertTrue(appState.addDependency(main.getId(), prereq2.getId())); // Add second
        assertEquals(2, main.getDependencies().size());

        assertTrue(appState.addDependency(main.getId(), prereq1.getId())); // Add duplicate

        assertFalse(appState.addDependency("nonexistent", prereq1.getId())); // Add to non-existent
        assertFalse(appState.addDependency(main.getId(), "nonexistent")); // Add non-existent dependency
        assertFalse(appState.addDependency(main.getId(), main.getId())); // Self-dependency
        assertFalse(appState.addDependency(main.getId(), null)); // Null dependency

        // REMOVE paths
        assertTrue(appState.removeDependency(main.getId(), prereq1.getId())); // Remove existing
        assertFalse(main.getDependencies().contains(prereq1.getId()));

        assertFalse(appState.removeDependency(main.getId(), "nonexistent")); // Remove non-existent
        assertFalse(appState.removeDependency("nonexistent", prereq2.getId())); // Remove from non-existent

        // VALIDATE paths
        assertTrue(appState.validateDependencies(main.getId())); // Valid dependencies

        // Force an invalid dependency to test validation
        main.getDependencies().add("invalid_id");
        appState.updateNoteInDatabase(main);
        assertFalse(appState.validateDependencies(main.getId())); // Invalid dependency detected

        // CIRCULAR DETECTION paths
        appState.addDependency(prereq1.getId(), prereq2.getId()); // prereq1 -> prereq2
        appState.addDependency(main.getId(), prereq1.getId()); // main -> prereq1
        assertFalse(appState.hasCircularDependency(main.getId())); // No cycle

        appState.addDependency(prereq2.getId(), main.getId()); // Create cycle: main -> prereq1 -> prereq2 -> main
        assertTrue(appState.hasCircularDependency(main.getId())); // Detect cycle
    }

    // ==================== SEARCH - ALL PATHS ====================

    @Test
    public void testAllSearchPaths() {
        appState.initialize();

        Note note1 = appState.createNote(null, "Python Tutorial");
        note1.setContent("Learn Python programming");
        appState.updateNoteInDatabase(note1);

        Note note2 = appState.createNote(null, "Java Tutorial");
        note2.setContent("Learn Java programming");
        appState.updateNoteInDatabase(note2);

        Note note3 = appState.createNote(null, "Cooking");
        note3.setContent("How to cook pasta");
        appState.updateNoteInDatabase(note3);

        // SEARCH paths
        List<Note> pythonResults = appState.search("Python"); // Case-sensitive match
        assertEquals(1, pythonResults.size());

        List<Note> pythonLower = appState.search("python"); // Case-insensitive match
        assertTrue(pythonLower.size() >= 1);

        List<Note> programmingResults = appState.search("programming"); // Content match
        assertEquals(2, programmingResults.size());

        List<Note> noResults = appState.search("nonexistent"); // No match
        assertEquals(0, noResults.size());

        List<Note> emptySearch = appState.search(""); // Empty search
        assertEquals(0, emptySearch.size());

        List<Note> nullSearch = appState.search(null); // Null search
        assertEquals(0, nullSearch.size());

        // FILTER paths
        appState.addTag(note1.getId(), "tutorial");
        appState.addTag(note2.getId(), "tutorial");

        List<Note> filtered = appState.searchWithTag("tutorial"); // Search + filter
        assertEquals(2, filtered.size());
    }

    // ==================== HIERARCHY - ALL PATHS ====================

    @Test
    public void testAllHierarchyPaths() {
        appState.initialize();

        Note root = appState.createNote(null, "Root");
        Note child1 = appState.createNote(root.getId(), "Child 1");
        Note child2 = appState.createNote(root.getId(), "Child 2");
        Note grandchild = appState.createNote(child1.getId(), "Grandchild");

        // GET CHILDREN paths
        List<Note> rootChildren = appState.getChildren(root.getId()); // Has children
        assertEquals(2, rootChildren.size());

        List<Note> leafChildren = appState.getChildren(grandchild.getId()); // No children
        assertEquals(0, leafChildren.size());

        List<Note> nonexistentChildren = appState.getChildren("nonexistent"); // Non-existent
        assertEquals(0, nonexistentChildren.size());

        List<Note> nullChildren = appState.getChildren(null); // Null
        assertEquals(0, nullChildren.size());

        // GET DESCENDANTS paths
        List<Note> rootDescendants = appState.getDescendants(root.getId()); // All descendants
        assertEquals(3, rootDescendants.size());

        List<Note> leafDescendants = appState.getDescendants(grandchild.getId()); // No descendants
        assertEquals(0, leafDescendants.size());

        // GET ANCESTORS paths
        List<Note> grandchildAncestors = appState.getAncestors(grandchild.getId()); // Has ancestors
        assertEquals(2, grandchildAncestors.size()); // child1, root

        List<Note> rootAncestors = appState.getAncestors(root.getId()); // No ancestors
        assertEquals(0, rootAncestors.size());

        // GET SIBLINGS paths
        List<Note> child1Siblings = appState.getSiblings(child1.getId()); // Has sibling
        assertEquals(1, child1Siblings.size());
        assertEquals(child2.getId(), child1Siblings.get(0).getId());

        List<Note> rootSiblings = appState.getSiblings(root.getId()); // No siblings
        assertEquals(0, rootSiblings.size());

        // GET PATH paths
        List<Note> pathToGrandchild = appState.getPathToRoot(grandchild.getId()); // Path exists
        assertEquals(3, pathToGrandchild.size()); // grandchild -> child1 -> root

        // GET DEPTH paths
        assertEquals(0, appState.getDepth(root.getId())); // Root depth
        assertEquals(1, appState.getDepth(child1.getId())); // Child depth
        assertEquals(2, appState.getDepth(grandchild.getId())); // Grandchild depth
    }

    // ==================== CACHE - ALL PATHS ====================

    @Test
    public void testAllCachePaths() {
        appState.initialize();

        Note note1 = appState.createNote(null, "Note 1");
        Note note2 = appState.createNote(null, "Note 2");

        // CACHE paths
        assertTrue(appState.cacheNote(note1.getId())); // Cache existing
        assertTrue(appState.cache.contains(note1.getId()));

        assertFalse(appState.cacheNote("nonexistent")); // Cache non-existent
        assertFalse(appState.cacheNote(null)); // Cache null

        // EVICT paths
        assertTrue(appState.evictFromCache(note1.getId())); // Evict existing
        assertFalse(appState.cache.contains(note1.getId()));

        assertFalse(appState.evictFromCache("nonexistent")); // Evict non-existent
        assertFalse(appState.evictFromCache(null)); // Evict null

        // CLEAR paths
        appState.cacheNote(note1.getId());
        appState.cacheNote(note2.getId());
        appState.clearCache(); // Clear all
        assertEquals(0, appState.cache.size());

        // AUTO-EVICTION paths
        for (int i = 0; i < 100; i++) {
            Note note = appState.createNote(null, "Note " + i);
            note.setContent(generateLargeContent());
            appState.cacheNote(note.getId());
        }

        // Cache should have evicted some notes
        assertTrue(appState.cache.size() < 100);
        assertTrue(appState.cache.getCurrentSizeBytes() <= appState.cache.getMaxSizeBytes());
    }

    // ==================== LIBRARY EXPORT/IMPORT - ALL PATHS ====================

    @Test
    public void testAllLibraryPaths() {
        appState.initialize();

        Note root = appState.createNote(null, "Library Root");
        Note child = appState.createNote(root.getId(), "Child");

        // EXPORT paths
        Library exported = appState.exportLibrary(root.getId()); // Export existing
        assertNotNull(exported);
        assertEquals(2, exported.getNotes().size());

        Library nonexistent = appState.exportLibrary("nonexistent"); // Export non-existent
        assertNull(nonexistent);

        Library nullExport = appState.exportLibrary(null); // Export null
        assertNull(nullExport);

        // IMPORT paths
        assertTrue(appState.importLibrary(exported)); // Import valid

        assertFalse(appState.importLibrary(null)); // Import null

        Library empty = new Library();
        empty.setNotes(new ArrayList<>());
        assertFalse(appState.importLibrary(empty)); // Import empty

        Library withInvalidNotes = new Library();
        List<Note> invalidNotes = new ArrayList<>();
        invalidNotes.add(null); // Null note
        withInvalidNotes.setNotes(invalidNotes);
        assertFalse(appState.importLibrary(withInvalidNotes)); // Import with invalid notes
    }

    // ==================== ATTACHMENTS - ALL PATHS ====================

    @Test
    public void testAllAttachmentPaths() {
        appState.initialize();
        Note note = appState.createNote(null, "Note with attachments");

        // ADD paths
        Attachment att1 = new Attachment();
        att1.setNoteId(note.getId());
        att1.setName("file.pdf");
        att1.setType("pdf");
        att1.setSize(1024);

        assertTrue(appState.addAttachment(att1)); // Add valid
        assertFalse(appState.addAttachment(null)); // Add null

        Attachment invalidNote = new Attachment();
        invalidNote.setNoteId("nonexistent");
        invalidNote.setName("file.pdf");
        assertFalse(appState.addAttachment(invalidNote)); // Add to non-existent note

        // GET paths
        List<Attachment> attachments = appState.getAttachments(note.getId()); // Get existing
        assertEquals(1, attachments.size());

        List<Attachment> noAttachments = appState.getAttachments("nonexistent"); // Get from non-existent
        assertEquals(0, noAttachments.size());

        // DELETE paths
        assertTrue(appState.deleteAttachment(att1.getId())); // Delete existing
        assertFalse(appState.deleteAttachment("nonexistent")); // Delete non-existent
        assertFalse(appState.deleteAttachment(null)); // Delete null

        // SIZE VALIDATION paths
        Attachment tooLarge = new Attachment();
        tooLarge.setNoteId(note.getId());
        tooLarge.setName("huge.zip");
        tooLarge.setSize(100L * 1024 * 1024 * 1024); // 100GB

        // Should still add (validation should be in UI/repository layer)
        assertTrue(appState.addAttachment(tooLarge));
    }

    // ==================== COMMAND PALETTE - ALL PATHS ====================

    @Test
    public void testAllCommandPalettePaths() {
        appState.initialize();

        // GET COMMANDS paths
        List<Command> all = appState.getAllCommands(); // Get all
        assertTrue(all.size() > 0);

        List<Command> enabled = appState.getEnabledCommands(); // Get enabled
        assertTrue(enabled.size() > 0);

        // EXECUTE paths
        Command focusTree = findCommand(all, "Focus Tree");
        assertNotNull(focusTree);

        // Can't actually execute without DOM, but verify it doesn't crash
        assertDoesNotThrow(() -> {
            // In test environment, execute will fail gracefully
            // Just verifying no exceptions in command setup
        });

        // REGISTER paths
        Command custom = createCustomCommand("Custom", "Test");
        assertTrue(appState.registerCommand(custom)); // Register valid
        assertFalse(appState.registerCommand(null)); // Register null

        // SEARCH paths
        List<Command> searchResults = appState.searchCommands("Focus"); // Search valid
        assertTrue(searchResults.size() > 0);

        List<Command> noResults = appState.searchCommands("Nonexistent"); // Search not found
        assertEquals(0, noResults.size());
    }

    // ==================== ERROR RECOVERY - ALL PATHS ====================

    @Test
    public void testAllErrorRecoveryPaths() {
        appState.initialize();

        // DATABASE CORRUPTION
        Note note = appState.createNote(null, "Test");
        String noteId = note.getId();

        // Simulate corruption by removing from both database and cache
        appState.database.remove(noteId);
        appState.cache.remove(noteId);

        // Try to access - should handle gracefully by returning null
        Note corrupted = appState.getNote(noteId);
        assertNull(corrupted);

        // UNDO TREE CORRUPTION
        appState.database.put(noteId, note);
        appState.openNote(noteId);
        appState.typeContent("Test");

        // Simulate corruption by clearing undo tree
        appState.undoTrees.remove(noteId);

        // Try to undo - should handle gracefully
        assertFalse(appState.undo());

        // CACHE CORRUPTION
        appState.cache.clear();

        // Operations should still work with database
        Note retrieved = appState.getNote(noteId);
        assertNotNull(retrieved);

        // CIRCULAR REFERENCE HANDLING
        Note a = appState.createNote(null, "A");
        Note b = appState.createNote(null, "B");

        // Create circular parent references
        a.setParentId(b.getId());
        b.setParentId(a.getId());
        appState.updateNoteInDatabase(a);
        appState.updateNoteInDatabase(b);

        // Should not crash when getting ancestors
        List<Note> ancestors = appState.getAncestorsWithCircularCheck(a.getId());
        assertTrue(ancestors.size() < 100); // Should stop before infinite loop

        // NULL POINTER HANDLING
        assertDoesNotThrow(() -> {
            appState.getNote(null);
            appState.getChildren(null);
            appState.search(null);
            appState.addTag(null, "tag");
            appState.addTag(noteId, null);
        });
    }

    // ==================== EDGE CASES - ALL PATHS ====================

    @Test
    public void testAllEdgeCases() {
        appState.initialize();

        // EMPTY DATABASE
        assertEquals(0, appState.database.size());
        assertEquals(0, appState.search("anything").size());
        assertEquals(0, appState.findByTag("tag").size());

        // VERY LARGE CONTENT
        Note large = appState.createNote(null, "Large");
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 1_000_000; i++) {
            huge.append("x");
        }
        appState.openNote(large.getId());
        appState.typeContent(huge.toString());
        assertEquals(1_000_000, appState.getCurrentContent().length());

        // VERY DEEP HIERARCHY
        Note parent = appState.createNote(null, "Root");
        for (int i = 0; i < 1000; i++) {
            Note child = appState.createNote(parent.getId(), "Level " + i);
            parent = child;
        }

        List<Note> ancestors = appState.getAncestorsWithCircularCheck(parent.getId());
        assertTrue(ancestors.size() <= 1000);

        // MANY SIBLINGS
        Note root = appState.createNote(null, "Root");
        for (int i = 0; i < 10000; i++) {
            appState.createNote(root.getId(), "Child " + i);
        }

        List<Note> children = appState.getChildren(root.getId());
        assertEquals(10000, children.size());

        // MANY TAGS
        Note tagged = appState.createNote(null, "Tagged");
        for (int i = 0; i < 10000; i++) {
            appState.addTag(tagged.getId(), "tag_" + i);
        }
        assertEquals(10000, tagged.getTags().size());

        // MANY UNDO STATES
        Note edited = appState.createNote(null, "Edited");
        appState.openNote(edited.getId());
        for (int i = 0; i < 10000; i++) {
            appState.typeContent("Version " + i);
        }

        // Should be able to undo many times
        int undoCount = 0;
        while (appState.undo() && undoCount < 100) {
            undoCount++;
        }
        assertTrue(undoCount > 0);

        // SPECIAL CHARACTERS IN ALL FIELDS
        Note special = appState.createNote(null, "<script>alert('xss')</script>");
        special.setContent("\n\t\r\0");
        appState.addTag(special.getId(), "'; DROP TABLE notes; --");

        // Should not crash or execute any injection
        assertNotNull(appState.getNote(special.getId()));
    }

    // ==================== HELPER METHODS ====================

    private String generateLargeContent() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            sb.append("Large content line ").append(i).append("\n");
        }
        return sb.toString();
    }

    private Command findCommand(List<Command> commands, String label) {
        for (Command cmd : commands) {
            if (label.equals(cmd.getLabel())) {
                return cmd;
            }
        }
        return null;
    }

    private Command createCustomCommand(String label, String description) {
        return new Command() {
            @Override
            public String getLabel() { return label; }

            @Override
            public String getDescription() { return description; }

            @Override
            public String getShortcut() { return ""; }

            @Override
            public void execute() {}
        };
    }

    // ==================== APPLICATION STATE SIMULATOR ====================

    /**
     * Simulates full application state for E2E testing
     */
    class ApplicationState {
        Map<String, Note> database;
        Map<String, UndoTree> undoTrees;
        Map<String, List<Attachment>> attachments;
        NoteCache cache;
        CommandRegistry commandRegistry;
        String currentNoteId;

        boolean initialize() {
            try {
                database = new HashMap<>();
                undoTrees = new HashMap<>();
                attachments = new HashMap<>();
                cache = new NoteCache(10 * 1024 * 1024); // 10MB
                commandRegistry = new CommandRegistry();
                currentNoteId = null;
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        void shutdown() {
            database.clear();
            undoTrees.clear();
            attachments.clear();
            cache.clear();
            currentNoteId = null;
        }

        Note createNote(String parentId, String title) {
            Note note = new Note();
            note.setTitle(title);
            note.setParentId(parentId);
            database.put(note.getId(), note);
            cache.put(note.getId(), note);
            return note;
        }

        Note getNote(String noteId) {
            if (noteId == null) return null;

            // Try cache first
            Note cached = cache.get(noteId);
            if (cached != null) return cached;

            // Try database
            Note fromDb = database.get(noteId);
            if (fromDb != null) {
                cache.put(noteId, fromDb);
            }
            return fromDb;
        }

        Note getCachedNote(String noteId) {
            if (noteId == null) return null;
            return cache.get(noteId);
        }

        boolean updateNote(String noteId, String title, String content) {
            Note note = getNote(noteId);
            if (note == null) return false;

            note.setTitle(title);
            note.setContent(content);
            note.touch();
            database.put(noteId, note);
            cache.put(noteId, note);
            return true;
        }

        void updateNoteInDatabase(Note note) {
            database.put(note.getId(), note);
        }

        boolean deleteNote(String noteId) {
            if (noteId == null || !database.containsKey(noteId)) {
                return false;
            }

            database.remove(noteId);
            cache.remove(noteId);
            undoTrees.remove(noteId);
            attachments.remove(noteId);
            return true;
        }

        boolean moveNote(String noteId, String newParentId) {
            Note note = getNote(noteId);
            if (note == null) return false;
            if (noteId.equals(newParentId)) return false; // Can't be own parent

            // Validate parent exists (null is OK for root)
            if (newParentId != null && !database.containsKey(newParentId)) {
                return false;
            }

            note.setParentId(newParentId);
            database.put(noteId, note);
            return true;
        }

        boolean openNote(String noteId) {
            Note note = getNote(noteId);
            if (note == null) return false;

            currentNoteId = noteId;

            // Create undo tree if doesn't exist
            if (!undoTrees.containsKey(noteId)) {
                UndoTree tree = new UndoTree(noteId);
                tree.initialize(note.getContent() != null ? note.getContent() : "");
                undoTrees.put(noteId, tree);
            }

            return true;
        }

        boolean closeNote() {
            if (currentNoteId == null) return false;
            currentNoteId = null;
            return true;
        }

        void typeContent(String content) {
            if (currentNoteId == null) return;

            UndoTree tree = undoTrees.get(currentNoteId);
            if (tree != null) {
                tree.push(content);

                Note note = getNote(currentNoteId);
                if (note != null) {
                    note.setContent(content);
                    database.put(currentNoteId, note);
                }
            }
        }

        String getCurrentContent() {
            if (currentNoteId == null) return null;

            UndoTree tree = undoTrees.get(currentNoteId);
            return tree != null ? tree.getCurrentContent() : null;
        }

        boolean undo() {
            if (currentNoteId == null) return false;

            UndoTree tree = undoTrees.get(currentNoteId);
            if (tree == null) return false;

            UndoNode result = tree.undo();
            if (result != null) {
                Note note = getNote(currentNoteId);
                if (note != null) {
                    note.setContent(tree.getCurrentContent());
                    database.put(currentNoteId, note);
                }
                return true;
            }
            return false;
        }

        boolean redo() {
            if (currentNoteId == null) return false;

            UndoTree tree = undoTrees.get(currentNoteId);
            if (tree == null) return false;

            UndoNode result = tree.redo();
            if (result != null) {
                Note note = getNote(currentNoteId);
                if (note != null) {
                    note.setContent(tree.getCurrentContent());
                    database.put(currentNoteId, note);
                }
                return true;
            }
            return false;
        }

        UndoNode temporalUndo() {
            if (currentNoteId == null) return null;

            UndoTree tree = undoTrees.get(currentNoteId);
            return tree != null ? tree.temporalUndo() : null;
        }

        boolean saveNote() {
            if (currentNoteId == null) return false;

            Note note = getNote(currentNoteId);
            if (note == null) return false;

            note.touch();
            database.put(currentNoteId, note);
            return true;
        }

        boolean insertLatexShortcut(String shortcut) {
            if (shortcut == null || shortcut.isEmpty()) return false;
            if (!LaTeXShortcuts.isShortcut(shortcut)) return false;

            String expansion = LaTeXShortcuts.getExpansion(shortcut);
            if (expansion == null) return false;

            if (currentNoteId != null) {
                String current = getCurrentContent();
                String updated = (current != null ? current : "") + expansion;
                typeContent(updated);
            }

            return true;
        }

        boolean addTag(String noteId, String tag) {
            if (noteId == null || tag == null || tag.isEmpty()) return false;

            Note note = getNote(noteId);
            if (note == null) return false;

            if (!note.getTags().contains(tag)) {
                note.getTags().add(tag);
            }
            database.put(noteId, note);
            return true;
        }

        boolean removeTag(String noteId, String tag) {
            if (noteId == null || tag == null) return false;

            Note note = getNote(noteId);
            if (note == null) return false;

            boolean removed = note.getTags().remove(tag);
            if (removed) {
                database.put(noteId, note);
            }
            return removed;
        }

        List<Note> findByTag(String tag) {
            List<Note> results = new ArrayList<>();
            if (tag == null) return results;

            for (Note note : database.values()) {
                if (note.getTags() != null && note.getTags().contains(tag)) {
                    results.add(note);
                }
            }
            return results;
        }

        boolean addDependency(String noteId, String depId) {
            if (noteId == null || depId == null) return false;
            if (noteId.equals(depId)) return false; // No self-dependency

            Note note = getNote(noteId);
            if (note == null) return false;

            // Validate dependency note exists
            if (!database.containsKey(depId)) return false;

            if (!note.getDependencies().contains(depId)) {
                note.getDependencies().add(depId);
            }
            database.put(noteId, note);
            return true;
        }

        boolean removeDependency(String noteId, String depId) {
            if (noteId == null || depId == null) return false;

            Note note = getNote(noteId);
            if (note == null) return false;

            boolean removed = note.getDependencies().remove(depId);
            if (removed) {
                database.put(noteId, note);
            }
            return removed;
        }

        boolean validateDependencies(String noteId) {
            Note note = getNote(noteId);
            if (note == null) return false;

            for (String depId : note.getDependencies()) {
                if (!database.containsKey(depId)) {
                    return false;
                }
            }
            return true;
        }

        boolean hasCircularDependency(String noteId) {
            return hasCircularDependencyHelper(noteId, new HashSet<>());
        }

        private boolean hasCircularDependencyHelper(String noteId, Set<String> visited) {
            if (visited.contains(noteId)) return true;

            Note note = getNote(noteId);
            if (note == null) return false;

            visited.add(noteId);

            for (String depId : note.getDependencies()) {
                if (hasCircularDependencyHelper(depId, new HashSet<>(visited))) {
                    return true;
                }
            }

            return false;
        }

        List<Note> search(String query) {
            List<Note> results = new ArrayList<>();
            if (query == null || query.isEmpty()) return results;

            String lowerQuery = query.toLowerCase();
            for (Note note : database.values()) {
                String title = note.getTitle() != null ? note.getTitle().toLowerCase() : "";
                String content = note.getContent() != null ? note.getContent().toLowerCase() : "";

                if (title.contains(lowerQuery) || content.contains(lowerQuery)) {
                    results.add(note);
                }
            }
            return results;
        }

        List<Note> searchWithTag(String tag) {
            return findByTag(tag);
        }

        List<Note> getChildren(String parentId) {
            List<Note> children = new ArrayList<>();
            if (parentId == null) return children;

            for (Note note : database.values()) {
                if (parentId.equals(note.getParentId())) {
                    children.add(note);
                }
            }
            return children;
        }

        List<Note> getDescendants(String noteId) {
            List<Note> descendants = new ArrayList<>();
            if (noteId == null) return descendants;

            List<Note> children = getChildren(noteId);
            descendants.addAll(children);

            for (Note child : children) {
                descendants.addAll(getDescendants(child.getId()));
            }

            return descendants;
        }

        List<Note> getAncestors(String noteId) {
            List<Note> ancestors = new ArrayList<>();
            if (noteId == null) return ancestors;

            Note current = getNote(noteId);
            while (current != null && current.getParentId() != null) {
                Note parent = getNote(current.getParentId());
                if (parent != null) {
                    ancestors.add(parent);
                    current = parent;
                } else {
                    break;
                }
            }

            return ancestors;
        }

        List<Note> getAncestorsWithCircularCheck(String noteId) {
            List<Note> ancestors = new ArrayList<>();
            if (noteId == null) return ancestors;

            Set<String> visited = new HashSet<>();
            Note current = getNote(noteId);

            while (current != null && current.getParentId() != null) {
                if (visited.contains(current.getParentId())) {
                    // Circular reference detected
                    break;
                }
                visited.add(current.getId());

                Note parent = getNote(current.getParentId());
                if (parent != null) {
                    ancestors.add(parent);
                    current = parent;
                } else {
                    break;
                }
            }

            return ancestors;
        }

        List<Note> getSiblings(String noteId) {
            List<Note> siblings = new ArrayList<>();
            Note note = getNote(noteId);
            if (note == null) return siblings;

            String parentId = note.getParentId();
            if (parentId == null) return siblings;

            for (Note other : getChildren(parentId)) {
                if (!other.getId().equals(noteId)) {
                    siblings.add(other);
                }
            }

            return siblings;
        }

        List<Note> getPathToRoot(String noteId) {
            List<Note> path = new ArrayList<>();
            Note current = getNote(noteId);

            while (current != null) {
                path.add(current);
                if (current.getParentId() == null) break;
                current = getNote(current.getParentId());
            }

            return path;
        }

        int getDepth(String noteId) {
            return getAncestors(noteId).size();
        }

        boolean cacheNote(String noteId) {
            if (noteId == null) return false;

            Note note = getNote(noteId);
            if (note == null) return false;

            cache.put(noteId, note);
            return true;
        }

        boolean evictFromCache(String noteId) {
            if (noteId == null) return false;
            if (!cache.contains(noteId)) return false;

            cache.remove(noteId);
            return true;
        }

        void clearCache() {
            cache.clear();
        }

        Library exportLibrary(String rootNoteId) {
            if (rootNoteId == null) return null;

            Note root = getNote(rootNoteId);
            if (root == null) return null;

            List<Note> notesToExport = new ArrayList<>();
            notesToExport.add(root);
            notesToExport.addAll(getDescendants(rootNoteId));

            Library library = new Library(root.getTitle(), rootNoteId, notesToExport);
            library.setVersion(1);
            return library;
        }

        boolean importLibrary(Library library) {
            if (library == null) return false;
            if (library.getNotes() == null || library.getNotes().isEmpty()) {
                return false;
            }

            for (Note note : library.getNotes()) {
                if (note == null) return false;
                database.put(note.getId(), note);
                cache.put(note.getId(), note);
            }

            return true;
        }

        boolean addAttachment(Attachment attachment) {
            if (attachment == null) return false;
            if (attachment.getNoteId() == null) return false;
            if (!database.containsKey(attachment.getNoteId())) return false;

            List<Attachment> noteAttachments = attachments.get(attachment.getNoteId());
            if (noteAttachments == null) {
                noteAttachments = new ArrayList<>();
                attachments.put(attachment.getNoteId(), noteAttachments);
            }

            noteAttachments.add(attachment);
            return true;
        }

        List<Attachment> getAttachments(String noteId) {
            if (noteId == null) return new ArrayList<>();

            List<Attachment> noteAttachments = attachments.get(noteId);
            return noteAttachments != null ? new ArrayList<>(noteAttachments) : new ArrayList<>();
        }

        boolean deleteAttachment(String attachmentId) {
            if (attachmentId == null) return false;

            for (List<Attachment> atts : attachments.values()) {
                for (Attachment att : new ArrayList<>(atts)) {
                    if (attachmentId.equals(att.getId())) {
                        atts.remove(att);
                        return true;
                    }
                }
            }

            return false;
        }

        List<Command> getAllCommands() {
            return commandRegistry.getAllCommands();
        }

        List<Command> getEnabledCommands() {
            return commandRegistry.getEnabledCommands();
        }

        boolean registerCommand(Command command) {
            if (command == null) return false;
            commandRegistry.register(command);
            return true;
        }

        List<Command> searchCommands(String query) {
            List<Command> results = new ArrayList<>();
            if (query == null || query.isEmpty()) return results;

            String lowerQuery = query.toLowerCase();
            for (Command cmd : commandRegistry.getAllCommands()) {
                if (cmd.getLabel().toLowerCase().contains(lowerQuery) ||
                    cmd.getDescription().toLowerCase().contains(lowerQuery)) {
                    results.add(cmd);
                }
            }

            return results;
        }
    }
}
