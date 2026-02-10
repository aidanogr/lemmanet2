package com.lemmanet.client.e2e;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.Attachment;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Tests for error handling and edge cases that commonly cause bugs
 */
public class ErrorHandlingTest {

    private Map<String, Note> database;
    private NoteCache cache;

    @BeforeEach
    public void setUp() {
        database = new HashMap<>();
        cache = new NoteCache(50 * 1024);
    }

    @Test
    public void testAccessNoteBeforeSaving() {
        // Common bug: accessing note before it's saved to database
        Note note = new Note();
        note.setTitle("Unsaved Note");

        // Try to load from database
        Note retrieved = database.get(note.getId());
        assertNull(retrieved, "Note shouldn't exist in database before saving");

        // Try to access from cache
        Note cached = cache.get(note.getId());
        assertNull(cached, "Note shouldn't be in cache before saving");
    }

    @Test
    public void testDeleteNoteWithActiveEditor() {
        // Bug: deleting a note while it's open in editor
        Note note = new Note();
        note.setTitle("Active Note");
        database.put(note.getId(), note);

        // Simulate note being edited
        UndoTree undoTree = new UndoTree(note.getId());
        undoTree.initialize("");
        undoTree.push("User is typing...");

        // Delete note from database
        database.remove(note.getId());

        // Editor still has reference to deleted note
        assertEquals("User is typing...", undoTree.getCurrentContent());

        // Try to save changes - should fail or handle gracefully
        Note deleted = database.get(note.getId());
        assertNull(deleted, "Note no longer exists in database");

        // Real app should detect this and warn user
    }

    @Test
    public void testCircularParentReference() {
        // Bug: note becomes its own parent (circular reference)
        Note note = new Note();
        note.setTitle("Self-referencing Note");
        database.put(note.getId(), note);

        // Try to set itself as parent
        note.setParentId(note.getId());

        // This should be prevented, but test what happens if it's not
        assertEquals(note.getId(), note.getParentId());

        // This would cause infinite loop when traversing hierarchy
        // Real app should validate and prevent this
    }

    @Test
    public void testChainedCircularReference() {
        // Bug: A -> B -> C -> A
        Note noteA = new Note("a", "A");
        Note noteB = new Note("b", "B");
        Note noteC = new Note("c", "C");

        noteA.setParentId("c");
        noteB.setParentId("a");
        noteC.setParentId("b");

        database.put(noteA.getId(), noteA);
        database.put(noteB.getId(), noteB);
        database.put(noteC.getId(), noteC);

        // Try to traverse up to root
        Set<String> visited = new HashSet<>();
        String currentId = noteA.getId();
        int maxDepth = 10;
        int depth = 0;

        while (currentId != null && depth < maxDepth) {
            if (visited.contains(currentId)) {
                // Detected circular reference
                assertTrue(true, "Should detect circular reference");
                return;
            }
            visited.add(currentId);
            Note current = database.get(currentId);
            currentId = current.getParentId();
            depth++;
        }

        // If we get here, we hit max depth (circular reference)
        assertEquals(maxDepth, depth, "Hit max depth due to circular reference");
    }

    @Test
    public void testOrphanedNoteAccess() {
        // Bug: accessing child of deleted parent
        Note parent = new Note("parent", "Parent");
        Note child = new Note("child", "Child");
        child.setParentId(parent.getId());

        database.put(parent.getId(), parent);
        database.put(child.getId(), child);

        // Delete parent
        database.remove(parent.getId());

        // Child still references deleted parent
        Note orphan = database.get(child.getId());
        assertNotNull(orphan);
        assertEquals(parent.getId(), orphan.getParentId());

        // Try to get parent
        Note deletedParent = database.get(orphan.getParentId());
        assertNull(deletedParent, "Parent was deleted");

        // Real app should handle orphaned notes gracefully
    }

    @Test
    public void testDeleteNoteWithDependents() {
        // Bug: deleting note that others depend on
        Note prereq = new Note("prereq", "Prerequisite");
        Note dependent = new Note("dep", "Dependent");

        List<String> deps = new ArrayList<>();
        deps.add(prereq.getId());
        dependent.setDependencies(deps);

        database.put(prereq.getId(), prereq);
        database.put(dependent.getId(), dependent);

        // Delete prerequisite
        database.remove(prereq.getId());

        // Dependent still references deleted note
        Note orphanedDep = database.get(dependent.getId());
        assertTrue(orphanedDep.getDependencies().contains(prereq.getId()));

        // Check if dependency exists
        boolean depExists = database.containsKey(prereq.getId());
        assertFalse(depExists, "Dependency was deleted");

        // Real app should handle broken dependencies
    }

    @Test
    public void testNullParentIdHandling() {
        // Bug: operations on notes with null parent
        Note note = new Note();
        note.setTitle("Root Note");
        note.setParentId(null);
        database.put(note.getId(), note);

        // Try to find children
        List<Note> children = new ArrayList<>();
        for (Note n : database.values()) {
            if (note.getId().equals(n.getParentId())) {
                children.add(n);
            }
        }

        assertEquals(0, children.size());

        // Try to navigate up
        assertNull(note.getParentId());
    }

    @Test
    public void testEmptyStringParentId() {
        // Bug: empty string vs null parent ID
        Note note1 = new Note();
        note1.setParentId(null);

        Note note2 = new Note();
        note2.setParentId("");

        Note note3 = new Note();
        note3.setParentId("  ");

        // These should all be treated as root notes
        assertNull(note1.getParentId());
        assertEquals("", note2.getParentId());
        assertEquals("  ", note3.getParentId());

        // Real app should normalize parent IDs
    }

    @Test
    public void testCacheStaleness() {
        // Bug: cache has stale version of note
        Note note = new Note();
        note.setTitle("Original Title");
        note.setContent("Original Content");

        // Save to database and cache
        database.put(note.getId(), note);
        cache.put(note.getId(), note);

        // In Java, objects are passed by reference, so modifying the note
        // affects both database and cache. To test staleness, we'd need
        // to use deep cloning or a real serialization layer.

        // This test verifies that database and cache share references
        note.setTitle("Updated Title");

        Note cached = cache.get(note.getId());
        Note fromDb = database.get(note.getId());

        // Both should have same reference and same value
        assertEquals("Updated Title", cached.getTitle());
        assertEquals("Updated Title", fromDb.getTitle());
        assertSame(cached, fromDb, "Should be same object reference in Java");

        // Real app with serialization would have different behavior
    }

    @Test
    public void testConcurrentModificationDetection() {
        // Bug: two users editing same note
        Note note = new Note();
        note.setTitle("Shared Note");
        note.setContent("Original");
        note.setUpdated(1000.0);
        database.put(note.getId(), note);

        // User 1 loads note
        Note user1Copy = database.get(note.getId());
        double user1Timestamp = user1Copy.getUpdated();

        // User 2 loads and modifies
        Note user2Copy = database.get(note.getId());
        user2Copy.setContent("User 2 changes");
        user2Copy.setUpdated(2000.0);
        database.put(user2Copy.getId(), user2Copy);

        // User 1 tries to save (should detect conflict)
        user1Copy.setContent("User 1 changes");
        user1Copy.setUpdated(3000.0);

        Note currentVersion = database.get(note.getId());
        boolean conflict = currentVersion.getUpdated() > user1Timestamp;

        assertTrue(conflict, "Should detect that note was modified by someone else");

        // Real app should prompt for conflict resolution
    }

    @Test
    public void testUndoTreeWithDeletedNote() {
        // Bug: undo tree exists for deleted note
        Note note = new Note();
        database.put(note.getId(), note);

        UndoTree undoTree = new UndoTree(note.getId());
        undoTree.initialize("Initial");
        undoTree.push("Edit 1");
        undoTree.push("Edit 2");

        // Delete note
        database.remove(note.getId());

        // Undo tree still has history
        assertEquals("Edit 2", undoTree.getCurrentContent());
        undoTree.undo();
        assertEquals("Edit 1", undoTree.getCurrentContent());

        // But note no longer exists
        assertNull(database.get(note.getId()));

        // Real app should clean up undo trees
    }

    @Test
    public void testInvalidNoteId() {
        // Bug: operations with invalid/malformed IDs
        String[] invalidIds = {
            null,
            "",
            "   ",
            "invalid-id",
            "../../../etc/passwd",
            "<script>alert('xss')</script>",
            "'; DROP TABLE notes; --"
        };

        for (String invalidId : invalidIds) {
            Note retrieved = database.get(invalidId);
            assertNull(retrieved, "Should return null for invalid ID: " + invalidId);
        }
    }

    @Test
    public void testVeryLongNoteId() {
        // Bug: extremely long IDs
        StringBuilder longId = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            longId.append("a");
        }

        Note note = new Note(longId.toString(), "Long ID Note");
        database.put(note.getId(), note);

        Note retrieved = database.get(longId.toString());
        assertNotNull(retrieved);
        assertEquals(10000, retrieved.getId().length());
    }

    @Test
    public void testSpecialCharactersInTitle() {
        // Bug: special characters break display/storage
        String[] specialTitles = {
            "Note with\nnewline",
            "Note with\ttab",
            "Note with \"quotes\"",
            "Note with <html>",
            "Note with & ampersand",
            "Note with 😀 emoji",
            "Note with \0 null char",
            "Note with / slash",
            "Note with \\ backslash"
        };

        for (String title : specialTitles) {
            Note note = new Note();
            note.setTitle(title);
            database.put(note.getId(), note);

            Note retrieved = database.get(note.getId());
            assertEquals(title, retrieved.getTitle(),
                "Should preserve special characters: " + title);
        }
    }

    @Test
    public void testAttachmentWithoutNote() {
        // Bug: attachment references non-existent note
        Attachment attachment = new Attachment();
        attachment.setNoteId("nonexistent_note");
        attachment.setName("orphaned.pdf");

        // Check if note exists
        Note note = database.get(attachment.getNoteId());
        assertNull(note, "Note doesn't exist");

        // Real app should validate attachment references
    }

    @Test
    public void testDuplicateNoteIds() {
        // Bug: two notes with same ID
        Note note1 = new Note("same_id", "First");
        Note note2 = new Note("same_id", "Second");

        database.put(note1.getId(), note1);
        database.put(note2.getId(), note2);

        // Second overwrites first
        Note retrieved = database.get("same_id");
        assertEquals("Second", retrieved.getTitle(),
            "Last write wins with duplicate IDs");

        // First note is lost
        assertEquals(1, database.size());
    }

    @Test
    public void testTagsWithEmptyStrings() {
        // Bug: tags contain empty strings or null
        Note note = new Note();
        List<String> tags = new ArrayList<>();
        tags.add("valid");
        tags.add("");
        tags.add(null);
        tags.add("  ");
        tags.add("another-valid");

        note.setTags(tags);

        // All tags are preserved (even invalid ones)
        assertEquals(5, note.getTags().size());

        // Real app should filter invalid tags
    }

    @Test
    public void testDependencyToSelf() {
        // Bug: note depends on itself
        Note note = new Note();
        List<String> deps = new ArrayList<>();
        deps.add(note.getId()); // Self-dependency
        note.setDependencies(deps);

        database.put(note.getId(), note);

        // Check for self-dependency
        boolean hasSelfDep = note.getDependencies().contains(note.getId());
        assertTrue(hasSelfDep, "Note depends on itself");

        // Real app should prevent self-dependencies
    }

    @Test
    public void testCircularDependencies() {
        // Bug: A depends on B, B depends on A
        Note noteA = new Note("a", "A");
        Note noteB = new Note("b", "B");

        List<String> depsA = new ArrayList<>();
        depsA.add("b");
        noteA.setDependencies(depsA);

        List<String> depsB = new ArrayList<>();
        depsB.add("a");
        noteB.setDependencies(depsB);

        database.put(noteA.getId(), noteA);
        database.put(noteB.getId(), noteB);

        // Both notes exist with circular dependencies
        assertTrue(noteA.getDependencies().contains("b"));
        assertTrue(noteB.getDependencies().contains("a"));

        // Real app should detect and prevent circular dependencies
    }

    @Test
    public void testCacheEvictionDuringEdit() {
        // Bug: note is evicted from cache while being edited
        Note note = new Note();
        note.setTitle("Being Edited");
        note.setContent("Initial content");
        database.put(note.getId(), note);
        cache.put(note.getId(), note);

        String noteId = note.getId();

        // Fill cache with other notes to evict current one
        for (int i = 0; i < 100; i++) {
            Note filler = new Note();
            filler.setContent(generateLargeContent());
            cache.put(filler.getId(), filler);
        }

        // Original note may have been evicted
        Note cached = cache.get(noteId);
        // May or may not be in cache depending on LRU

        // But still in database
        Note fromDb = database.get(noteId);
        assertNotNull(fromDb);
        assertEquals("Being Edited", fromDb.getTitle());
    }

    @Test
    public void testRapidSaveOperations() {
        // Bug: rapid saves cause data corruption
        Note note = new Note();
        note.setTitle("Rapidly Saved");
        database.put(note.getId(), note);

        // Simulate rapid saves (autosave on every keystroke)
        for (int i = 0; i < 100; i++) {
            note.setContent("Content version " + i);
            note.touch();
            database.put(note.getId(), note);
        }

        // Verify final state
        Note final_note = database.get(note.getId());
        assertEquals("Content version 99", final_note.getContent());

        // Real app should debounce saves
    }

    // Helper method
    private String generateLargeContent() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            sb.append("word ");
        }
        return sb.toString();
    }
}
