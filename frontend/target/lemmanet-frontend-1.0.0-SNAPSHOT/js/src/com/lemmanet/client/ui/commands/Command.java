package com.lemmanet.client.ui.commands;

/**
 * Interface for command palette commands
 */
public interface Command {
    /**
     * Get the command label (displayed in palette)
     */
    String getLabel();

    /**
     * Get the command description (for search/tooltips)
     */
    String getDescription();

    /**
     * Get the keyboard shortcut (e.g., "Ctrl+P")
     */
    String getShortcut();

    /**
     * Execute the command
     */
    void execute();

    /**
     * Check if the command is currently available
     */
    default boolean isEnabled() {
        return true;
    }
}
