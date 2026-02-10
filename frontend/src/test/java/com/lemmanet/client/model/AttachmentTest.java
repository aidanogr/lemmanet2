package com.lemmanet.client.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Attachment model
 */
public class AttachmentTest {

    private Attachment attachment;

    @BeforeEach
    public void setUp() {
        attachment = new Attachment();
    }

    @Test
    public void testAttachmentCreation() {
        assertNotNull(attachment.getId(), "ID should be auto-generated");
        assertTrue(attachment.getId().startsWith("att_"), "ID should start with 'att_'");
        assertTrue(attachment.getCreatedAt() > 0, "Creation timestamp should be set");
    }

    @Test
    public void testSettersAndGetters() {
        attachment.setNoteId("note_123");
        attachment.setName("test.jpg");
        attachment.setType("image");
        attachment.setMimeType("image/jpeg");
        attachment.setSize(1024);
        attachment.setBlobData("base64data");
        attachment.setUrl("https://example.com");

        assertEquals("note_123", attachment.getNoteId());
        assertEquals("test.jpg", attachment.getName());
        assertEquals("image", attachment.getType());
        assertEquals("image/jpeg", attachment.getMimeType());
        assertEquals(1024, attachment.getSize());
        assertEquals("base64data", attachment.getBlobData());
        assertEquals("https://example.com", attachment.getUrl());
    }

    @Test
    public void testImageType() {
        attachment.setType("image");
        attachment.setMimeType("image/png");

        assertEquals("image", attachment.getType());
        assertTrue(attachment.getMimeType().startsWith("image/"));
    }

    @Test
    public void testPdfType() {
        attachment.setType("pdf");
        attachment.setMimeType("application/pdf");

        assertEquals("pdf", attachment.getType());
        assertEquals("application/pdf", attachment.getMimeType());
    }

    @Test
    public void testSizeValidation() {
        long maxSize = 10 * 1024 * 1024; // 10MB

        attachment.setSize(maxSize);
        assertEquals(maxSize, attachment.getSize());

        attachment.setSize(maxSize + 1);
        assertTrue(attachment.getSize() > maxSize, "Should be able to set size over limit");
        // Note: Size validation should happen in repository, not model
    }

    @Test
    public void testUniqueIds() {
        Attachment attachment1 = new Attachment();
        Attachment attachment2 = new Attachment();

        assertNotEquals(attachment1.getId(), attachment2.getId(),
            "Each attachment should have a unique ID");
    }

    @Test
    public void testTimestampIncreasing() throws InterruptedException {
        Attachment attachment1 = new Attachment();
        Thread.sleep(2); // Small delay
        Attachment attachment2 = new Attachment();

        assertTrue(attachment2.getCreatedAt() >= attachment1.getCreatedAt(),
            "Later created attachments should have equal or later timestamps");
    }
}
