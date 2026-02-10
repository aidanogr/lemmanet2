package com.lemmanet.client.integration;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.NoteCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Integration tests for note hierarchies and relationships
 */
public class NoteHierarchyTest {

    private Map<String, Note> noteStorage;
    private NoteCache cache;

    @BeforeEach
    public void setUp() {
        noteStorage = new HashMap<>();
        cache = new NoteCache(100 * 1024); // 100KB cache
    }

    @Test
    public void testSimpleParentChildRelationship() {
        Note parent = createNote("parent", "Parent Note", null);
        Note child = createNote("child", "Child Note", "parent");

        noteStorage.put(parent.getId(), parent);
        noteStorage.put(child.getId(), child);

        assertEquals(parent.getId(), child.getParentId());
        assertNull(parent.getParentId());
    }

    @Test
    public void testMultiLevelHierarchy() {
        // Root -> Level1 -> Level2 -> Level3
        Note root = createNote("root", "Root", null);
        Note level1 = createNote("level1", "Level 1", "root");
        Note level2 = createNote("level2", "Level 2", "level1");
        Note level3 = createNote("level3", "Level 3", "level2");

        assertEquals("root", level1.getParentId());
        assertEquals("level1", level2.getParentId());
        assertEquals("level2", level3.getParentId());
    }

    @Test
    public void testSiblingsWithSameParent() {
        Note parent = createNote("parent", "Parent", null);
        Note child1 = createNote("child1", "Child 1", "parent");
        Note child2 = createNote("child2", "Child 2", "parent");
        Note child3 = createNote("child3", "Child 3", "parent");

        assertEquals(parent.getId(), child1.getParentId());
        assertEquals(parent.getId(), child2.getParentId());
        assertEquals(parent.getId(), child3.getParentId());
    }

    @Test
    public void testFindAllChildren() {
        Note parent = createNote("parent", "Parent", null);
        Note child1 = createNote("child1", "Child 1", "parent");
        Note child2 = createNote("child2", "Child 2", "parent");
        Note child3 = createNote("child3", "Child 3", "parent");

        noteStorage.put(parent.getId(), parent);
        noteStorage.put(child1.getId(), child1);
        noteStorage.put(child2.getId(), child2);
        noteStorage.put(child3.getId(), child3);

        List<Note> children = findChildren(parent.getId());
        assertEquals(3, children.size());
    }

    @Test
    public void testFindAllDescendants() {
        // Build tree: root -> child1, child2
        //             child1 -> grandchild1, grandchild2
        Note root = createNote("root", "Root", null);
        Note child1 = createNote("child1", "Child 1", "root");
        Note child2 = createNote("child2", "Child 2", "root");
        Note grandchild1 = createNote("gc1", "Grandchild 1", "child1");
        Note grandchild2 = createNote("gc2", "Grandchild 2", "child1");

        noteStorage.put(root.getId(), root);
        noteStorage.put(child1.getId(), child1);
        noteStorage.put(child2.getId(), child2);
        noteStorage.put(grandchild1.getId(), grandchild1);
        noteStorage.put(grandchild2.getId(), grandchild2);

        List<Note> descendants = findDescendants(root.getId());
        assertEquals(4, descendants.size()); // 2 children + 2 grandchildren
    }

    @Test
    public void testGetAncestors() {
        Note root = createNote("root", "Root", null);
        Note level1 = createNote("level1", "Level 1", "root");
        Note level2 = createNote("level2", "Level 2", "level1");
        Note level3 = createNote("level3", "Level 3", "level2");

        noteStorage.put(root.getId(), root);
        noteStorage.put(level1.getId(), level1);
        noteStorage.put(level2.getId(), level2);
        noteStorage.put(level3.getId(), level3);

        List<Note> ancestors = getAncestors(level3.getId());
        assertEquals(3, ancestors.size()); // level2, level1, root
    }

    @Test
    public void testNoteDependencies() {
        Note note1 = createNote("note1", "Note 1", null);
        Note note2 = createNote("note2", "Note 2", null);
        Note note3 = createNote("note3", "Note 3", null);

        // note3 depends on note1 and note2
        List<String> deps = new ArrayList<>();
        deps.add(note1.getId());
        deps.add(note2.getId());
        note3.setDependencies(deps);

        assertEquals(2, note3.getDependencies().size());
        assertTrue(note3.getDependencies().contains(note1.getId()));
        assertTrue(note3.getDependencies().contains(note2.getId()));
    }

    @Test
    public void testCachingHierarchy() {
        Note root = createNote("root", "Root", null);
        Note child1 = createNote("child1", "Child 1", "root");
        Note child2 = createNote("child2", "Child 2", "root");

        cache.put(root.getId(), root);
        cache.put(child1.getId(), child1);
        cache.put(child2.getId(), child2);

        assertEquals(3, cache.size());

        // Access root to make it MRU
        Note retrievedRoot = cache.get(root.getId());
        assertNotNull(retrievedRoot);
        assertEquals("Root", retrievedRoot.getTitle());
    }

    @Test
    public void testOrphanedNote() {
        Note orphan = createNote("orphan", "Orphaned Note", "nonexistent_parent");

        assertNotNull(orphan.getParentId());
        assertEquals("nonexistent_parent", orphan.getParentId());

        // In real implementation, this should be handled
        Note parent = noteStorage.get(orphan.getParentId());
        assertNull(parent); // Parent doesn't exist
    }

    @Test
    public void testReparentingNote() {
        Note oldParent = createNote("old_parent", "Old Parent", null);
        Note newParent = createNote("new_parent", "New Parent", null);
        Note child = createNote("child", "Child", "old_parent");

        assertEquals("old_parent", child.getParentId());

        // Reparent
        child.setParentId("new_parent");
        assertEquals("new_parent", child.getParentId());
    }

    @Test
    public void testNoteWithTags() {
        Note note = createNote("note1", "Tagged Note", null);

        List<String> tags = new ArrayList<>();
        tags.add("important");
        tags.add("math");
        tags.add("theorem");
        note.setTags(tags);

        assertEquals(3, note.getTags().size());
        assertTrue(note.getTags().contains("important"));
        assertTrue(note.getTags().contains("math"));
        assertTrue(note.getTags().contains("theorem"));
    }

    @Test
    public void testComplexTreeStructure() {
        // Build a complex tree with multiple branches
        Note root = createNote("root", "Root", null);

        // First branch
        Note branch1 = createNote("branch1", "Branch 1", "root");
        Note leaf1a = createNote("leaf1a", "Leaf 1A", "branch1");
        Note leaf1b = createNote("leaf1b", "Leaf 1B", "branch1");

        // Second branch
        Note branch2 = createNote("branch2", "Branch 2", "root");
        Note subbranch2a = createNote("sub2a", "Subbranch 2A", "branch2");
        Note leaf2a = createNote("leaf2a", "Leaf 2A", "sub2a");

        noteStorage.put(root.getId(), root);
        noteStorage.put(branch1.getId(), branch1);
        noteStorage.put(leaf1a.getId(), leaf1a);
        noteStorage.put(leaf1b.getId(), leaf1b);
        noteStorage.put(branch2.getId(), branch2);
        noteStorage.put(subbranch2a.getId(), subbranch2a);
        noteStorage.put(leaf2a.getId(), leaf2a);

        // Verify structure
        assertEquals(7, noteStorage.size());

        List<Note> rootChildren = findChildren(root.getId());
        assertEquals(2, rootChildren.size());

        List<Note> branch1Children = findChildren(branch1.getId());
        assertEquals(2, branch1Children.size());

        List<Note> allDescendants = findDescendants(root.getId());
        assertEquals(6, allDescendants.size());
    }

    // Helper methods

    private Note createNote(String id, String title, String parentId) {
        Note note = new Note(id, title);
        note.setParentId(parentId);
        return note;
    }

    private List<Note> findChildren(String parentId) {
        List<Note> children = new ArrayList<>();
        for (Note note : noteStorage.values()) {
            if (parentId.equals(note.getParentId())) {
                children.add(note);
            }
        }
        return children;
    }

    private List<Note> findDescendants(String noteId) {
        List<Note> descendants = new ArrayList<>();
        List<Note> children = findChildren(noteId);
        descendants.addAll(children);

        for (Note child : children) {
            descendants.addAll(findDescendants(child.getId()));
        }

        return descendants;
    }

    private List<Note> getAncestors(String noteId) {
        List<Note> ancestors = new ArrayList<>();
        Note current = noteStorage.get(noteId);

        while (current != null && current.getParentId() != null) {
            Note parent = noteStorage.get(current.getParentId());
            if (parent != null) {
                ancestors.add(parent);
                current = parent;
            } else {
                break;
            }
        }

        return ancestors;
    }
}
