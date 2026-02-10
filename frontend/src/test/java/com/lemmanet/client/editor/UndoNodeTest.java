package com.lemmanet.client.editor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

/**
 * Unit tests for UndoNode
 */
public class UndoNodeTest {

    private UndoNode node;

    @BeforeEach
    public void setUp() {
        node = new UndoNode();
    }

    @Test
    public void testNodeCreation() {
        assertNotNull(node.getId(), "ID should be auto-generated");
        assertTrue(node.getId().startsWith("undo_"), "ID should start with 'undo_'");
        assertNotNull(node.getChildIds(), "Child IDs list should be initialized");
        assertTrue(node.getChildIds().isEmpty(), "Child IDs should be empty initially");
        assertTrue(node.getTimestamp() > 0, "Timestamp should be set");
    }

    @Test
    public void testNodeWithContent() {
        UndoNode nodeWithContent = new UndoNode("test content");

        assertEquals("test content", nodeWithContent.getContent());
        assertNotNull(nodeWithContent.getId());
    }

    @Test
    public void testSettersAndGetters() {
        node.setContent("sample content");
        node.setParentId("parent_123");
        node.setTimestamp(12345L);

        assertEquals("sample content", node.getContent());
        assertEquals("parent_123", node.getParentId());
        assertEquals(12345L, node.getTimestamp());
    }

    @Test
    public void testAddChild() {
        node.addChild("child_1");
        node.addChild("child_2");

        List<String> children = node.getChildIds();
        assertEquals(2, children.size());
        assertTrue(children.contains("child_1"));
        assertTrue(children.contains("child_2"));
    }

    @Test
    public void testAddChildDuplicate() {
        node.addChild("child_1");
        node.addChild("child_1"); // Add same child again

        assertEquals(1, node.getChildIds().size(), "Duplicate children should not be added");
    }

    @Test
    public void testMultipleChildren() {
        for (int i = 0; i < 5; i++) {
            node.addChild("child_" + i);
        }

        assertEquals(5, node.getChildIds().size());
    }

    @Test
    public void testUniqueIds() {
        UndoNode node1 = new UndoNode();
        UndoNode node2 = new UndoNode();

        assertNotEquals(node1.getId(), node2.getId(), "Each node should have a unique ID");
    }

    @Test
    public void testNullContent() {
        node.setContent(null);
        assertNull(node.getContent(), "Should be able to set null content");
    }

    @Test
    public void testEmptyContent() {
        node.setContent("");
        assertEquals("", node.getContent(), "Should be able to set empty content");
    }
}
