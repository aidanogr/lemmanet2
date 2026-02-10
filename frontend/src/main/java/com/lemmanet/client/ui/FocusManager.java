package com.lemmanet.client.ui;

import com.lemmanet.client.Logger;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.KeyboardEvent;

/**
 * Manages focus switching between tree and editor
 * Ctrl+H - Focus tree
 * Ctrl+L - Focus editor
 * Ctrl+P - Open command palette
 */
public class FocusManager {
    private CommandPalette commandPalette;

    public FocusManager() {
        setupKeyboardHandler();
    }

    /**
     * Set the command palette (called during initialization)
     */
    public void setCommandPalette(CommandPalette palette) {
        this.commandPalette = palette;
    }

    /**
     * Set up global keyboard event handler for focus switching
     */
    private void setupKeyboardHandler() {
        Window.current().getDocument().addEventListener("keydown", (Event evt) -> {
            KeyboardEvent keyEvent = (KeyboardEvent) evt;

            // Check for Ctrl key (or Cmd on Mac)
            boolean isCtrl = keyEvent.isCtrlKey() || keyEvent.isMetaKey();
            if (!isCtrl) {
                return;
            }

            String key = keyEvent.getKey();
            boolean handled = false;

            switch (key) {
                case "h":
                    handled = focusTree();
                    break;
                case "l":
                    handled = focusEditor();
                    break;
                case "p":
                    handled = openCommandPalette();
                    break;
            }

            if (handled) {
                keyEvent.preventDefault();
            }
        });
    }

    /**
     * Focus the tree sidebar
     */
    private boolean focusTree() {
        Logger.enter("FocusManager", "focusTree");
        // Focus the tree container
        focusElement("tree-container");
        Logger.info("FocusManager", "focusTree", "Focused tree sidebar");
        Logger.exit("FocusManager", "focusTree", true);
        return true;
    }

    /**
     * Focus the editor
     */
    private boolean focusEditor() {
        Logger.enter("FocusManager", "focusEditor");
        // Focus CodeMirror editor
        focusCodeMirror();
        Logger.info("FocusManager", "focusEditor", "Focused editor");
        Logger.exit("FocusManager", "focusEditor", true);
        return true;
    }

    /**
     * Open the command palette
     */
    private boolean openCommandPalette() {
        Logger.enter("FocusManager", "openCommandPalette");
        if (commandPalette != null) {
            commandPalette.open();
            Logger.info("FocusManager", "openCommandPalette", "Opened command palette");
            Logger.exit("FocusManager", "openCommandPalette", true);
            return true;
        }
        Logger.warn("FocusManager", "openCommandPalette", "Command palette not initialized");
        Logger.exit("FocusManager", "openCommandPalette", false);
        return false;
    }

    /**
     * Public method to focus the editor (can be called from other components)
     */
    public static void focusEditorStatic() {
        focusCodeMirror();
    }

    /**
     * Public method to focus the tree (can be called from other components)
     */
    public static void focusTreeStatic() {
        focusElement("tree-container");
    }

    // JSO helper methods
    @JSBody(params = {"elementId"}, script =
        "var element = document.getElementById(elementId);" +
        "if (element) {" +
        "  element.focus();" +
        "  return true;" +
        "}" +
        "return false;")
    private static native boolean focusElement(String elementId);

    @JSBody(script =
        "var cmEditor = document.querySelector('.cm-content');" +
        "if (cmEditor) {" +
        "  cmEditor.focus();" +
        "  return true;" +
        "}" +
        "return false;")
    private static native boolean focusCodeMirror();
}
