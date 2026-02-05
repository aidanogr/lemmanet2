package com.lemmanet.client.ui;

import com.lemmanet.client.Logger;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

/**
 * Status bar UI component
 */
public class StatusBar {
    private HTMLElement statusElement;
    private HTMLElement titleElement;

    /**
     * Initialize the status bar
     */
    public void initialize() {
        Logger.enter("StatusBar", "initialize");
        HTMLDocument document = Window.current().getDocument();
        this.statusElement = document.getElementById("save-status");
        this.titleElement = document.getElementById("note-title");

        if (this.statusElement == null) {
            Logger.warn("StatusBar", "initialize", "Status bar element not found");
        }
        if (this.titleElement == null) {
            Logger.warn("StatusBar", "initialize", "Title element not found");
        }
        Logger.exit("StatusBar", "initialize");
    }

    /**
     * Set the title in the status bar
     */
    public void setTitle(String title) {
        if (titleElement != null) {
            setElementText(titleElement, title);
        }
    }

    /**
     * Show "Saving..." state
     */
    public void setSaving() {
        if (statusElement != null) {
            setElementText(statusElement, "Saving...");
            setClassName(statusElement, "saving");
        }
    }

    /**
     * Show "Saved ✓" state
     */
    public void setSaved() {
        if (statusElement != null) {
            setElementText(statusElement, "Saved ✓");
            setClassName(statusElement, "saved");
        }
    }

    /**
     * Show "Ready" state
     */
    public void setReady() {
        if (statusElement != null) {
            setElementText(statusElement, "Ready");
            setClassName(statusElement, "ready");
        }
    }

    /**
     * Show error state
     */
    public void setError(String message) {
        if (statusElement != null) {
            setElementText(statusElement, "Error: " + message);
            setClassName(statusElement, "error");
        }
    }

    /**
     * Set element text content
     */
    @JSBody(params = {"element", "text"}, script = "element.textContent = text;")
    private static native void setElementText(HTMLElement element, String text);

    /**
     * Set element class name
     */
    @JSBody(params = {"element", "className"}, script = "element.className = className;")
    private static native void setClassName(HTMLElement element, String className);
}
