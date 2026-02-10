package com.lemmanet.client.interop.katex;

import org.teavm.jso.JSBody;

/**
 * JSO wrapper for KaTeX library
 */
public class KaTeX {

    /**
     * Render LaTeX to HTML string
     *
     * @param latex LaTeX string to render
     * @param displayMode Whether to use display mode (block) or inline mode
     * @return HTML string
     */
    @JSBody(params = {"latex", "displayMode"}, script =
        "try {" +
        "  return katex.renderToString(latex, {" +
        "    displayMode: displayMode," +
        "    throwOnError: false," +
        "    output: 'html'" +
        "  });" +
        "} catch (e) {" +
        "  return '<span style=\"color: red;\">Error: ' + e.message + '</span>';" +
        "}")
    public static native String renderToString(String latex, boolean displayMode);

    /**
     * Check if KaTeX is loaded
     */
    @JSBody(script = "return typeof katex !== 'undefined';")
    public static native boolean isLoaded();
}
