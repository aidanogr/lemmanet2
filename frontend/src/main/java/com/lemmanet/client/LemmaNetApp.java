package com.lemmanet.client;

import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.editor.UndoTreeManager;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.IndexedDBWrapper;
import com.lemmanet.client.storage.NoteRepository;
import com.lemmanet.client.storage.SettingsRepository;
import com.lemmanet.client.storage.AttachmentRepository;
import com.lemmanet.client.storage.UndoTreeRepository;
import com.lemmanet.client.ui.AutoSaveManager;
import com.lemmanet.client.ui.StatusBar;
import com.lemmanet.client.ui.TreeView;
import com.lemmanet.client.ui.TreeNavigator;
import com.lemmanet.client.ui.TreeOperations;
import com.lemmanet.client.ui.FocusManager;
import com.lemmanet.client.ui.CommandPalette;
import com.lemmanet.client.ui.commands.CommandRegistry;
import com.lemmanet.client.ui.AttachmentPanel;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.core.JSPromise;

import java.util.List;


/**
 * LEMMA NET - Main Application Entry Point
 */
public class LemmaNetApp {

	/**
	 * Implications: Utils.log(...) will not do anything in production.
	 * TODO Can this be macro replaced? Probably. Should add prod log vs debug log, or make user enablable
	 */
	public final static boolean isProduction = false;


    /**
     * TeaVM entry point
     */
    public static void main(String[] args) {
        Logger.enter("LemmaNetApp", "main");

        // Wait for DOM to be ready
		Window.current().getDocument().addEventListener("DOMContentLoaded", evt -> {
			initializeStatusBar();
			initializeDB().then(db -> {
				AppState.settingsRepository = new SettingsRepository(db);
				AppState.noteRepository = new NoteRepository(db);
				AppState.attachmentRepository = new AttachmentRepository(db);
				AppState.undoTreeRepository = new UndoTreeRepository(db);
				initializeCommandPalette();
				initializeTree();
				initializeFocusManager();
				initializeEditor();
				loadInitialNote();
				Logger.exit("LemmaNetApp", "main");
				return null;
			}).catchError(error -> {
				Logger.error("LemmaNetApp", "main", "Failed to initialize database: " + error);
				JS_Utils.crashGracefully("Failed to initialize database. Please ensure your browser supports IndexedDB and try refreshing the page.");
				return null;
			});
		});
	} 

    //INITIALIZATION CHAIN, EXECUTES TOP DOWN

    /**
     * Initialize the status bar
     */
    private static void initializeStatusBar() {
        Logger.enter("LemmaNetApp", "initializeStatusBar");
        AppState.statusBar = new StatusBar();
        AppState.statusBar.setReady();
        Logger.exit("LemmaNetApp", "initializeStatusBar");
    }

    /**
     * Initializes indexedDB and returns a promise that resolves to the database.
     * The promise will reject with an error message if initialization fails.
     */
    private static JSPromise<IDBDatabase> initializeDB() {
        AppState.indexedDBWrapper = new IndexedDBWrapper();
        return AppState.indexedDBWrapper.resolveDatabase();
    }

    private static void initializeCommandPalette() {
        Logger.enter("LemmaNetApp", "initializeCommandPalette");
        AppState.commandRegistry = new CommandRegistry();
        AppState.commandPalette = new CommandPalette(AppState.commandRegistry);
        Logger.exit("LemmaNetApp", "initializeCommandPalette");
    }

    private static void initializeTree() {
        Logger.enter("LemmaNetApp", "initializeTreeView");
        AppState.treeView = new TreeView();
        AppState.treeView.setOnNoteSelected(() -> {
            String selectedId = AppState.treeView.getSelectedNoteId();
            if (selectedId != null) {
                AppUtilities.loadNoteIntoEditor(selectedId);
            }
        });

        AppState.treeNavigator = new TreeNavigator(AppState.treeView);
        AppState.treeOperations = new TreeOperations();
        AppState.treeView.setTreeOperations(AppState.treeOperations);


        Logger.exit("LemmaNetApp", "initializeTreeView");
    }

    private static void initializeFocusManager() {
		AppState.focusManager = new FocusManager();
        AppState.focusManager.setCommandPalette(AppState.commandPalette);
    }

    /**
     * Sets up editor and any special saving mechanism using .setOnContentChange()
     */
    private static void initializeEditor() {
        AppState.editorManager = new EditorManager("editor-container");
        AppState.autoSaveManager = new AutoSaveManager();
        AppState.attachmentPanel = new AttachmentPanel();
        AppState.undoTreeManager = new UndoTreeManager();

        //TODO weigh performance of debouncing like this. Updating timeout every change might
        //be wasteful
        AppState.editorManager.setOnContentChange(() -> {
			AppState.autoSaveManager.scheduleAutosave();
			AppState.undoTreeManager.pushState();
        });

        // Load attachments and undo tree when note is loaded
        AppState.editorManager.setOnNoteLoaded(() -> {
            Note currentNote = AppState.editorManager.getCurrentNote();
            if (currentNote != null) {
                AppState.attachmentPanel.loadAttachments(currentNote.getId());
                AppState.undoTreeManager.loadTree(currentNote.getId(), currentNote.getContent());
            }
        });
    }

    private static void loadInitialNote() {
        Logger.enter("LemmaNetApp", "loadInitialNote");

        AppState.noteRepository.getAll(
            notes -> {
                AppState.treeView.render(notes);

                AppState.settingsRepository.get(
                    SettingsRepository.MRU_NOTE_ID,
                    mruNoteId -> {
                        if (mruNoteId != null) {
                            AppState.noteRepository.get(
                                mruNoteId,
                                note -> {
                                    List<Note> cachedNotes = AppState.noteRepository.getCachedNotes();
                                    AppState.treeView.selectNote(note.getId());
                                    AppState.treeView.expandToNode(cachedNotes, note.getId());
                                    AppState.treeView.render(cachedNotes);
                                    AppState.editorManager.loadNote(note);
                                    AppState.statusBar.setTitle(note.getTitle());
                                    Logger.exit("LemmaNetApp", "loadInitialNote");
                                },
                                error -> {
                                    Logger.warn("LemmaNetApp", "loadInitialNote", "MRU note not found: " + error);
                                    loadAnyNote();
                                }
                            );
                        } else {
                            Logger.info("LemmaNetApp", "loadInitialNote", "No MRU setting");
                            loadAnyNote();
                        }
                    },
                    error -> {
                        Logger.warn("LemmaNetApp", "loadInitialNote", "Failed to read MRU: " + error);
                        loadAnyNote();
                    }
                );
            },
            error -> {
                Logger.error("LemmaNetApp", "loadInitialNote", "Failed to load notes: " + error);
                JS_Utils.crashGracefully("Failed to load notes from database. Your browser's storage may be corrupted.");
            }
        );
    }

    /**
     * Load any note (fallback when MRU is not available)
     */
    private static void loadAnyNote() {
        Logger.enter("LemmaNetApp", "loadAnyNote");

        List<Note> cachedNotes = AppState.noteRepository.getCachedNotes();
        if (cachedNotes == null || cachedNotes.isEmpty()) {
            createWelcomeNote();
        } else {
            Note any = cachedNotes.get(0);
            AppState.treeView.selectNote(any.getId());
            AppState.treeView.expandToNode(cachedNotes, any.getId());
            AppState.treeView.render(cachedNotes);
            AppState.editorManager.loadNote(any);
            AppState.statusBar.setTitle(any.getTitle());
            Logger.info("LemmaNetApp", "loadAnyNote", "Loaded note: " + any.getId());
        }

        Logger.exit("LemmaNetApp", "loadAnyNote");
    }

    /**
     * Create the welcome note
     */
    private static void createWelcomeNote() {
        Note welcomeNote = new Note();
        welcomeNote.setTitle("Welcome to LEMMA NET");
        welcomeNote.setContent(
            "# Welcome to LEMMA NET\n\n" +
            "A local-first note-taking application with vim keybindings.\n\n" +
            "## Getting Started\n\n" +
            "### Editor Controls\n" +
            "- Press `i` to enter INSERT mode\n" +
            "- Press `Esc` to return to NORMAL mode\n" +
            "- Use `h`, `j`, `k`, `l` for navigation in NORMAL mode\n" +
            "- Your notes are automatically saved to IndexedDB\n\n" +
            "### Tree Navigation (outside editor)\n" +
            "- `j` / `k` - Navigate to next/previous sibling\n" +
            "- `h` - Navigate to parent note\n" +
            "- `l` - Navigate to first child (and expand)\n" +
            "- Click on any note in the sidebar to open it\n\n" +
            "### Tree Operations\n" +
            "- `a` - Append child to current note\n" +
            "- `N` - Create new root note\n" +
            "- `R` - Rename current note\n" +
            "- `M` - Move note to different parent\n" +
            "- `D` - Delete note and all descendants (with confirmation)\n" +
            "- `E` - Export current note and descendants as .lemma file\n" +
            "- `I` - Import library from .lemma file\n\n" +
            "## Features\n\n" +
            "### Phase 1 ✓\n" +
            "- CodeMirror 6 editor with vim mode\n" +
            "- Markdown support\n" +
            "- Autosave (2 second debounce)\n" +
            "- Local-first storage with IndexedDB\n" +
            "- Dark theme\n\n" +
            "### Phase 2 ✓\n" +
            "- Tree sidebar for note hierarchy\n" +
            "- Vim-style tree navigation (j/k/h/l)\n" +
            "- Tree operations (create, rename, move, delete)\n" +
            "- Library export/import (.lemma files)\n" +
            "- Parent-child note relationships\n\n" +
            "### Coming Soon\n" +
            "- LaTeX rendering with KaTeX\n" +
            "- Undo/redo tree visualization\n" +
            "- Attachments (images, PDFs, iframes)\n" +
            "- Note references and dependencies\n" +
            "- TODO management\n" +
            "- PDF export\n" +
            "- Multi-device sync\n\n" +
            "Start typing to see the autosave in action!\n"
        );

        AppState.noteRepository.save(
            welcomeNote,
            () -> {
                AppUtilities.refreshTreeView();
                AppState.treeView.selectNote(welcomeNote.getId());
                AppState.editorManager.loadNote(welcomeNote);
                AppState.statusBar.setTitle(welcomeNote.getTitle());
                Logger.info("LemmaNetApp", "createWelcomeNote", "Welcome note created");
            },
            error -> {
                Logger.error("LemmaNetApp", "createWelcomeNote", "Failed to create welcome note: " + error);
                JS_Utils.crashGracefully("Failed to create initial note. Your browser's storage may be full or corrupted.");
            }
        );
    }

    /**
     * Get the cached notes list (returns all notes currently in cache)
     */
    public static List<Note> getCachedNotes() {
        return AppState.noteRepository.getCachedNotes();
    }

    /**
     * Get the tree view instance
     */
    public static TreeView getTreeView() {
        return AppState.treeView;
    }

    /**
     * Get the note repository
     */
    public static NoteRepository getNoteRepository() {
        return AppState.noteRepository;
    }
}

