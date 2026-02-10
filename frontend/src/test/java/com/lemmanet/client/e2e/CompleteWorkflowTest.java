package com.lemmanet.client.e2e;

import com.lemmanet.client.model.Note;
import com.lemmanet.client.model.Library;
import com.lemmanet.client.model.Attachment;
import com.lemmanet.client.storage.NoteCache;
import com.lemmanet.client.editor.UndoTree;
import com.lemmanet.client.editor.LaTeXShortcuts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

/**
 * End-to-end tests simulating complete user workflows
 */
public class CompleteWorkflowTest {

    private Map<String, Note> database;
    private Map<String, UndoTree> undoTrees;
    private NoteCache cache;

    @BeforeEach
    public void setUp() {
        database = new HashMap<>();
        undoTrees = new HashMap<>();
        cache = new NoteCache(100 * 1024);
    }

    @Test
    public void testNewUserCreatesFirstNote() {
        // 1. User opens app for first time
        assertEquals(0, database.size(), "Database should be empty for new user");

        // 2. User clicks "New Note"
        Note firstNote = createNewNote();
        assertNotNull(firstNote);
        assertNotNull(firstNote.getId());
        assertEquals("Untitled", firstNote.getTitle());
        assertEquals("", firstNote.getContent());

        // 3. User types title
        firstNote.setTitle("My First Note");

        // 4. User types content
        UndoTree undoTree = getOrCreateUndoTree(firstNote.getId(), "");
        undoTree.push("Hello, this is my first note!");
        firstNote.setContent(undoTree.getCurrentContent());

        // 5. Save note
        saveNote(firstNote);

        // 6. Verify note was saved
        assertEquals(1, database.size());
        Note saved = database.get(firstNote.getId());
        assertEquals("My First Note", saved.getTitle());
        assertEquals("Hello, this is my first note!", saved.getContent());
    }

    @Test
    public void testUserCreatesNoteHierarchy() {
        // 1. Create root note
        Note root = createNewNote();
        root.setTitle("My Project");
        root.setContent("This is the root of my project");
        saveNote(root);

        // 2. Create child note 1
        Note child1 = createNewNote();
        child1.setTitle("Chapter 1");
        child1.setParentId(root.getId());
        child1.setContent("Content of chapter 1");
        saveNote(child1);

        // 3. Create child note 2
        Note child2 = createNewNote();
        child2.setTitle("Chapter 2");
        child2.setParentId(root.getId());
        child2.setContent("Content of chapter 2");
        saveNote(child2);

        // 4. Create grandchild under chapter 1
        Note section = createNewNote();
        section.setTitle("Section 1.1");
        section.setParentId(child1.getId());
        section.setContent("Section content");
        saveNote(section);

        // 5. Verify hierarchy
        assertEquals(4, database.size());

        List<Note> rootChildren = getChildren(root.getId());
        assertEquals(2, rootChildren.size());

        List<Note> chapter1Children = getChildren(child1.getId());
        assertEquals(1, chapter1Children.size());

        // 6. User can navigate tree
        Note navigated = database.get(section.getId());
        assertEquals("Section 1.1", navigated.getTitle());
        assertEquals(child1.getId(), navigated.getParentId());
    }

    @Test
    public void testUserEditsNoteWithUndoRedo() {
        // 1. Create note
        Note note = createNewNote();
        note.setTitle("Test Note");
        saveNote(note);

        // 2. Initialize undo tree
        UndoTree undoTree = getOrCreateUndoTree(note.getId(), "");

        // 3. User types content progressively
        undoTree.push("First sentence.");
        note.setContent(undoTree.getCurrentContent());

        undoTree.push("First sentence. Second sentence.");
        note.setContent(undoTree.getCurrentContent());

        undoTree.push("First sentence. Second sentence. Third sentence.");
        note.setContent(undoTree.getCurrentContent());

        // 4. User realizes they made a mistake and presses Ctrl+Z
        undoTree.undo();
        note.setContent(undoTree.getCurrentContent());
        assertEquals("First sentence. Second sentence.", note.getContent());

        // 5. User types different content
        undoTree.push("First sentence. Second sentence. Different third.");
        note.setContent(undoTree.getCurrentContent());

        // 6. Save note
        saveNote(note);

        // 7. Verify final content
        Note saved = database.get(note.getId());
        assertEquals("First sentence. Second sentence. Different third.", saved.getContent());

        // 8. Old version should still be accessible via temporal undo
        undoTree.temporalUndo();
        assertEquals("First sentence. Second sentence. Third sentence.",
            undoTree.getCurrentContent());
    }

    @Test
    public void testUserAddsTagsToNotes() {
        // 1. Create notes
        Note note1 = createNewNote();
        note1.setTitle("Math Notes");
        saveNote(note1);

        Note note2 = createNewNote();
        note2.setTitle("Physics Notes");
        saveNote(note2);

        // 2. Add tags to note1
        List<String> tags1 = new ArrayList<>();
        tags1.add("math");
        tags1.add("calculus");
        tags1.add("important");
        note1.setTags(tags1);
        saveNote(note1);

        // 3. Add tags to note2
        List<String> tags2 = new ArrayList<>();
        tags2.add("physics");
        tags2.add("mechanics");
        tags2.add("important");
        note2.setTags(tags2);
        saveNote(note2);

        // 4. Find all notes with "important" tag
        List<Note> importantNotes = findNotesByTag("important");
        assertEquals(2, importantNotes.size());

        // 5. Find notes with "math" tag
        List<Note> mathNotes = findNotesByTag("math");
        assertEquals(1, mathNotes.size());
        assertEquals("Math Notes", mathNotes.get(0).getTitle());
    }

    @Test
    public void testUserCreatesNoteWithDependencies() {
        // 1. Create prerequisite notes
        Note prereq1 = createNewNote();
        prereq1.setTitle("Linear Algebra");
        saveNote(prereq1);

        Note prereq2 = createNewNote();
        prereq2.setTitle("Calculus");
        saveNote(prereq2);

        // 2. Create main note that depends on prerequisites
        Note main = createNewNote();
        main.setTitle("Machine Learning");
        List<String> deps = new ArrayList<>();
        deps.add(prereq1.getId());
        deps.add(prereq2.getId());
        main.setDependencies(deps);
        saveNote(main);

        // 3. Verify dependencies
        Note retrieved = database.get(main.getId());
        assertEquals(2, retrieved.getDependencies().size());

        // 4. Check if all dependencies exist
        boolean allExist = true;
        for (String depId : retrieved.getDependencies()) {
            if (!database.containsKey(depId)) {
                allExist = false;
                break;
            }
        }
        assertTrue(allExist, "All dependencies should exist");

        // 5. Get dependency titles
        List<String> depTitles = new ArrayList<>();
        for (String depId : retrieved.getDependencies()) {
            Note dep = database.get(depId);
            depTitles.add(dep.getTitle());
        }
        assertTrue(depTitles.contains("Linear Algebra"));
        assertTrue(depTitles.contains("Calculus"));
    }

    @Test
    public void testUserExportsAndImportsLibrary() {
        // 1. Create a collection of notes
        Note root = createNewNote();
        root.setTitle("My Math Library");
        root.setContent("Collection of math notes");
        saveNote(root);

        Note child1 = createNewNote();
        child1.setTitle("Algebra");
        child1.setParentId(root.getId());
        saveNote(child1);

        Note child2 = createNewNote();
        child2.setTitle("Geometry");
        child2.setParentId(root.getId());
        saveNote(child2);

        // 2. Export as library
        List<Note> notesToExport = new ArrayList<>();
        notesToExport.add(root);
        notesToExport.add(child1);
        notesToExport.add(child2);

        Library exported = new Library("Math Library", root.getId(), notesToExport);
        exported.setAuthor("Test User");
        exported.setVersion(1);

        // 3. Verify export
        assertNotNull(exported);
        assertEquals("Math Library", exported.getName());
        assertEquals(3, exported.getNotes().size());

        // 4. Clear database (simulate importing into fresh app)
        database.clear();
        assertEquals(0, database.size());

        // 5. Import library
        for (Note note : exported.getNotes()) {
            database.put(note.getId(), note);
        }

        // 6. Verify import
        assertEquals(3, database.size());
        Note importedRoot = database.get(root.getId());
        assertEquals("My Math Library", importedRoot.getTitle());

        List<Note> importedChildren = getChildren(root.getId());
        assertEquals(2, importedChildren.size());
    }

    @Test
    public void testUserUsesLatexShortcuts() {
        // 1. Create note
        Note note = createNewNote();
        note.setTitle("Math Note");
        saveNote(note);

        // 2. User types LaTeX with shortcuts
        UndoTree undoTree = getOrCreateUndoTree(note.getId(), "");

        // User types \frac and hits tab
        String afterFrac = LaTeXShortcuts.getExpansion("\\frac");
        assertNotNull(afterFrac);
        assertEquals("\\frac{█}{▁}", afterFrac);

        // Complete the fraction
        String completed = "\\frac{x^2}{2}";
        undoTree.push(completed);

        // User adds more content with \sum
        String withSum = completed + " + " + LaTeXShortcuts.getExpansion("\\sum");
        undoTree.push(withSum);

        // Verify content has LaTeX
        String content = undoTree.getCurrentContent();
        assertTrue(content.contains("\\frac"));
        assertTrue(content.contains("\\sum"));
    }

    @Test
    public void testUserDeletesNoteAndUndoes() {
        // 1. Create note
        Note note = createNewNote();
        note.setTitle("Note to Delete");
        note.setContent("Some content");
        saveNote(note);

        String noteId = note.getId();
        assertEquals(1, database.size());

        // 2. User deletes note
        Note deleted = database.remove(noteId);
        assertNotNull(deleted);
        assertEquals(0, database.size());

        // 3. User regrets and wants to restore
        // In real app, would need trash/undo for deletions
        database.put(noteId, deleted);
        assertEquals(1, database.size());

        // 4. Verify restored
        Note restored = database.get(noteId);
        assertEquals("Note to Delete", restored.getTitle());
        assertEquals("Some content", restored.getContent());
    }

    @Test
    public void testUserMovesNoteInHierarchy() {
        // 1. Create hierarchy
        Note root1 = createNewNote();
        root1.setTitle("Project A");
        saveNote(root1);

        Note root2 = createNewNote();
        root2.setTitle("Project B");
        saveNote(root2);

        Note child = createNewNote();
        child.setTitle("Shared Component");
        child.setParentId(root1.getId());
        saveNote(child);

        // 2. Verify initial state
        assertEquals(root1.getId(), child.getParentId());
        assertEquals(1, getChildren(root1.getId()).size());
        assertEquals(0, getChildren(root2.getId()).size());

        // 3. User drags note from Project A to Project B
        child.setParentId(root2.getId());
        saveNote(child);

        // 4. Verify move
        assertEquals(root2.getId(), child.getParentId());
        assertEquals(0, getChildren(root1.getId()).size());
        assertEquals(1, getChildren(root2.getId()).size());
    }

    @Test
    public void testUserSearchesByContent() {
        // 1. Create multiple notes
        Note note1 = createNewNote();
        note1.setTitle("Python Tutorial");
        note1.setContent("Learn Python programming language");
        saveNote(note1);

        Note note2 = createNewNote();
        note2.setTitle("Java Tutorial");
        note2.setContent("Learn Java programming language");
        saveNote(note2);

        Note note3 = createNewNote();
        note3.setTitle("Cooking Recipe");
        note3.setContent("How to make pasta");
        saveNote(note3);

        // 2. Search for "programming"
        List<Note> results = searchNotes("programming");
        assertEquals(2, results.size());

        // 3. Search for "Python"
        results = searchNotes("Python");
        assertEquals(1, results.size());
        assertEquals("Python Tutorial", results.get(0).getTitle());

        // 4. Search for non-existent term
        results = searchNotes("nonexistent");
        assertEquals(0, results.size());
    }

    @Test
    public void testCacheEfficiencyDuringNavigation() {
        // 1. Create many notes
        for (int i = 0; i < 50; i++) {
            Note note = createNewNote();
            note.setTitle("Note " + i);
            note.setContent("Content " + i);
            saveNote(note);
        }

        // 2. User navigates through notes (simulating tree clicks)
        List<String> noteIds = new ArrayList<>(database.keySet());

        // Visit first 10 notes
        for (int i = 0; i < 10; i++) {
            String id = noteIds.get(i);
            Note note = loadNote(id);
            assertNotNull(note);
        }

        // Cache should have some notes (at least the most recent ones)
        assertTrue(cache.size() > 0, "Cache should contain some notes");

        // Cache size depends on note sizes - small notes might all fit
        assertTrue(cache.size() <= 50, "Cache should not exceed total notes loaded");
        assertTrue(cache.getCurrentSizeBytes() <= cache.getMaxSizeBytes(),
            "Cache should respect size limit");

        // Visit the same notes again (recently visited should be cached)
        int cacheHits = 0;
        for (int i = 0; i < 10; i++) {
            String id = noteIds.get(i);
            Note cached = cache.get(id);
            if (cached != null) {
                cacheHits++;
            }
        }
        assertTrue(cacheHits > 0, "Should have at least some cache hits");
    }

    @Test
    public void testRapidEditsWithAutosave() {
        // 1. Create note
        Note note = createNewNote();
        note.setTitle("Rapidly Edited Note");
        saveNote(note);

        UndoTree undoTree = getOrCreateUndoTree(note.getId(), "");

        // 2. Simulate rapid typing (user types fast)
        String[] rapidEdits = {
            "T",
            "Th",
            "Thi",
            "This",
            "This ",
            "This i",
            "This is",
            "This is ",
            "This is a",
            "This is a ",
            "This is a test"
        };

        for (String edit : rapidEdits) {
            undoTree.push(edit);
            note.setContent(undoTree.getCurrentContent());
            // In real app, autosave would be debounced
        }

        // 3. Save final version
        saveNote(note);

        // 4. Verify content
        Note saved = database.get(note.getId());
        assertEquals("This is a test", saved.getContent());

        // 5. Verify we can undo all the way back
        int undoCount = 0;
        while (undoTree.undo() != null) {
            undoCount++;
        }
        assertTrue(undoCount >= rapidEdits.length - 1);
    }

    // Helper methods

    private Note createNewNote() {
        Note note = new Note();
        note.setTitle("Untitled");
        note.setContent("");
        return note;
    }

    private void saveNote(Note note) {
        note.touch(); // Update timestamp
        database.put(note.getId(), note);
        cache.put(note.getId(), note);
    }

    private Note loadNote(String noteId) {
        // Check cache first
        Note cached = cache.get(noteId);
        if (cached != null) {
            return cached;
        }

        // Load from database
        Note note = database.get(noteId);
        if (note != null) {
            cache.put(noteId, note);
        }
        return note;
    }

    private UndoTree getOrCreateUndoTree(String noteId, String initialContent) {
        UndoTree tree = undoTrees.get(noteId);
        if (tree == null) {
            tree = new UndoTree(noteId);
            tree.initialize(initialContent);
            undoTrees.put(noteId, tree);
        }
        return tree;
    }

    private List<Note> getChildren(String parentId) {
        List<Note> children = new ArrayList<>();
        for (Note note : database.values()) {
            if (parentId.equals(note.getParentId())) {
                children.add(note);
            }
        }
        return children;
    }

    private List<Note> findNotesByTag(String tag) {
        List<Note> results = new ArrayList<>();
        for (Note note : database.values()) {
            if (note.getTags() != null && note.getTags().contains(tag)) {
                results.add(note);
            }
        }
        return results;
    }

    private List<Note> searchNotes(String query) {
        List<Note> results = new ArrayList<>();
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
}
