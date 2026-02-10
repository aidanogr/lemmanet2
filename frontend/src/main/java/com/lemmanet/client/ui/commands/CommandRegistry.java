package com.lemmanet.client.ui.commands;

import com.lemmanet.client.Logger;
import java.util.ArrayList;
import java.util.List;

/**
 * Central registry for all commands
 */
public class CommandRegistry {
    private final List<Command> commands;

    public CommandRegistry() {
        this.commands = new ArrayList<>();
        registerDefaultCommands();
    }

    /**
     * Register a command
     */
    public void register(Command command) {
        Logger.info("CommandRegistry", "register", "Registering command: " + command.getLabel());
        commands.add(command);
    }

    /**
     * Get all registered commands
     */
    public List<Command> getAllCommands() {
        return new ArrayList<>(commands);
    }

    /**
     * Get all enabled commands
     */
    public List<Command> getEnabledCommands() {
        List<Command> enabled = new ArrayList<>();
        for (Command cmd : commands) {
            if (cmd.isEnabled()) {
                enabled.add(cmd);
            }
        }
        return enabled;
    }

    /**
     * Register default commands (will be expanded in Phase 3)
     */
    private void registerDefaultCommands() {
        // Focus commands
        register(new Command() {
            @Override
            public String getLabel() {
                return "Focus Tree";
            }

            @Override
            public String getDescription() {
                return "Focus the note tree sidebar";
            }

            @Override
            public String getShortcut() {
                return "Ctrl+H";
            }

            @Override
            public void execute() {
                com.lemmanet.client.ui.FocusManager.focusTreeStatic();
            }
        });

        register(new Command() {
            @Override
            public String getLabel() {
                return "Focus Editor";
            }

            @Override
            public String getDescription() {
                return "Focus the note editor";
            }

            @Override
            public String getShortcut() {
                return "Ctrl+L";
            }

            @Override
            public void execute() {
                com.lemmanet.client.ui.FocusManager.focusEditorStatic();
            }
        });
    }
}
