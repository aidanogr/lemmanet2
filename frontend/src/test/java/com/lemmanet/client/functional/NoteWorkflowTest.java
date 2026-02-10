package com.lemmanet.client.functional;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.NoteCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * Functional tests for complete note workflows
 */
public class NoteWorkflowTest {

    private Map<String, Note> mockDatabase;
    private NoteCache cache;

    @BeforeEach
    public void setUp() {
        mockDatabase = new HashMap<>();
        cache = new NoteCache(50 * 1024); // 50KB cache
    }

    @Test
    public void testCreateAndSaveNote() {
        // Create a new note
        Note note = new Note();
        note.setTitle("My First Note");
        note.setContent("This is the content of my first note.");

        // Verify note has required fields
        assertNotNull(note.getId(), "Note should have an ID");
        assertNotNull(note.getTitle(), "Note should have a title");
        assertNotNull(note.getContent(), "Note should have content");
        assertTrue(note.getCreated() > 0, "Note should have creation timestamp");
        assertTrue(note.getUpdated() > 0, "Note should have update timestamp");

        // Save to database
        mockDatabase.put(note.getId(), note);

        // Verify it was saved
        assertTrue(mockDatabase.containsKey(note.getId()));
        assertEquals(1, mockDatabase.size());
    }

    @Test
    public void testCreateNoteWithInvalidTitle() {
        Note note = new Note();

        // Test null title
        note.setTitle(null);
        assertNull(note.getTitle());

        // Test empty title
        note.setTitle("");
        assertEquals("", note.getTitle());

        // Test whitespace-only title
        note.setTitle("   ");
        assertEquals("   ", note.getTitle());
    }

    @Test
    public void testEditAndUpdateNote() {
        // Create note
        Note note = new Note();
        note.setTitle("Original Title");
        note.setContent("Original content");
        mockDatabase.put(note.getId(), note);

        double originalUpdateTime = note.getUpdated();

        // Simulate delay
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            // ignore
        }

        // Edit note
        note.setTitle("Updated Title");
        note.setContent("Updated content");
        note.touch(); // Update timestamp

        // Verify changes
        assertEquals("Updated Title", note.getTitle());
        assertEquals("Updated content", note.getContent());
        assertTrue(note.getUpdated() > originalUpdateTime, "Update timestamp should increase");

        // Save changes
        mockDatabase.put(note.getId(), note);

        // Verify persistence
        Note retrieved = mockDatabase.get(note.getId());
        assertEquals("Updated Title", retrieved.getTitle());
        assertEquals("Updated content", retrieved.getContent());
    }

    @Test
    public void testDeleteNote() {
        // Create and save note
        Note note = new Note();
        note.setTitle("Note to Delete");
        mockDatabase.put(note.getId(), note);

        assertEquals(1, mockDatabase.size());

        // Delete note
        mockDatabase.remove(note.getId());

        // Verify deletion
        assertEquals(0, mockDatabase.size());
        assertFalse(mockDatabase.containsKey(note.getId()));
    }

    @Test
    public void testCreateNoteHierarchy() {
        // Create root note
        Note root = new Note();
        root.setTitle("Root Note");
        mockDatabase.put(root.getId(), root);

        // Create child notes
        Note child1 = new Note();
        child1.setTitle("Child 1");
        child1.setParentId(root.getId());
        mockDatabase.put(child1.getId(), child1);

        Note child2 = new Note();
        child2.setTitle("Child 2");
        child2.setParentId(root.getId());
        mockDatabase.put(child2.getId(), child2);

        // Create grandchild
        Note grandchild = new Note();
        grandchild.setTitle("Grandchild");
        grandchild.setParentId(child1.getId());
        mockDatabase.put(grandchild.getId(), grandchild);

        // Verify hierarchy
        assertEquals(4, mockDatabase.size());
        assertNull(root.getParentId());
        assertEquals(root.getId(), child1.getParentId());
        assertEquals(root.getId(), child2.getParentId());
        assertEquals(child1.getId(), grandchild.getParentId());

        // Verify we can find children
        List<Note> rootChildren = findChildren(root.getId());
        assertEquals(2, rootChildren.size());

        List<Note> child1Children = findChildren(child1.getId());
        assertEquals(1, child1Children.size());
    }

    @Test
    public void testMoveNoteToDifferentParent() {
        // Create hierarchy
        Note parent1 = new Note();
        parent1.setTitle("Parent 1");
        mockDatabase.put(parent1.getId(), parent1);

        Note parent2 = new Note();
        parent2.setTitle("Parent 2");
        mockDatabase.put(parent2.getId(), parent2);

        Note child = new Note();
        child.setTitle("Child");
        child.setParentId(parent1.getId());
        mockDatabase.put(child.getId(), child);

        // Verify initial state
        assertEquals(parent1.getId(), child.getParentId());
        assertEquals(1, findChildren(parent1.getId()).size());
        assertEquals(0, findChildren(parent2.getId()).size());

        // Move child to parent2
        child.setParentId(parent2.getId());
        mockDatabase.put(child.getId(), child);

        // Verify move
        assertEquals(parent2.getId(), child.getParentId());
        assertEquals(0, findChildren(parent1.getId()).size());
        assertEquals(1, findChildren(parent2.getId()).size());
    }

    @Test
    public void testDeleteNoteWithChildren() {
        // Create hierarchy
        Note parent = new Note();
        parent.setTitle("Parent");
        mockDatabase.put(parent.getId(), parent);

        Note child = new Note();
        child.setTitle("Child");
        child.setParentId(parent.getId());
        mockDatabase.put(child.getId(), child);

        assertEquals(2, mockDatabase.size());

        // Delete parent (orphaning child)
        mockDatabase.remove(parent.getId());

        // Child should still exist but be orphaned
        assertEquals(1, mockDatabase.size());
        assertTrue(mockDatabase.containsKey(child.getId()));

        // Child's parent ID still points to deleted parent
        Note orphan = mockDatabase.get(child.getId());
        assertEquals(parent.getId(), orphan.getParentId());

        // In a real app, we'd need to handle orphaned notes
        Note orphanedParent = mockDatabase.get(orphan.getParentId());
        assertNull(orphanedParent, "Parent should not exist");
    }

    @Test
    public void testCacheIntegrationWithNotes() {
        // Create notes
        Note note1 = new Note();
        note1.setTitle("Cached Note 1");
        note1.setContent("Content 1");

        Note note2 = new Note();
        note2.setTitle("Cached Note 2");
        note2.setContent("Content 2");

        // Save to database
        mockDatabase.put(note1.getId(), note1);
        mockDatabase.put(note2.getId(), note2);

        // Cache the notes
        cache.put(note1.getId(), note1);
        cache.put(note2.getId(), note2);

        // Verify cache
        assertEquals(2, cache.size());
        assertNotNull(cache.get(note1.getId()));
        assertNotNull(cache.get(note2.getId()));

        // Update note1 - both database and cache have same reference in Java
        note1.setTitle("Updated Title");
        mockDatabase.put(note1.getId(), note1);

        // Cache has same reference (Java objects are passed by reference)
        Note cachedNote = cache.get(note1.getId());
        assertEquals("Updated Title", cachedNote.getTitle(),
            "Cache has same reference as database in Java");

        // To have separate versions, would need deep cloning
        // This test verifies current behavior
    }

    @Test
    public void testTagWorkflow() {
        Note note = new Note();
        note.setTitle("Tagged Note");

        // Start with no tags
        assertTrue(note.getTags().isEmpty());

        // Add tags
        List<String> tags = new ArrayList<>();
        tags.add("important");
        tags.add("work");
        note.setTags(tags);

        // Verify tags
        assertEquals(2, note.getTags().size());
        assertTrue(note.getTags().contains("important"));
        assertTrue(note.getTags().contains("work"));

        // Add another tag
        note.getTags().add("urgent");
        assertEquals(3, note.getTags().size());

        // Remove a tag
        note.getTags().remove("work");
        assertEquals(2, note.getTags().size());
        assertFalse(note.getTags().contains("work"));
    }

    @Test
    public void testDependencyWorkflow() {
        // Create notes
        Note note1 = new Note();
        note1.setTitle("Note 1");
        mockDatabase.put(note1.getId(), note1);

        Note note2 = new Note();
        note2.setTitle("Note 2");
        mockDatabase.put(note2.getId(), note2);

        Note note3 = new Note();
        note3.setTitle("Note 3");
        note3.setParentId(null);

        // Note 3 depends on Note 1 and Note 2
        List<String> deps = new ArrayList<>();
        deps.add(note1.getId());
        deps.add(note2.getId());
        note3.setDependencies(deps);
        mockDatabase.put(note3.getId(), note3);

        // Verify dependencies
        assertEquals(2, note3.getDependencies().size());

        // Check if all dependencies exist
        boolean allDepsExist = true;
        for (String depId : note3.getDependencies()) {
            if (!mockDatabase.containsKey(depId)) {
                allDepsExist = false;
                break;
            }
        }
        assertTrue(allDepsExist, "All dependencies should exist");

        // Delete a dependency
        mockDatabase.remove(note1.getId());

        // Note 3 still references deleted note
        assertEquals(2, note3.getDependencies().size());

        // But the dependency no longer exists
        assertFalse(mockDatabase.containsKey(note1.getId()));
    }

    @Test
    public void testBulkOperations() {
        // Create 100 notes
        List<Note> notes = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            Note note = new Note();
            note.setTitle("Note " + i);
            note.setContent("Content for note " + i);
            notes.add(note);
            mockDatabase.put(note.getId(), note);
        }

        assertEquals(100, mockDatabase.size());

        // Cache first 50
        for (int i = 0; i < 50; i++) {
            cache.put(notes.get(i).getId(), notes.get(i));
        }

        // Cache size depends on actual note content size
        // With small notes, all 50 might fit in 50KB cache
        assertTrue(cache.size() <= 50, "Cache should have at most 50 notes");
        assertTrue(cache.getCurrentSizeBytes() <= cache.getMaxSizeBytes(),
            "Cache should not exceed size limit");

        // Delete all notes with even indices
        for (int i = 0; i < 100; i += 2) {
            mockDatabase.remove(notes.get(i).getId());
        }

        assertEquals(50, mockDatabase.size());

        // Verify odd-indexed notes still exist
        for (int i = 1; i < 100; i += 2) {
            assertTrue(mockDatabase.containsKey(notes.get(i).getId()));
        }
    }

    @Test
    public void testConcurrentModification() {
        Note note = new Note();
        note.setTitle("Original");
        mockDatabase.put(note.getId(), note);

        // Simulate two "users" modifying the same note
        Note user1Copy = mockDatabase.get(note.getId());
        Note user2Copy = mockDatabase.get(note.getId());

        // User 1 modifies
        user1Copy.setTitle("User 1 Change");
        user1Copy.setContent("User 1 content");
        mockDatabase.put(user1Copy.getId(), user1Copy);

        // User 2 modifies (overwrites user 1's changes)
        user2Copy.setTitle("User 2 Change");
        user2Copy.setContent("User 2 content");
        mockDatabase.put(user2Copy.getId(), user2Copy);

        // Last write wins
        Note final_note = mockDatabase.get(note.getId());
        assertEquals("User 2 Change", final_note.getTitle());
        assertEquals("User 2 content", final_note.getContent());

        // In real app, need conflict resolution
    }

    @Test
    public void testEmptyDatabaseOperations() {
        // Try to get non-existent note
        assertNull(mockDatabase.get("nonexistent"));

        // Try to delete non-existent note
        mockDatabase.remove("nonexistent");
        assertEquals(0, mockDatabase.size());

        // Find children of non-existent parent
        List<Note> children = findChildren("nonexistent");
        assertEquals(0, children.size());
    }

    // Helper methods
    private List<Note> findChildren(String parentId) {
        List<Note> children = new ArrayList<>();
        for (Note note : mockDatabase.values()) {
            if (parentId.equals(note.getParentId())) {
                children.add(note);
            }
        }
        return children;
    }
}
