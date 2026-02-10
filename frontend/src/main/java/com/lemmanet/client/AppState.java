package com.lemmanet.client;

import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.editor.UndoTreeManager;
import com.lemmanet.client.storage.AttachmentRepository;
import com.lemmanet.client.storage.IndexedDBWrapper;
import com.lemmanet.client.storage.NoteRepository;
import com.lemmanet.client.storage.SettingsRepository;
import com.lemmanet.client.storage.UndoTreeRepository;
import com.lemmanet.client.ui.AttachmentPanel;
import com.lemmanet.client.ui.AutoSaveManager;
import com.lemmanet.client.ui.CommandPalette;
import com.lemmanet.client.ui.FocusManager;
import com.lemmanet.client.ui.StatusBar;
import com.lemmanet.client.ui.TreeNavigator;
import com.lemmanet.client.ui.TreeOperations;
import com.lemmanet.client.ui.TreeView;
import com.lemmanet.client.ui.commands.CommandRegistry;

/**
 * Centralized application state holder
 * All shared application references are stored here to avoid passing them around as parameters
 */
public class AppState {
    // UI Components
    public static StatusBar statusBar;
    public static TreeView treeView;
    public static TreeNavigator treeNavigator;
    public static CommandPalette commandPalette;
    public static AttachmentPanel attachmentPanel;

    // Storage Layer
    public static IndexedDBWrapper indexedDBWrapper;
    public static SettingsRepository settingsRepository;
    public static NoteRepository noteRepository;
    public static AttachmentRepository attachmentRepository;
    public static UndoTreeRepository undoTreeRepository;

    // Managers
    public static EditorManager editorManager;
    public static AutoSaveManager autoSaveManager;
    public static TreeOperations treeOperations;
    public static FocusManager focusManager;
    public static CommandRegistry commandRegistry;
    public static UndoTreeManager undoTreeManager;

    /**
     * Private constructor to prevent instantiation
     */
    private AppState() {
        throw new UnsupportedOperationException("AppState is a static utility class and cannot be instantiated");
    }
}
