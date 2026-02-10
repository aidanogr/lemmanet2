package com.lemmanet.client.editor;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;

/**
 * Unit tests for LaTeXShortcuts
 */
public class LaTeXShortcutsTest {

    @Test
    public void testFracShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\frac"));
        assertEquals("\\frac{█}{▁}", LaTeXShortcuts.getExpansion("\\frac"));
    }

    @Test
    public void testSumShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\sum"));
        assertEquals("\\sum_{█}^{▁}", LaTeXShortcuts.getExpansion("\\sum"));
    }

    @Test
    public void testIntShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\int"));
        assertEquals("\\int_{█}^{▁}", LaTeXShortcuts.getExpansion("\\int"));
    }

    @Test
    public void testSqrtShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\sqrt"));
        assertEquals("\\sqrt{█}", LaTeXShortcuts.getExpansion("\\sqrt"));
    }

    @Test
    public void testBinomShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\binom"));
        assertEquals("\\binom{█}{▁}", LaTeXShortcuts.getExpansion("\\binom"));
    }

    @Test
    public void testLimShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\lim"));
        assertEquals("\\lim_{█}", LaTeXShortcuts.getExpansion("\\lim"));
    }

    @Test
    public void testProdShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\prod"));
        assertEquals("\\prod_{█}^{▁}", LaTeXShortcuts.getExpansion("\\prod"));
    }

    @Test
    public void testPartialDerivativeShortcut() {
        assertTrue(LaTeXShortcuts.isShortcut("\\frac{\\partial"));
        assertEquals("\\frac{\\partial █}{\\partial ▁}",
            LaTeXShortcuts.getExpansion("\\frac{\\partial"));
    }

    @Test
    public void testNonExistentShortcut() {
        assertFalse(LaTeXShortcuts.isShortcut("\\invalid"));
        assertNull(LaTeXShortcuts.getExpansion("\\invalid"));
    }

    @Test
    public void testGetAllShortcuts() {
        Map<String, String> shortcuts = LaTeXShortcuts.getAllShortcuts();
        assertNotNull(shortcuts);
        assertTrue(shortcuts.size() >= 8, "Should have at least 8 shortcuts");
        assertTrue(shortcuts.containsKey("\\frac"));
        assertTrue(shortcuts.containsKey("\\sum"));
    }

    @Test
    public void testShortcutsAreCopied() {
        Map<String, String> shortcuts1 = LaTeXShortcuts.getAllShortcuts();
        Map<String, String> shortcuts2 = LaTeXShortcuts.getAllShortcuts();

        assertNotSame(shortcuts1, shortcuts2, "Should return a copy, not the original");
    }

    @Test
    public void testPlaceholderPresence() {
        // Test that expansions contain placeholders
        String fracExpansion = LaTeXShortcuts.getExpansion("\\frac");
        assertTrue(fracExpansion.contains("█"), "Should contain cursor placeholder");
        assertTrue(fracExpansion.contains("▁"), "Should contain tab stop placeholder");

        String sqrtExpansion = LaTeXShortcuts.getExpansion("\\sqrt");
        assertTrue(sqrtExpansion.contains("█"), "Should contain cursor placeholder");
    }

    @Test
    public void testCaseSensitivity() {
        assertTrue(LaTeXShortcuts.isShortcut("\\frac"));
        assertFalse(LaTeXShortcuts.isShortcut("\\FRAC"), "Shortcuts should be case-sensitive");
        assertFalse(LaTeXShortcuts.isShortcut("\\Frac"));
    }

    @Test
    public void testEmptyString() {
        assertFalse(LaTeXShortcuts.isShortcut(""));
        assertNull(LaTeXShortcuts.getExpansion(""));
    }

    @Test
    public void testNullString() {
        assertFalse(LaTeXShortcuts.isShortcut(null));
        assertNull(LaTeXShortcuts.getExpansion(null));
    }
}
