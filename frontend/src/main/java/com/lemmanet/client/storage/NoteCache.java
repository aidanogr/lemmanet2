package com.lemmanet.client.storage;

import com.lemmanet.client.Logger;
import com.lemmanet.client.model.Note;

import java.util.*;

/**
 * LRU cache for notes with memory-based size limit
 * Tracks actual memory usage in bytes and evicts LRU items when limit is exceeded
 */
public class NoteCache {
    private final long maxSizeBytes;
    private final Map<String, Note> cache;
    private final Map<String, Long> noteSizes; // Track size of each cached note
    private final LinkedList<String> accessOrder; // MRU at front, LRU at back
    private long currentSizeBytes;

    /**
     * Create cache with max size in bytes
     * @param maxSizeBytes Maximum cache size in bytes (e.g., 10 * 1024 * 1024 for 10MB)
     */
    public NoteCache(long maxSizeBytes) {
        this.maxSizeBytes = maxSizeBytes;
        this.cache = new HashMap<>();
        this.noteSizes = new HashMap<>();
        this.accessOrder = new LinkedList<>();
        this.currentSizeBytes = 0;
    }

    /**
     * Get a note from cache, returns null if not found
     */
    public Note get(String noteId) {
        if (noteId == null) return null;

        Note note = cache.get(noteId);
        if (note != null) {
            // Move to front (most recently used)
            accessOrder.remove(noteId);
            accessOrder.addFirst(noteId);
        }
        return note;
    }

    /**
     * Put a note in the cache
     */
    public void put(String noteId, Note note) {
        if (noteId == null || note == null) return;

        long noteSize = estimateNoteSize(note);

        // If already in cache, remove old entry
        if (cache.containsKey(noteId)) {
            Long oldSize = noteSizes.get(noteId);
            if (oldSize != null) {
                currentSizeBytes -= oldSize;
            }
            accessOrder.remove(noteId);
        }

        // Evict LRU items until we have enough space
        while (currentSizeBytes + noteSize > maxSizeBytes && !accessOrder.isEmpty()) {
            String lruId = accessOrder.removeLast();
            Note evictedNote = cache.remove(lruId);
            Long evictedSize = noteSizes.remove(lruId);
            if (evictedSize != null) {
                currentSizeBytes -= evictedSize;
                Logger.info("NoteCache", "put", "Cache evicted LRU note: " + lruId + " (" + formatBytes(evictedSize) + ")");
            }
        }

        // Add to cache and mark as most recently used
        cache.put(noteId, note);
        noteSizes.put(noteId, noteSize);
        accessOrder.addFirst(noteId);
        currentSizeBytes += noteSize;
    }

    /**
     * Estimate memory size of a note in bytes
     * Includes object overhead and string content
     */
    private long estimateNoteSize(Note note) {
        long size = 0;

        // Object overhead (approximate)
        size += 16; // Base object

        // String fields (UTF-16 encoding: 2 bytes per char + overhead)
        if (note.getId() != null) {
            size += 40 + (note.getId().length() * 2L);
        }
        if (note.getTitle() != null) {
            size += 40 + (note.getTitle().length() * 2L);
        }
        if (note.getContent() != null) {
            size += 40 + (note.getContent().length() * 2L);
        }
        if (note.getParentId() != null) {
            size += 40 + (note.getParentId().length() * 2L);
        }

        // Other fields (timestamps, etc.)
        size += 32;

        return size;
    }

    /**
     * Check if cache contains a note
     */
    public boolean contains(String noteId) {
        return cache.containsKey(noteId);
    }

    /**
     * Remove a note from cache
     */
    public void remove(String noteId) {
        Note removed = cache.remove(noteId);
        if (removed != null) {
            Long size = noteSizes.remove(noteId);
            if (size != null) {
                currentSizeBytes -= size;
            }
            accessOrder.remove(noteId);
        }
    }

    /**
     * Clear the entire cache
     */
    public void clear() {
        cache.clear();
        noteSizes.clear();
        accessOrder.clear();
        currentSizeBytes = 0;
    }

    /**
     * Get all notes in cache (for tree rendering)
     * Returns notes in no particular order
     */
    public Collection<Note> getAllCached() {
        return cache.values();
    }

    /**
     * Get number of notes in cache
     */
    public int size() {
        return cache.size();
    }

    /**
     * Get current cache size in bytes
     */
    public long getCurrentSizeBytes() {
        return currentSizeBytes;
    }

    /**
     * Get maximum cache size in bytes
     */
    public long getMaxSizeBytes() {
        return maxSizeBytes;
    }

    /**
     * Get cache utilization as percentage (0.0 - 1.0)
     */
    public double getUtilization() {
        return (double) currentSizeBytes / maxSizeBytes;
    }

    /**
     * Format bytes for human-readable display
     */
    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " KB";
        return (bytes / (1024 * 1024)) + " MB";
    }

    /**
     * Get formatted cache statistics
     */
    public String getStats() {
        return String.format("Cache: %d notes, %s / %s (%.1f %s)",
            size(),
            formatBytes(currentSizeBytes),
            formatBytes(maxSizeBytes),
            getUtilization() * 100,
        	"%");
    }
}
