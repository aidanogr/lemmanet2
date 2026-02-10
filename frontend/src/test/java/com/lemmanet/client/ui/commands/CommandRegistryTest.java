package com.lemmanet.client.ui.commands;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Unit tests for CommandRegistry
 */
public class CommandRegistryTest {

    private CommandRegistry registry;

    @BeforeEach
    public void setUp() {
        registry = new CommandRegistry();
    }

    @Test
    public void testRegistryInitialization() {
        List<Command> commands = registry.getAllCommands();
        assertNotNull(commands);
        assertTrue(commands.size() >= 2, "Should have at least default commands");
    }

    @Test
    public void testDefaultCommands() {
        List<Command> commands = registry.getAllCommands();

        boolean hasFocusTree = false;
        boolean hasFocusEditor = false;

        for (Command cmd : commands) {
            if ("Focus Tree".equals(cmd.getLabel())) {
                hasFocusTree = true;
            }
            if ("Focus Editor".equals(cmd.getLabel())) {
                hasFocusEditor = true;
            }
        }

        assertTrue(hasFocusTree, "Should have Focus Tree command");
        assertTrue(hasFocusEditor, "Should have Focus Editor command");
    }

    @Test
    public void testRegisterCommand() {
        AtomicBoolean executed = new AtomicBoolean(false);

        Command testCommand = new Command() {
            @Override
            public String getLabel() {
                return "Test Command";
            }

            @Override
            public String getDescription() {
                return "A test command";
            }

            @Override
            public String getShortcut() {
                return "Ctrl+T";
            }

            @Override
            public void execute() {
                executed.set(true);
            }
        };

        int initialSize = registry.getAllCommands().size();
        registry.register(testCommand);

        List<Command> commands = registry.getAllCommands();
        assertEquals(initialSize + 1, commands.size());
        assertTrue(commands.contains(testCommand));

        // Test execution
        testCommand.execute();
        assertTrue(executed.get(), "Command should have been executed");
    }

    @Test
    public void testGetEnabledCommands() {
        Command disabledCommand = new Command() {
            @Override
            public String getLabel() {
                return "Disabled Command";
            }

            @Override
            public String getDescription() {
                return "This is disabled";
            }

            @Override
            public String getShortcut() {
                return "";
            }

            @Override
            public void execute() {
            }

            @Override
            public boolean isEnabled() {
                return false;
            }
        };

        registry.register(disabledCommand);

        List<Command> allCommands = registry.getAllCommands();
        List<Command> enabledCommands = registry.getEnabledCommands();

        assertTrue(allCommands.contains(disabledCommand), "All commands should include disabled");
        assertFalse(enabledCommands.contains(disabledCommand), "Enabled commands should not include disabled");
        assertTrue(enabledCommands.size() < allCommands.size());
    }

    @Test
    public void testMultipleRegistrations() {
        int initialSize = registry.getAllCommands().size();

        for (int i = 0; i < 5; i++) {
            final int index = i;
            registry.register(new Command() {
                @Override
                public String getLabel() {
                    return "Command " + index;
                }

                @Override
                public String getDescription() {
                    return "Description " + index;
                }

                @Override
                public String getShortcut() {
                    return "";
                }

                @Override
                public void execute() {
                }
            });
        }

        assertEquals(initialSize + 5, registry.getAllCommands().size());
    }

    @Test
    public void testCommandProperties() {
        List<Command> commands = registry.getAllCommands();

        for (Command cmd : commands) {
            assertNotNull(cmd.getLabel(), "Label should not be null");
            assertNotNull(cmd.getDescription(), "Description should not be null");
            assertFalse(cmd.getLabel().isEmpty(), "Label should not be empty");
            // Shortcut can be empty
            // Note: We don't execute default commands in tests as they require JS environment
            // Custom test commands can be executed safely
        }
    }

    @Test
    public void testGetAllCommandsReturnsCopy() {
        List<Command> commands1 = registry.getAllCommands();
        List<Command> commands2 = registry.getAllCommands();

        assertNotSame(commands1, commands2, "Should return a new list each time");
    }

    @Test
    public void testCommandShortcuts() {
        List<Command> commands = registry.getAllCommands();

        for (Command cmd : commands) {
            String shortcut = cmd.getShortcut();
            if (shortcut != null && !shortcut.isEmpty()) {
                assertTrue(shortcut.contains("Ctrl") || shortcut.contains("Alt") || shortcut.contains("Shift"),
                    "Shortcuts should typically contain modifier keys");
            }
        }
    }
}
