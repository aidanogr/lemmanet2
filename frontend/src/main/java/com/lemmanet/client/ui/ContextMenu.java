package com.lemmanet.client.ui;

import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.MouseEvent;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Context menu component for tree nodes
 */
public class ContextMenu {
    private static final String MENU_ID = "context-menu";
    private HTMLElement menuElement;
    private boolean isVisible = false;

    public ContextMenu() {
        createMenuElement();
        setupGlobalClickHandler();
    }

    /**
     * Create the context menu DOM element
     */
    private void createMenuElement() {
        HTMLDocument document = Window.current().getDocument();

        // Create menu container
        menuElement = createElement("div");
        menuElement.setAttribute("id", MENU_ID);
        menuElement.setAttribute("class", "context-menu");
        setStyle(menuElement, "display", "none");

        document.getBody().appendChild(menuElement);
    }

    /**
     * Show context menu at position with given items
     */
    public void show(int x, int y, List<MenuItem> items) {
        // Clear previous items
        setInnerHTML(menuElement, "");

        // Add menu items
        for (MenuItem item : items) {
            HTMLElement itemElement = createMenuItem(item);
            menuElement.appendChild(itemElement);
        }

        // Position and show menu
        setStyle(menuElement, "left", x + "px");
        setStyle(menuElement, "top", y + "px");
        setStyle(menuElement, "display", "block");
        isVisible = true;
    }

    /**
     * Hide the context menu
     */
    public void hide() {
        setStyle(menuElement, "display", "none");
        isVisible = false;
    }

    /**
     * Check if menu is visible
     */
    public boolean isVisible() {
        return isVisible;
    }

    /**
     * Create a menu item element
     */
    private HTMLElement createMenuItem(MenuItem item) {
        HTMLElement div = createElement("div");
        div.setAttribute("class", "context-menu-item");

        if (item.isDivider()) {
            div.setAttribute("class", "context-menu-divider");
            return div;
        }

        if (item.isDisabled()) {
            div.setAttribute("class", "context-menu-item disabled");
        }

        // Set text content
        setInnerHTML(div, escapeHtml(item.getLabel()));

        // Add click handler if not disabled
        if (!item.isDisabled()) {
            addEventListener(div, "click", (ClickHandler) () -> {
                hide();
                if (item.getAction() != null) {
                    item.getAction().run();
                }
            });
        }

        return div;
    }

    /**
     * Set up global click handler to hide menu when clicking outside
     */
    private void setupGlobalClickHandler() {
        Window.current().getDocument().addEventListener("click", (Event evt) -> {
            if (isVisible) {
                hide();
            }
        });

        // Prevent menu from hiding when clicking inside it
        menuElement.addEventListener("click", (Event evt) -> {
            evt.stopPropagation();
        });
    }

    /**
     * Menu item class
     */
    public static class MenuItem {
        private String label;
        private Runnable action;
        private boolean disabled;
        private boolean divider;

        public MenuItem(String label, Runnable action) {
            this.label = label;
            this.action = action;
            this.disabled = false;
            this.divider = false;
        }

        public static MenuItem divider() {
            MenuItem item = new MenuItem("", null);
            item.divider = true;
            return item;
        }

        public MenuItem disabled() {
            this.disabled = true;
            return this;
        }

        public String getLabel() {
            return label;
        }

        public Runnable getAction() {
            return action;
        }

        public boolean isDisabled() {
            return disabled;
        }

        public boolean isDivider() {
            return divider;
        }
    }

    /**
     * Event handler functor
     */
    @org.teavm.jso.JSFunctor
    public interface ClickHandler extends org.teavm.jso.JSObject {
        void onClick();
    }

    // JSO helper methods
    @JSBody(params = {"tagName"}, script = "return document.createElement(tagName);")
    private static native HTMLElement createElement(String tagName);

    @JSBody(params = {"element", "html"}, script = "element.innerHTML = html;")
    private static native void setInnerHTML(HTMLElement element, String html);

    @JSBody(params = {"element", "property", "value"}, script = "element.style[property] = value;")
    private static native void setStyle(HTMLElement element, String property, String value);

    @JSBody(params = {"element", "event", "handler"}, script =
        "element.addEventListener(event, handler);")
    private static native void addEventListener(HTMLElement element, String event, ClickHandler handler);

    @JSBody(params = {"text"}, script =
        "return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');")
    private static native String escapeHtml(String text);
}
