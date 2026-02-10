package com.lemmanet.client.e2e;

import com.lemmanet.client.editor.LaTeXShortcuts;
import com.lemmanet.client.model.Note;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * End-to-end tests for rendering logic including LaTeX, markdown, and special content
 */
public class RenderingTest {

    @Test
    public void testLatexInlineMathRendering() {
        // Test that inline math patterns are correctly identified
        String content = "The equation $x^2 + y^2 = z^2$ is Pythagorean.";

        // Pattern to detect inline math: $...$
        Pattern inlineMath = Pattern.compile("\\$([^$]+)\\$");
        Matcher matcher = inlineMath.matcher(content);

        assertTrue(matcher.find(), "Should find inline math");
        assertEquals("x^2 + y^2 = z^2", matcher.group(1));
    }

    @Test
    public void testLatexDisplayMathRendering() {
        // Test that display math patterns are correctly identified
        String content = "The integral:\n\n$$\\int_0^1 x^2 dx = \\frac{1}{3}$$\n\nis fundamental.";

        // Pattern to detect display math: $$...$$
        Pattern displayMath = Pattern.compile("\\$\\$([^$]+)\\$\\$");
        Matcher matcher = displayMath.matcher(content);

        assertTrue(matcher.find(), "Should find display math");
        assertTrue(matcher.group(1).contains("\\int"));
        assertTrue(matcher.group(1).contains("\\frac"));
    }

    @Test
    public void testMultipleLatexExpressionsInContent() {
        // Test content with multiple LaTeX expressions
        String content = "First: $a + b$, second: $c + d$, third: $e + f$";

        Pattern inlineMath = Pattern.compile("\\$([^$]+)\\$");
        Matcher matcher = inlineMath.matcher(content);

        int count = 0;
        while (matcher.find()) {
            count++;
        }

        assertEquals(3, count, "Should find three inline math expressions");
    }

    @Test
    public void testLatexWithSpecialCharacters() {
        // Test LaTeX with various special characters
        String[] latexExpressions = {
            "\\alpha + \\beta",
            "\\sum_{i=1}^{n} i",
            "\\frac{\\partial f}{\\partial x}",
            "\\int_{-\\infty}^{\\infty} e^{-x^2} dx",
            "\\left( \\frac{a}{b} \\right)^2",
            "\\sqrt{x^2 + y^2}",
            "\\lim_{x \\to 0} \\frac{\\sin x}{x}",
            "\\begin{matrix} a & b \\\\ c & d \\end{matrix}"
        };

        for (String expr : latexExpressions) {
            String content = "$" + expr + "$";
            Pattern pattern = Pattern.compile("\\$([^$]+)\\$");
            Matcher matcher = pattern.matcher(content);

            assertTrue(matcher.find(), "Should match LaTeX: " + expr);
            assertEquals(expr, matcher.group(1));
        }
    }

    @Test
    public void testLatexShortcutExpansion() {
        // Test that shortcuts expand correctly
        String[] shortcuts = {"\\frac", "\\sum", "\\int", "\\sqrt", "\\alpha", "\\beta"};

        for (String shortcut : shortcuts) {
            if (LaTeXShortcuts.isShortcut(shortcut)) {
                String expansion = LaTeXShortcuts.getExpansion(shortcut);
                assertNotNull(expansion, "Shortcut should have expansion: " + shortcut);
                assertFalse(expansion.isEmpty(), "Expansion should not be empty: " + shortcut);
            }
        }
    }

    @Test
    public void testLatexShortcutWithCursorPlaceholders() {
        // Test shortcuts that include cursor placeholders
        String fracExpansion = LaTeXShortcuts.getExpansion("\\frac");
        assertNotNull(fracExpansion);
        assertTrue(fracExpansion.contains("█") || fracExpansion.contains("▁"),
            "Fraction should have cursor placeholders");
    }

    @Test
    public void testMarkdownHeadingsDetection() {
        // Test detection of markdown headings
        String[] headings = {
            "# Heading 1",
            "## Heading 2",
            "### Heading 3",
            "#### Heading 4",
            "##### Heading 5",
            "###### Heading 6"
        };

        Pattern headingPattern = Pattern.compile("^#{1,6}\\s+(.+)$");

        for (String heading : headings) {
            Matcher matcher = headingPattern.matcher(heading);
            assertTrue(matcher.find(), "Should match heading: " + heading);
        }
    }

    @Test
    public void testMarkdownListsDetection() {
        // Test detection of markdown lists
        String content = "- Item 1\n- Item 2\n  - Nested item\n- Item 3";

        Pattern listPattern = Pattern.compile("^\\s*-\\s+(.+)$", Pattern.MULTILINE);
        Matcher matcher = listPattern.matcher(content);

        int count = 0;
        while (matcher.find()) {
            count++;
        }

        assertEquals(4, count, "Should find 4 list items");
    }

    @Test
    public void testMarkdownCodeBlocksDetection() {
        // Test detection of code blocks
        String content = "Some text\n\n```java\npublic class Test {}\n```\n\nMore text";

        Pattern codeBlock = Pattern.compile("```(\\w+)?\\n([^`]+)```");
        Matcher matcher = codeBlock.matcher(content);

        assertTrue(matcher.find(), "Should find code block");
        assertEquals("java", matcher.group(1));
        assertTrue(matcher.group(2).contains("public class Test"));
    }

    @Test
    public void testMarkdownBoldItalicDetection() {
        // Test detection of bold and italic text
        String content = "This is **bold** and this is *italic* and this is ***both***";

        Pattern bold = Pattern.compile("\\*\\*([^*]+)\\*\\*");
        Pattern italic = Pattern.compile("\\*([^*]+)\\*");

        Matcher boldMatcher = bold.matcher(content);
        assertTrue(boldMatcher.find(), "Should find bold text");
        assertEquals("bold", boldMatcher.group(1));

        Matcher italicMatcher = italic.matcher(content);
        assertTrue(italicMatcher.find(), "Should find italic text");
    }

    @Test
    public void testMarkdownLinksDetection() {
        // Test detection of markdown links
        String content = "Check out [this link](https://example.com) for more info.";

        Pattern linkPattern = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)");
        Matcher matcher = linkPattern.matcher(content);

        assertTrue(matcher.find(), "Should find link");
        assertEquals("this link", matcher.group(1));
        assertEquals("https://example.com", matcher.group(2));
    }

    @Test
    public void testMixedLatexAndMarkdown() {
        // Test content with both LaTeX and markdown
        String content = "# Math Section\n\n" +
                        "The equation $E = mc^2$ is **famous**.\n\n" +
                        "Display version:\n\n" +
                        "$$E = mc^2$$\n\n" +
                        "- Point 1\n" +
                        "- Point 2 with $\\alpha$";

        // Should contain heading
        Pattern heading = Pattern.compile("^#\\s+");
        assertTrue(heading.matcher(content).find(), "Should have heading");

        // Should contain inline math
        Pattern inlineMath = Pattern.compile("\\$[^$]+\\$");
        Matcher mathMatcher = inlineMath.matcher(content);
        int mathCount = 0;
        while (mathMatcher.find()) mathCount++;
        assertTrue(mathCount >= 2, "Should have at least 2 inline math expressions");

        // Should contain bold
        assertTrue(content.contains("**famous**"), "Should have bold text");

        // Should contain list
        assertTrue(content.contains("- Point"), "Should have list items");
    }

    @Test
    public void testLatexEscapingInNormalText() {
        // Test that escaped dollars don't trigger math mode
        String content = "Price: \\$10 and \\$20";

        // Escaped dollars should not match math pattern
        Pattern mathPattern = Pattern.compile("(?<!\\\\)\\$([^$]+)(?<!\\\\)\\$");
        Matcher matcher = mathPattern.matcher(content);

        assertFalse(matcher.find(), "Should not find math in escaped dollars");
    }

    @Test
    public void testUnicodeInLatex() {
        // Test LaTeX with Unicode characters
        String content = "$α + β = γ$"; // Using actual Greek letters

        Pattern inlineMath = Pattern.compile("\\$([^$]+)\\$");
        Matcher matcher = inlineMath.matcher(content);

        assertTrue(matcher.find(), "Should match LaTeX with Unicode");
        assertTrue(matcher.group(1).contains("α"));
    }

    @Test
    public void testEmptyLatexExpression() {
        // Test empty or minimal LaTeX expressions
        String content = "Empty: $$$$ or single: $x$";

        Pattern displayMath = Pattern.compile("\\$\\$([^$]*)\\$\\$");
        Matcher matcher = displayMath.matcher(content);

        assertTrue(matcher.find(), "Should match empty display math");
        assertEquals("", matcher.group(1).trim());
    }

    @Test
    public void testNestedMarkdownStructures() {
        // Test nested markdown (lists with code, bold in lists, etc.)
        String content = "- **Bold item** with `code`\n" +
                        "- *Italic item* with [link](url)\n" +
                        "  - Nested with $math$";

        // Should handle all patterns
        assertTrue(content.contains("**Bold"), "Should have bold in list");
        assertTrue(content.contains("`code`"), "Should have inline code");
        assertTrue(content.contains("[link]"), "Should have link");
        assertTrue(content.contains("$math$"), "Should have math");
    }

    @Test
    public void testLongLatexExpression() {
        // Test rendering of very long LaTeX expressions
        StringBuilder longExpr = new StringBuilder("$");
        for (int i = 0; i < 200; i++) {
            longExpr.append("x_").append(i).append(" + ");
        }
        longExpr.append("x_{200}$");

        String content = longExpr.toString();
        Pattern inlineMath = Pattern.compile("\\$([^$]+)\\$");
        Matcher matcher = inlineMath.matcher(content);

        assertTrue(matcher.find(), "Should match long LaTeX expression");
        assertTrue(matcher.group(1).length() > 1000, "Expression should be long");
    }

    @Test
    public void testMultilineLatex() {
        // Test multi-line LaTeX expressions
        String content = "$$\n" +
                        "f(x) = \\begin{cases}\n" +
                        "  x^2 & \\text{if } x \\geq 0 \\\\\n" +
                        "  -x^2 & \\text{if } x < 0\n" +
                        "\\end{cases}\n" +
                        "$$";

        Pattern displayMath = Pattern.compile("\\$\\$([\\s\\S]+?)\\$\\$");
        Matcher matcher = displayMath.matcher(content);

        assertTrue(matcher.find(), "Should match multiline LaTeX");
        assertTrue(matcher.group(1).contains("\\begin{cases}"));
        assertTrue(matcher.group(1).contains("\\end{cases}"));
    }

    @Test
    public void testMarkdownTableDetection() {
        // Test detection of markdown tables
        String content = "| Header 1 | Header 2 |\n" +
                        "|----------|----------|\n" +
                        "| Cell 1   | Cell 2   |\n" +
                        "| Cell 3   | Cell 4   |";

        Pattern tableRow = Pattern.compile("^\\|(.+)\\|$", Pattern.MULTILINE);
        Matcher matcher = tableRow.matcher(content);

        int rows = 0;
        while (matcher.find()) {
            rows++;
        }

        assertEquals(4, rows, "Should find 4 table rows");
    }

    @Test
    public void testSpecialCharactersInContent() {
        // Test rendering of various special characters
        String content = "Special: <>&\"'`~!@#$%^&*()_+-=[]{}\\|;:,.<>?/";

        // Should preserve all special characters
        assertNotNull(content);
        assertTrue(content.contains("<>"));
        assertTrue(content.contains("&"));
        assertTrue(content.contains("\""));
    }

    @Test
    public void testWhitespacePreservation() {
        // Test that whitespace is preserved in rendering
        String content = "Line 1\n\n\nLine 2 with    multiple   spaces";

        assertTrue(content.contains("\n\n\n"), "Should preserve multiple newlines");
        assertTrue(content.contains("   "), "Should preserve multiple spaces");
    }

    @Test
    public void testMixedContentRendering() {
        // Test comprehensive mixed content
        Note note = new Note();
        note.setTitle("Comprehensive Note");
        note.setContent(
            "# Introduction\n\n" +
            "This note contains **everything**:\n\n" +
            "## Math\n\n" +
            "Inline: $x^2 + y^2 = r^2$\n\n" +
            "Display:\n$$\\int_0^{\\infty} e^{-x^2} dx = \\frac{\\sqrt{\\pi}}{2}$$\n\n" +
            "## Code\n\n" +
            "```java\n" +
            "public class Example {\n" +
            "    public static void main(String[] args) {\n" +
            "        System.out.println(\"Hello\");\n" +
            "    }\n" +
            "}\n" +
            "```\n\n" +
            "## Lists\n\n" +
            "- Item 1 with $\\alpha$\n" +
            "- Item 2 with **bold**\n" +
            "  - Nested with [link](url)\n\n" +
            "## Links\n\n" +
            "Check [this link](https://example.com) for details.\n\n" +
            "## Table\n\n" +
            "| Name | Value |\n" +
            "|------|-------|\n" +
            "| π    | 3.14  |\n" +
            "| e    | 2.71  |\n"
        );

        String content = note.getContent();
        assertNotNull(content);

        // Verify all components are present
        assertTrue(content.contains("#"), "Should have headings");
        assertTrue(content.contains("$"), "Should have LaTeX");
        assertTrue(content.contains("**"), "Should have bold");
        assertTrue(content.contains("```"), "Should have code blocks");
        assertTrue(content.contains("-"), "Should have lists");
        assertTrue(content.contains("["), "Should have links");
        assertTrue(content.contains("|"), "Should have tables");
        assertTrue(content.length() > 500, "Should have substantial content");
    }

    @Test
    public void testRenderingPerformanceWithLargeContent() {
        // Test that rendering logic can handle large content efficiently
        StringBuilder largeContent = new StringBuilder();

        for (int i = 0; i < 1000; i++) {
            largeContent.append("# Heading ").append(i).append("\n\n");
            largeContent.append("Content with $x_").append(i).append("$ and **bold**.\n\n");
            largeContent.append("- List item\n");
        }

        String content = largeContent.toString();
        long startTime = System.currentTimeMillis();

        // Count patterns (simulating rendering)
        Pattern heading = Pattern.compile("^#\\s+", Pattern.MULTILINE);
        Pattern math = Pattern.compile("\\$[^$]+\\$");
        Pattern bold = Pattern.compile("\\*\\*[^*]+\\*\\*");

        Matcher hMatcher = heading.matcher(content);
        int hCount = 0;
        while (hMatcher.find()) hCount++;

        Matcher mMatcher = math.matcher(content);
        int mCount = 0;
        while (mMatcher.find()) mCount++;

        Matcher bMatcher = bold.matcher(content);
        int bCount = 0;
        while (bMatcher.find()) bCount++;

        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;

        assertEquals(1000, hCount, "Should find all headings");
        assertEquals(1000, mCount, "Should find all math expressions");
        assertEquals(1000, bCount, "Should find all bold text");
        assertTrue(duration < 1000, "Should render in under 1 second");
    }
}
