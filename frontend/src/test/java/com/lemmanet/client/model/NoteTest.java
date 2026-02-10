package com.lemmanet.client.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Unit tests for Note model
 * Note: Uses parameterized constructor to avoid native methods
 */
public class NoteTest {

    private Note note;

    @BeforeEach
    public void setUp() {
        note = new Note("note_123", "Test Note");
    }

    @Test
    public void testParameterizedConstructor() {
        assertEquals("note_123", note.getId());
        assertEquals("Test Note", note.getTitle());
        assertEquals("", note.getContent());
        assertNotNull(note.getTags());
        assertNotNull(note.getDependencies());
        assertTrue(note.getTags().isEmpty());
        assertTrue(note.getDependencies().isEmpty());
    }

    @Test
    public void testSettersAndGetters() {
        note.setId("note_456");
        note.setTitle("Updated Title");
        note.setContent("Test content");
        note.setParentId("parent_123");

        assertEquals("note_456", note.getId());
        assertEquals("Updated Title", note.getTitle());
        assertEquals("Test content", note.getContent());
        assertEquals("parent_123", note.getParentId());
    }

    @Test
    public void testTagsManagement() {
        List<String> tags = new ArrayList<>();
        tags.add("math");
        tags.add("theorem");
        tags.add("proof");

        note.setTags(tags);

        assertEquals(3, note.getTags().size());
        assertTrue(note.getTags().contains("math"));
        assertTrue(note.getTags().contains("theorem"));
        assertTrue(note.getTags().contains("proof"));
    }

    @Test
    public void testDependenciesManagement() {
        List<String> deps = new ArrayList<>();
        deps.add("note_1");
        deps.add("note_2");

        note.setDependencies(deps);

        assertEquals(2, note.getDependencies().size());
        assertTrue(note.getDependencies().contains("note_1"));
        assertTrue(note.getDependencies().contains("note_2"));
    }

    @Test
    public void testEmptyContent() {
        note.setContent("");
        assertEquals("", note.getContent());

        note.setContent("   ");
        assertEquals("   ", note.getContent());
    }

    @Test
    public void testLargeContent() {
        StringBuilder largeContent = new StringBuilder();
        for (int i = 0; i < 10000; i++) {
            largeContent.append("This is a test sentence. ");
        }

        note.setContent(largeContent.toString());
        assertEquals(largeContent.toString(), note.getContent());
    }

    @Test
    public void testNullParentId() {
        note.setParentId(null);
        assertNull(note.getParentId());
    }

    @Test
    public void testMultipleTags() {
        List<String> tags = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            tags.add("tag_" + i);
        }

        note.setTags(tags);
        assertEquals(50, note.getTags().size());
    }

    @Test
    public void testMultipleDependencies() {
        List<String> deps = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            deps.add("dep_" + i);
        }

        note.setDependencies(deps);
        assertEquals(20, note.getDependencies().size());
    }

    @Test
    public void testTimestamps() {
        double created = 1000.0;
        double updated = 2000.0;

        note.setCreated(created);
        note.setUpdated(updated);

        assertEquals(created, note.getCreated());
        assertEquals(updated, note.getUpdated());
        assertTrue(note.getUpdated() >= note.getCreated());
    }

    @Test
    public void testSpecialCharactersInContent() {
        String specialContent = "Test with special chars: \n\t\"'<>&$€¥£";
        note.setContent(specialContent);
        assertEquals(specialContent, note.getContent());
    }

    @Test
    public void testUnicodeInTitle() {
        note.setTitle("数学 Математика العربية");
        assertEquals("数学 Математика العربية", note.getTitle());
    }

    @Test
    public void testEmptyTagsList() {
        note.setTags(new ArrayList<>());
        assertNotNull(note.getTags());
        assertEquals(0, note.getTags().size());
    }

    @Test
    public void testEmptyDependenciesList() {
        note.setDependencies(new ArrayList<>());
        assertNotNull(note.getDependencies());
        assertEquals(0, note.getDependencies().size());
    }

    @Test
    public void testTagsWithSpaces() {
        List<String> tags = new ArrayList<>();
        tags.add("tag with spaces");
        tags.add("another tag");

        note.setTags(tags);
        assertEquals(2, note.getTags().size());
        assertTrue(note.getTags().contains("tag with spaces"));
    }

    @Test
    public void testHierarchicalStructure() {
        Note parent = new Note("parent_1", "Parent Note");
        Note child = new Note("child_1", "Child Note");
        child.setParentId(parent.getId());

        assertEquals(parent.getId(), child.getParentId());
    }

    @Test
    public void testNoteWithAllFields() {
        note.setId("complete_note");
        note.setTitle("Complete Test Note");
        note.setContent("This is the content");
        note.setParentId("parent_xyz");

        List<String> tags = new ArrayList<>();
        tags.add("complete");
        tags.add("test");
        note.setTags(tags);

        List<String> deps = new ArrayList<>();
        deps.add("dep_1");
        note.setDependencies(deps);

        note.setCreated(1000.0);
        note.setUpdated(2000.0);

        assertEquals("complete_note", note.getId());
        assertEquals("Complete Test Note", note.getTitle());
        assertEquals("This is the content", note.getContent());
        assertEquals("parent_xyz", note.getParentId());
        assertEquals(2, note.getTags().size());
        assertEquals(1, note.getDependencies().size());
        assertEquals(1000.0, note.getCreated());
        assertEquals(2000.0, note.getUpdated());
    }

    @Test
    public void testLatexContent() {
        String latexContent = "Let $f(x) = \\int_0^x t^2 dt$. Then $f'(x) = x^2$.";
        note.setContent(latexContent);
        assertEquals(latexContent, note.getContent());
    }

    @Test
    public void testMarkdownContent() {
        String markdownContent = "# Heading\n\n## Subheading\n\n- Item 1\n- Item 2\n\n**Bold** and *italic*";
        note.setContent(markdownContent);
        assertEquals(markdownContent, note.getContent());
    }
}
