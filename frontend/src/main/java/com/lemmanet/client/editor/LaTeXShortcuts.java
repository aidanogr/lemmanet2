package com.lemmanet.client.editor;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry of LaTeX shortcuts and their expansions
 * Placeholders: █ for cursor position, ▁ for tab stops
 */
public class LaTeXShortcuts {
    private static final Map<String, String> shortcuts = new HashMap<>();

    static {
        // Fraction
        shortcuts.put("\\frac", "\\frac{█}{▁}");

        // Summation
        shortcuts.put("\\sum", "\\sum_{█}^{▁}");

        // Integral
        shortcuts.put("\\int", "\\int_{█}^{▁}");

        // Square root
        shortcuts.put("\\sqrt", "\\sqrt{█}");

        // Binomial
        shortcuts.put("\\binom", "\\binom{█}{▁}");

        // Limits
        shortcuts.put("\\lim", "\\lim_{█}");

        // Product
        shortcuts.put("\\prod", "\\prod_{█}^{▁}");

        // Partial derivative
        shortcuts.put("\\frac{\\partial", "\\frac{\\partial █}{\\partial ▁}");
    }

    /**
     * Check if a string is a LaTeX shortcut
     */
    public static boolean isShortcut(String text) {
        return shortcuts.containsKey(text);
    }

    /**
     * Get the expansion for a shortcut
     */
    public static String getExpansion(String shortcut) {
        return shortcuts.get(shortcut);
    }

    /**
     * Get all shortcuts
     */
    public static Map<String, String> getAllShortcuts() {
        return new HashMap<>(shortcuts);
    }
}
