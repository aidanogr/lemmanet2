package com.lemmanet.client.interop.codemirror;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

/**
 * JSO wrapper for CodeMirror 6 EditorView
 */
public interface EditorView extends JSObject {

    /**
     * Get the current document content
     *
     * @return Document text
     */
    @JSBody(script =
        "return this.state.doc.toString();")
    String getValue();

    /**
     * Set the document content
     *
     * @param text New content
     */
    @JSBody(params = {"text"}, script =
        "this.dispatch({" +
        "  changes: { from: 0, to: this.state.doc.length, insert: text }" +
        "});")
    void setValue(String text);

    /**
     * Focus the editor
     */
    @JSBody(script = "this.focus();")
    void focus();

    /**
     * Destroy the editor
     */
    @JSBody(script = "this.destroy();")
    void destroy();

    /**
     * Get the DOM element
     *
     * @return DOM element
     */
    @JSBody(script = "return this.dom;")
    JSObject getDom();
}
