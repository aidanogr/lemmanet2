package com.lemmanet.client.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Unit tests for Library model
 */
public class LibraryTest {

    private Library library;
    private List<Note> testNotes;

    @BeforeEach
    public void setUp() {
        library = new Library();
        testNotes = new ArrayList<>();

        // Create test notes without using native methods
        Note note1 = new Note("note_1", "Test Note 1");
        Note note2 = new Note("note_2", "Test Note 2");
        testNotes.add(note1);
        testNotes.add(note2);
    }

    @Test
    public void testDefaultConstructor() {
        Library lib = new Library();
        assertEquals(1, lib.getVersion(), "Default version should be 1");
        assertNull(lib.getName());
        assertNull(lib.getRootNoteId());
        assertNull(lib.getNotes());
    }

    @Test
    public void testParameterizedConstructor() {
        Library lib = new Library("My Library", "root_123", testNotes);
        assertEquals("My Library", lib.getName());
        assertEquals("root_123", lib.getRootNoteId());
        assertEquals(testNotes, lib.getNotes());
        assertEquals(1, lib.getVersion());
    }

    @Test
    public void testSettersAndGetters() {
        library.setName("Test Library");
        library.setRootNoteId("root_456");
        library.setNotes(testNotes);
        library.setVersion(2);
        library.setAuthor("Test Author");
        library.setExported("2024-01-01");

        assertEquals("Test Library", library.getName());
        assertEquals("root_456", library.getRootNoteId());
        assertEquals(testNotes, library.getNotes());
        assertEquals(2, library.getVersion());
        assertEquals("Test Author", library.getAuthor());
        assertEquals("2024-01-01", library.getExported());
    }

    @Test
    public void testEmptyNotesList() {
        library.setNotes(new ArrayList<>());
        assertNotNull(library.getNotes());
        assertEquals(0, library.getNotes().size());
    }

    @Test
    public void testNullValues() {
        library.setName(null);
        library.setRootNoteId(null);
        library.setNotes(null);
        library.setAuthor(null);
        library.setExported(null);

        assertNull(library.getName());
        assertNull(library.getRootNoteId());
        assertNull(library.getNotes());
        assertNull(library.getAuthor());
        assertNull(library.getExported());
    }

    @Test
    public void testVersionIncrement() {
        library.setVersion(1);
        assertEquals(1, library.getVersion());

        library.setVersion(library.getVersion() + 1);
        assertEquals(2, library.getVersion());
    }

    @Test
    public void testMultipleNotes() {
        List<Note> manyNotes = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            manyNotes.add(new Note("note_" + i, "Note " + i));
        }

        library.setNotes(manyNotes);
        assertEquals(100, library.getNotes().size());
    }

    @Test
    public void testLibraryMetadata() {
        library.setName("Math Notes");
        library.setAuthor("John Doe");
        library.setExported("2024-02-05");
        library.setVersion(3);

        assertEquals("Math Notes", library.getName());
        assertEquals("John Doe", library.getAuthor());
        assertEquals("2024-02-05", library.getExported());
        assertEquals(3, library.getVersion());
    }
}
