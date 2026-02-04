package com.lemmanet.client.ui;

import com.lemmanet.client.Utils;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

/**
 * Status bar UI component
 */
public class StatusBar {
    private HTMLElement statusElement;

    /**
     * Initialize the status bar
     */
    public void initialize() {
        HTMLDocument document = Window.current().getDocument();
        this.statusElement = document.getElementById("save-status");

        if (this.statusElement == null) {
            Utils.log("Warning: Status bar element not found");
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
