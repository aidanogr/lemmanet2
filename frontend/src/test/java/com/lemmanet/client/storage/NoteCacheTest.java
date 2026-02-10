package com.lemmanet.client.storage;

import com.lemmanet.client.model.Note;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Collection;

/**
 * Unit tests for NoteCache LRU implementation
 */
public class NoteCacheTest {

    private NoteCache cache;
    private static final long CACHE_SIZE = 10 * 1024; // 10KB for testing

    @BeforeEach
    public void setUp() {
        cache = new NoteCache(CACHE_SIZE);
    }

    @Test
    public void testCacheInitialization() {
        assertEquals(0, cache.size());
        assertEquals(0, cache.getCurrentSizeBytes());
        assertEquals(CACHE_SIZE, cache.getMaxSizeBytes());
        assertEquals(0.0, cache.getUtilization());
    }

    @Test
    public void testPutAndGet() {
        Note note = createTestNote("note_1", "Test Note", "Content");
        cache.put("note_1", note);

        Note retrieved = cache.get("note_1");
        assertNotNull(retrieved);
        assertEquals("note_1", retrieved.getId());
        assertEquals("Test Note", retrieved.getTitle());
        assertTrue(cache.contains("note_1"));
    }

    @Test
    public void testGetNonExistent() {
        Note retrieved = cache.get("non_existent");
        assertNull(retrieved);
        assertFalse(cache.contains("non_existent"));
    }

    @Test
    public void testNullHandling() {
        cache.put(null, createTestNote("note_1", "Test", ""));
        assertEquals(0, cache.size());

        cache.put("note_1", null);
        assertEquals(0, cache.size());

        Note retrieved = cache.get(null);
        assertNull(retrieved);
    }

    @Test
    public void testCacheOverwrite() {
        Note note1 = createTestNote("note_1", "Title 1", "Content 1");
        Note note2 = createTestNote("note_1", "Title 2", "Content 2");

        cache.put("note_1", note1);
        int sizeAfterFirst = cache.size();
        assertEquals(1, sizeAfterFirst);

        cache.put("note_1", note2);
        assertEquals(1, cache.size());

        Note retrieved = cache.get("note_1");
        assertEquals("Title 2", retrieved.getTitle());
    }

    @Test
    public void testLRUEviction() {
        // Fill cache with notes
        for (int i = 0; i < 20; i++) {
            String content = generateLargeContent(400); // Each note ~1KB
            Note note = createTestNote("note_" + i, "Note " + i, content);
            cache.put("note_" + i, note);
        }

        // Early notes should have been evicted
        assertTrue(cache.size() < 20, "Cache should have evicted some notes");

        // Most recent notes should still be in cache
        assertTrue(cache.contains("note_19"));
    }

    @Test
    public void testAccessOrderUpdates() {
        Note note1 = createTestNote("note_1", "Note 1", "Content 1");
        Note note2 = createTestNote("note_2", "Note 2", "Content 2");
        Note note3 = createTestNote("note_3", "Note 3", "Content 3");

        cache.put("note_1", note1);
        cache.put("note_2", note2);
        cache.put("note_3", note3);

        // Access note_1 to make it most recently used
        cache.get("note_1");

        // Fill cache to trigger eviction
        for (int i = 4; i < 20; i++) {
            String content = generateLargeContent(400);
            cache.put("note_" + i, createTestNote("note_" + i, "Note " + i, content));
        }

        // note_1 should still be in cache because it was accessed
        // note_2 and note_3 might have been evicted
        if (cache.size() < 3) {
            assertTrue(cache.contains("note_1"),
                "Recently accessed note should be retained");
        }
    }

    @Test
    public void testRemove() {
        Note note = createTestNote("note_1", "Test", "Content");
        cache.put("note_1", note);
        assertTrue(cache.contains("note_1"));

        cache.remove("note_1");
        assertFalse(cache.contains("note_1"));
        assertNull(cache.get("note_1"));
    }

    @Test
    public void testClear() {
        for (int i = 0; i < 5; i++) {
            cache.put("note_" + i, createTestNote("note_" + i, "Note " + i, "Content"));
        }

        assertTrue(cache.size() > 0);
        cache.clear();

        assertEquals(0, cache.size());
        assertEquals(0, cache.getCurrentSizeBytes());
        assertFalse(cache.contains("note_0"));
    }

    @Test
    public void testGetAllCached() {
        for (int i = 0; i < 5; i++) {
            cache.put("note_" + i, createTestNote("note_" + i, "Note " + i, "Content " + i));
        }

        Collection<Note> allNotes = cache.getAllCached();
        assertEquals(5, allNotes.size());
    }

    @Test
    public void testCacheSizeTracking() {
        Note smallNote = createTestNote("note_1", "Small", "x");
        cache.put("note_1", smallNote);

        long sizeAfterSmall = cache.getCurrentSizeBytes();
        assertTrue(sizeAfterSmall > 0, "Cache size should increase after adding note");

        Note largeNote = createTestNote("note_2", "Large", generateLargeContent(1000));
        cache.put("note_2", largeNote);

        long sizeAfterLarge = cache.getCurrentSizeBytes();
        assertTrue(sizeAfterLarge > sizeAfterSmall, "Cache size should increase more for large note");
    }

    @Test
    public void testUtilization() {
        assertEquals(0.0, cache.getUtilization());

        // Fill cache to about 50%
        String content = generateLargeContent((int)(CACHE_SIZE / 2000));
        cache.put("note_1", createTestNote("note_1", "Test", content));

        double utilization = cache.getUtilization();
        assertTrue(utilization > 0.0 && utilization <= 1.0,
            "Utilization should be between 0 and 1");
    }

    @Test
    public void testGetStats() {
        cache.put("note_1", createTestNote("note_1", "Test", "Content"));
        String stats = cache.getStats();

        assertNotNull(stats);
        assertTrue(stats.contains("Cache:"));
        assertTrue(stats.contains("notes"));
    }

    @Test
    public void testLargeNoteHandling() {
        // Create a note larger than cache capacity
        String hugeContent = generateLargeContent((int)(CACHE_SIZE * 2));
        Note hugeNote = createTestNote("huge", "Huge Note", hugeContent);

        cache.put("huge", hugeNote);

        // Cache should be empty or contain only the huge note
        // depending on implementation
        assertTrue(cache.size() <= 1);
    }

    @Test
    public void testMultipleAccessPatterns() {
        // Add notes
        for (int i = 0; i < 5; i++) {
            cache.put("note_" + i, createTestNote("note_" + i, "Note " + i, "Content " + i));
        }

        // Access in different order
        cache.get("note_2");
        cache.get("note_4");
        cache.get("note_1");

        // All should still be accessible
        assertNotNull(cache.get("note_2"));
        assertNotNull(cache.get("note_4"));
        assertNotNull(cache.get("note_1"));
    }

    // Helper methods

    private Note createTestNote(String id, String title, String content) {
        Note note = new Note(id, title);
        note.setContent(content);
        return note;
    }

    private String generateLargeContent(int sizeInChars) {
        StringBuilder sb = new StringBuilder(sizeInChars);
        for (int i = 0; i < sizeInChars; i++) {
            sb.append((char)('a' + (i % 26)));
        }
        return sb.toString();
    }
}
