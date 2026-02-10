package com.lemmanet.client.interop.codemirror;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.JSFunctor;

/**
 * Helper class for CodeMirror 6 extensions
 */
public class Extensions {

    /**
     * Get basic setup extension (line numbers, history, etc.)
     *
     * @return Basic setup extension
     */
    @JSBody(script = "return window.CM.basicSetup;")
    public static native JSObject basicSetup();

    /**
     * Get vim mode extension
     *
     * @return Vim extension
     */
    @JSBody(script = "return window.CM.vim();")
    public static native JSObject vim();

    /**
     * Get markdown language extension
     *
     * @return Markdown extension
     */
    @JSBody(script = "return window.CM.markdown();")
    public static native JSObject markdown();

    /**
     * Get LaTeX rendering extension
     *
     * @return LaTeX extension
     */
    @JSBody(script = "return window.CM.latexExtension();")
    public static native JSObject latex();

    /**
     * Create an update listener extension
     *
     * @param callback Callback for content changes
     * @return Update listener extension
     */
    @JSBody(params = {"callback"}, script =
        "return window.CM.EditorView.updateListener.of((update) => {" +
        "  if (update.docChanged) {" +
        "    callback();" +
        "  }" +
        "});")
    public static native JSObject updateListener(UpdateCallback callback);

    /**
     * Merge multiple extension arrays
     *
     * @param arrays Arrays to merge
     * @return Combined array
     */
    @JSBody(params = {"arrays"}, script =
        "return [].concat.apply([], arrays);")
    public static native JSArray<JSObject> merge(JSArray<JSArray<JSObject>> arrays);

    /**
     * Callback for editor updates
     */
    @JSFunctor
    public interface UpdateCallback extends JSObject {
        void onUpdate();
    }
}
