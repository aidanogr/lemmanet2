package com.lemmanet.client.ui;

import com.lemmanet.client.Logger;
import com.lemmanet.client.ui.commands.Command;
import com.lemmanet.client.ui.commands.CommandRegistry;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;
import org.teavm.jso.core.JSArray;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.KeyboardEvent;
import org.teavm.jso.dom.html.HTMLElement;

import java.util.List;

/**
 * Command Palette with fuzzy search
 * Opens with Ctrl+P
 */
public class CommandPalette extends Modal {
    private final CommandRegistry commandRegistry;
    private HTMLElement input;
    private HTMLElement list;
    private List<Command> filteredCommands;
    private int selectedIndex = 0;

    public CommandPalette(CommandRegistry commandRegistry) {
        this.commandRegistry = commandRegistry;
        createModal();
    }

    @Override
    protected void buildContent() {
        Logger.enter("CommandPalette", "buildContent");

        // Create input
        input = createElement("input");
        addClass(input, "command-palette-input");
        setProperty(input, "placeholder", "Type a command...");
        setProperty(input, "type", "text");
        appendChild(content, input);

        // Create list container
        list = createElement("div");
        addClass(list, "command-palette-list");
        appendChild(content, list);

        // Setup input handlers
        addEventListener(input, "input", (Event evt) -> {
            handleInput();
        });

        addEventListener(input, "keydown", (Event evt) -> {
            KeyboardEvent keyEvent = (KeyboardEvent) evt;
            handleKeydown(keyEvent);
        });

        Logger.exit("CommandPalette", "buildContent");
    }

    @Override
    protected void onOpen() {
        Logger.info("CommandPalette", "onOpen", "Opening command palette");

        // Clear input
        setProperty(input, "value", "");

        // Reset selection
        selectedIndex = 0;

        // Render all commands
        filteredCommands = commandRegistry.getEnabledCommands();
        renderCommands();

        // Focus input
        focus(input);
    }

    @Override
    protected void onClose() {
        Logger.info("CommandPalette", "onClose", "Closing command palette");
        // Clear input
        setProperty(input, "value", "");
    }

    /**
     * Handle input changes
     */
    private void handleInput() {
        String query = getProperty(input, "value");

        if (query == null || query.trim().isEmpty()) {
            // Show all commands
            filteredCommands = commandRegistry.getEnabledCommands();
        } else {
            // Fuzzy search
            filteredCommands = fuzzySearch(query, commandRegistry.getEnabledCommands());
        }

        selectedIndex = 0;
        renderCommands();
    }

    /**
     * Handle keyboard navigation
     */
    private void handleKeydown(KeyboardEvent event) {
        String key = event.getKey();

        switch (key) {
            case "ArrowDown":
                event.preventDefault();
                if (selectedIndex < filteredCommands.size() - 1) {
                    selectedIndex++;
                    renderCommands();
                }
                break;

            case "ArrowUp":
                event.preventDefault();
                if (selectedIndex > 0) {
                    selectedIndex--;
                    renderCommands();
                }
                break;

            case "Enter":
                event.preventDefault();
                executeSelected();
                break;

            case "Escape":
                // Let the parent modal handle escape
                break;
        }
    }

    /**
     * Execute the selected command
     */
    private void executeSelected() {
        if (filteredCommands != null && selectedIndex >= 0 && selectedIndex < filteredCommands.size()) {
            Command command = filteredCommands.get(selectedIndex);
            Logger.info("CommandPalette", "executeSelected", "Executing: " + command.getLabel());
            close();
            command.execute();
        }
    }

    /**
     * Render the command list
     */
    private void renderCommands() {
        Logger.enter("CommandPalette", "renderCommands");

        // Clear list
        setInnerHTML(list, "");

        if (filteredCommands == null || filteredCommands.isEmpty()) {
            // Show empty state
            HTMLElement empty = createElement("div");
            addClass(empty, "command-palette-empty");
            setInnerHTML(empty, "No commands found");
            appendChild(list, empty);
        } else {
            // Render commands
            for (int i = 0; i < filteredCommands.size(); i++) {
                Command command = filteredCommands.get(i);
                HTMLElement item = createCommandItem(command, i == selectedIndex);

                // Store index for click handler
                final int index = i;
                addEventListener(item, "click", (Event evt) -> {
                    selectedIndex = index;
                    executeSelected();
                });

                appendChild(list, item);
            }
        }

        Logger.exit("CommandPalette", "renderCommands");
    }

    /**
     * Create a command item element
     */
    private HTMLElement createCommandItem(Command command, boolean selected) {
        HTMLElement item = createElement("div");
        addClass(item, "command-palette-item");
        if (selected) {
            addClass(item, "selected");
        }

        // Label
        HTMLElement label = createElement("div");
        addClass(label, "command-palette-item-label");
        setInnerHTML(label, command.getLabel());
        appendChild(item, label);

        // Shortcut (if available)
        String shortcut = command.getShortcut();
        if (shortcut != null && !shortcut.isEmpty()) {
            HTMLElement shortcutEl = createElement("div");
            addClass(shortcutEl, "command-palette-item-shortcut");
            setInnerHTML(shortcutEl, shortcut);
            appendChild(item, shortcutEl);
        }

        return item;
    }

    /**
     * Fuzzy search using Fuse.js
     */
    private List<Command> fuzzySearch(String query, List<Command> commands) {
        Logger.enter("CommandPalette", "fuzzySearch");

        // Convert commands to JS array
        JSArray<JSObject> items = createJSArray();
        for (Command cmd : commands) {
            JSObject item = createSearchItem(cmd.getLabel(), cmd.getDescription());
            pushToArray(items, item);
        }

        // Perform fuzzy search
        JSArray<JSObject> results = performFuzzySearch(query, items);

        // Convert results back to Command list
        java.util.ArrayList<Command> filtered = new java.util.ArrayList<>();
        for (int i = 0; i < getArrayLength(results); i++) {
            JSObject result = getArrayItem(results, i);
            int originalIndex = getResultIndex(result);
            if (originalIndex >= 0 && originalIndex < commands.size()) {
                filtered.add(commands.get(originalIndex));
            }
        }

        Logger.exit("CommandPalette", "fuzzySearch");
        return filtered;
    }

    // JSO helper methods for fuzzy search

    @JSBody(script = "return [];")
    private static native JSArray<JSObject> createJSArray();

    @JSBody(params = {"label", "description"}, script =
        "return { label: label, description: description };")
    private static native JSObject createSearchItem(String label, String description);

    @JSBody(params = {"array", "item"}, script = "array.push(item);")
    private static native void pushToArray(JSArray<JSObject> array, JSObject item);

    @JSBody(params = {"query", "items"}, script =
        "var fuse = new Fuse(items, {" +
        "  keys: ['label', 'description']," +
        "  threshold: 0.4," +
        "  includeScore: true" +
        "});" +
        "var results = fuse.search(query);" +
        "return results.map(function(r, idx) {" +
        "  return { index: items.indexOf(r.item), score: r.score };" +
        "});")
    private static native JSArray<JSObject> performFuzzySearch(String query, JSArray<JSObject> items);

    @JSBody(params = {"array"}, script = "return array.length;")
    private static native int getArrayLength(JSArray<JSObject> array);

    @JSBody(params = {"array", "index"}, script = "return array[index];")
    private static native JSObject getArrayItem(JSArray<JSObject> array, int index);

    @JSBody(params = {"result"}, script = "return result.index;")
    private static native int getResultIndex(JSObject result);

    @JSBody(params = {"element", "html"}, script = "element.innerHTML = html;")
    private static native void setInnerHTML(HTMLElement element, String html);
}
