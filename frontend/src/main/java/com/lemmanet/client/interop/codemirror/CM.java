package com.lemmanet.client.interop.codemirror;

import org.teavm.jso.JSBody;

/**
 * Helper class for CodeMirror static methods
 */
public class CM {
    /**
     * Create a new editor view
     *
     * @param config Editor configuration
     * @return EditorView instance
     */
    @JSBody(params = {"config"}, script =
        "return new window.CM.EditorView(config);")
    public static native EditorView createEditorView(EditorConfig config);

    /**
     * Create editor configuration
     *
     * @param parent Parent DOM element
     * @param doc Initial document content
     * @param extensions Array of extensions
     * @return EditorConfig instance
     */
    @JSBody(params = {"parent", "doc", "extensions"}, script =
        "return {" +
        "  parent: parent," +
        "  doc: doc," +
        "  extensions: extensions" +
        "};")
    public static native EditorConfig createConfig(
        org.teavm.jso.dom.html.HTMLElement parent,
        String doc,
        org.teavm.jso.core.JSArray<org.teavm.jso.JSObject> extensions);
}
