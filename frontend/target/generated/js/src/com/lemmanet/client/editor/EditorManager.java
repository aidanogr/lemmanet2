package com.lemmanet.client.editor;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

import com.lemmanet.client.AppUtilities;
import com.lemmanet.client.Logger;
import com.lemmanet.client.JS_Utils;
import com.lemmanet.client.interop.codemirror.CM;
import com.lemmanet.client.interop.codemirror.EditorConfig;
import com.lemmanet.client.interop.codemirror.EditorView;
import com.lemmanet.client.interop.codemirror.Extensions;
import com.lemmanet.client.model.Note;

/**
 * Manager for CodeMirror editor
 */
public class EditorManager {
    private EditorView editorView;
    private Note currentNote;
    private Runnable onContentChange;
    private HTMLElement titleElement;
    private Runnable onNoteLoaded;

    /**
     * Instantiates CodeMirror Editor.
     * Does NOT automatically instantiate onContentChange listener.
     */
    public EditorManager(String containerId) {
        Logger.enter("EditorManager", "constructor");
    	HTMLDocument document = Window.current().getDocument();
        HTMLElement container = document.getElementById(containerId);
        this.titleElement = document.getElementById("note-title");

        if (container == null) {
            Logger.error("EditorManager", "constructor", "Editor container not found: " + containerId);
            JS_Utils.crashGracefully("Fatal error: Editor container not found. Please reach out to aidan@ogradytech.com with details of your crash.");
        }

        // Wait for CodeMirror to be ready
        waitForCodeMirror(() -> {
            // Create extensions array
            JSArray<JSObject> extensions = createJSArray();
            extensions.push(Extensions.basicSetup());
            extensions.push(Extensions.vim());
            extensions.push(Extensions.markdown());
            extensions.push(Extensions.latex());
            extensions.push(Extensions.updateListener(() -> {
                if (this.onContentChange != null) {
                    this.onContentChange.run();
                }
            }));

            // Create editor config
            EditorConfig config = CM.createConfig(container, "", extensions);

            // Create editor view
            this.editorView = CM.createEditorView(config);

            Logger.info("EditorManager", "constructor", "CodeMirror editor initialized with vim mode");

            // Focus editor
            this.editorView.focus();
            Logger.exit("EditorManager", "constructor");
        });
    }

    /**
     * @param onContentChange Callback when content changes
     */
    public void setOnContentChange(Runnable onContentChange) {
        this.onContentChange = onContentChange;
    }

    /**
     * @param onNoteLoaded Callback when a note is loaded
     */
    public void setOnNoteLoaded(Runnable onNoteLoaded) {
        this.onNoteLoaded = onNoteLoaded;
    }

    /**
     * Load a note into the editor
     */
    public void loadNote(Note note) {
        Logger.enter("EditorManager", "loadNote");
        this.currentNote = note;

        if (this.editorView != null) {
            String content = note.getContent() != null ? note.getContent() : "";
            this.editorView.setValue(content);
            Logger.info("EditorManager", "loadNote", "Loaded note: " + note.getTitle());
        }

        // Update title in status bar
        if (this.titleElement != null) {
            String title = note.getTitle() != null ? note.getTitle() : "Untitled";
            setElementText(this.titleElement, title);
        }

        AppUtilities.setMRUNoteSetting(note);

        // Trigger onNoteLoaded callback
        if (this.onNoteLoaded != null) {
            this.onNoteLoaded.run();
        }

        Logger.exit("EditorManager", "loadNote");
    }

    /**
     * Get the current note
     */
    public Note getCurrentNote() {
        return currentNote;
    }

    /**
     * Get current editor content
     */
    public String getContent() {
        if (this.editorView != null) {
            return this.editorView.getValue();
        }
        return "";
    }

    /**
     * Load content into editor (for undo/redo)
     */
    public void loadContent(String content) {
        if (this.editorView != null) {
            this.editorView.setValue(content != null ? content : "");
        }
    }

    /**
     * Destroy the editor
     */
    public void destroy() {
        if (this.editorView != null) {
            this.editorView.destroy();
            this.editorView = null;
        }
    }

    /**
     * Wait for CodeMirror to load
     */
    private void waitForCodeMirror(Runnable callback) {
        if (isCodeMirrorReady()) {
            callback.run();
        } else {
            // Listen for codemirror-ready event
            Window.current().addEventListener("codemirror-ready", evt -> {
                callback.run();
            });
        }
    }

    /**
     * Check if CodeMirror is loaded
     */
    @JSBody(script = "return typeof window.CM !== 'undefined' && typeof window.CM.EditorView !== 'undefined';")
    private static native boolean isCodeMirrorReady();

    /**
     * Create a JavaScript array
     */
    @JSBody(script = "return [];")
    private static native JSArray<JSObject> createJSArray();

    /**
     * Set element text content
     */
    @JSBody(params = {"element", "text"}, script = "element.textContent = text;")
    private static native void setElementText(HTMLElement element, String text);
}
