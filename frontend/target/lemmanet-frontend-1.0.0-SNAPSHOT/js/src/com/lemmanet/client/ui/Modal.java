package com.lemmanet.client.ui;

import com.lemmanet.client.Logger;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.KeyboardEvent;
import org.teavm.jso.dom.html.HTMLElement;

/**
 * Base class for modal dialogs with focus trap and overlay
 */
public abstract class Modal {
    protected HTMLElement overlay;
    protected HTMLElement content;
    protected boolean isOpen = false;
    private HTMLElement previouslyFocused;

    /**
     * Create the modal elements
     */
    protected void createModal() {
        Logger.enter("Modal", "createModal");

        // Create overlay
        overlay = createElement("div");
        addClass(overlay, "modal-overlay");
        setStyle(overlay, "display", "none");

        // Create content container
        content = createElement("div");
        addClass(content, "modal-content");

        // Build modal content (implemented by subclasses)
        buildContent();

        // Add content to overlay
        appendChild(overlay, content);

        // Add event handlers
        setupEventHandlers();

        // Add to body
        appendToBody(overlay);

        Logger.exit("Modal", "createModal");
    }

    /**
     * Build the modal content (to be implemented by subclasses)
     */
    protected abstract void buildContent();

    /**
     * Setup event handlers
     */
    protected void setupEventHandlers() {
        // Close on overlay click
        addEventListener(overlay, "click", (Event evt) -> {
            if (getEventTarget(evt) == overlay) {
                close();
            }
        });

        // Close on Escape key
        addEventListener(overlay, "keydown", (Event evt) -> {
            KeyboardEvent keyEvent = (KeyboardEvent) evt;
            if ("Escape".equals(keyEvent.getKey())) {
                close();
                evt.preventDefault();
            }
        });
    }

    /**
     * Open the modal
     */
    public void open() {
        if (isOpen) {
            return;
        }

        Logger.info("Modal", "open", "Opening modal");

        // Store previously focused element
        previouslyFocused = getActiveElement();

        // Show overlay
        setStyle(overlay, "display", "flex");
        isOpen = true;

        // Focus first focusable element
        onOpen();
    }

    /**
     * Called when modal is opened (to be overridden by subclasses)
     */
    protected void onOpen() {
        // Subclasses can override to set initial focus
    }

    /**
     * Close the modal
     */
    public void close() {
        if (!isOpen) {
            return;
        }

        Logger.info("Modal", "close", "Closing modal");

        // Hide overlay
        setStyle(overlay, "display", "none");
        isOpen = false;

        // Restore focus
        if (previouslyFocused != null) {
            focus(previouslyFocused);
        }

        // Cleanup
        onClose();
    }

    /**
     * Called when modal is closed (to be overridden by subclasses)
     */
    protected void onClose() {
        // Subclasses can override for cleanup
    }

    /**
     * Check if modal is open
     */
    public boolean isOpen() {
        return isOpen;
    }

    // DOM helper methods (JSO bindings)

    @JSBody(params = {"tag"}, script = "return document.createElement(tag);")
    protected static native HTMLElement createElement(String tag);

    @JSBody(params = {"element", "className"}, script = "element.classList.add(className);")
    protected static native void addClass(HTMLElement element, String className);

    @JSBody(params = {"element", "className"}, script = "element.classList.remove(className);")
    protected static native void removeClass(HTMLElement element, String className);

    @JSBody(params = {"parent", "child"}, script = "parent.appendChild(child);")
    protected static native void appendChild(HTMLElement parent, HTMLElement child);

    @JSBody(params = {"element"}, script = "document.body.appendChild(element);")
    protected static native void appendToBody(HTMLElement element);

    @JSBody(params = {"element", "property", "value"}, script = "element.style[property] = value;")
    protected static native void setStyle(HTMLElement element, String property, String value);

    @JSBody(params = {"element", "event", "handler"}, script = "element.addEventListener(event, handler);")
    protected static native void addEventListener(HTMLElement element, String event, org.teavm.jso.dom.events.EventListener<?> handler);

    @JSBody(params = {"event"}, script = "return event.target;")
    protected static native HTMLElement getEventTarget(Event event);

    @JSBody(script = "return document.activeElement;")
    protected static native HTMLElement getActiveElement();

    @JSBody(params = {"element"}, script = "element.focus();")
    protected static native void focus(HTMLElement element);

    @JSBody(params = {"element", "property", "value"}, script = "element[property] = value;")
    protected static native void setProperty(HTMLElement element, String property, String value);

    @JSBody(params = {"element", "property"}, script = "return element[property];")
    protected static native String getProperty(HTMLElement element, String property);
}
