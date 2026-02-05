package com.lemmanet.client;

import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.IndexedDBWrapper;
import com.lemmanet.client.storage.NoteRepository;
import com.lemmanet.client.storage.SettingsRepository;
import com.lemmanet.client.ui.AutoSaveManager;
import com.lemmanet.client.ui.StatusBar;
import com.lemmanet.client.ui.TreeView;
import com.lemmanet.client.ui.TreeNavigator;
import com.lemmanet.client.ui.TreeOperations;
import com.lemmanet.client.ui.FocusManager;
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
	
	
    protected static StatusBar statusBar;
    protected static IndexedDBWrapper indexedDBWrapper;
    protected static SettingsRepository settingsRepository;
    protected static NoteRepository noteRepository;
    protected static EditorManager editorManager;
    protected static AutoSaveManager autoSaveManager;
    protected static TreeView treeView;
    protected static TreeNavigator treeNavigator;
    protected static TreeOperations treeOperations;
    protected static FocusManager focusManager;

    /**
     * Implications: None right now. Currently, If indexedDB doesnt load successfully it should gracefully crash.
     * TODO I don't know that it's worth having an alternative, maybe just manual saving to cloud?
     */
    private static boolean indexedDBLoadedSuccessfully = false;


    /**
     * TeaVM entry point
     */
    public static void main(String[] args) {
        Logger.enter("LemmaNetApp", "main");

        // Wait for DOM to be ready
		Window.current().getDocument().addEventListener("DOMContentLoaded", evt -> {
			initializeStatusBar();
			initializeDB().then(db -> {
				indexedDBLoadedSuccessfully = true;
				settingsRepository = new SettingsRepository(db);
				noteRepository = new NoteRepository(db, settingsRepository);
				initializeTreeView();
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
     * TODO
     */
    private static void initializeStatusBar() {
        Logger.enter("LemmaNetApp", "initializeStatusBar");
        statusBar = new StatusBar();
        statusBar.initialize();
        statusBar.setReady();
        Logger.exit("LemmaNetApp", "initializeStatusBar");
    }
    
    /**
     * Initializes indexedDB and returns a promise that resolves to the database.
     * The promise will reject with an error message if initialization fails.
     */
    private static JSPromise<IDBDatabase> initializeDB() {
        indexedDBWrapper = new IndexedDBWrapper();
        return indexedDBWrapper.initialize();
    }

    
    /**
     * Initialize the tree view
     */
    private static void initializeTreeView() {
        Logger.enter("LemmaNetApp", "initializeTreeView");
        treeView = new TreeView();
        treeView.setOnNoteSelected(() -> {
            String selectedId = treeView.getSelectedNoteId();
            if (selectedId != null) {
                AppUtilities.loadNoteIntoEditor(selectedId);
            }
        });

        treeNavigator = new TreeNavigator(treeView);
        treeOperations = new TreeOperations(treeView, noteRepository);
        treeView.setTreeOperations(treeOperations);

        focusManager = new FocusManager();
        Logger.exit("LemmaNetApp", "initializeTreeView");
    }

    /**
     * Sets up editor and any special saving mechanism using .setOnContentChange()
     */
    private static void initializeEditor() {
        editorManager = new EditorManager("editor-container");
        autoSaveManager = new AutoSaveManager(editorManager, noteRepository, statusBar);
        //TODO weigh performance of debouncing like this. Updating timeout every change might
        //be wasteful
        editorManager.setOnContentChange(() -> {
			autoSaveManager.scheduleAutosave();
        });
    }

    private static void loadInitialNote() {
        Logger.enter("LemmaNetApp", "loadInitialNote");

        noteRepository.getAll(
            notes -> {
                treeView.render(notes);

                settingsRepository.get(
                    SettingsRepository.MRU_NOTE_ID,
                    mruNoteId -> {
                        if (mruNoteId != null) {
                            noteRepository.get(
                                mruNoteId,
                                note -> {
                                    List<Note> cachedNotes = noteRepository.getCachedNotes();
                                    treeView.selectNote(note.getId());
                                    treeView.expandToNode(cachedNotes, note.getId());
                                    treeView.render(cachedNotes);
                                    editorManager.loadNote(note);
                                    statusBar.setTitle(note.getTitle());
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

        List<Note> cachedNotes = noteRepository.getCachedNotes();
        if (cachedNotes == null || cachedNotes.isEmpty()) {
            createWelcomeNote();
        } else {
            Note any = cachedNotes.get(0);
            treeView.selectNote(any.getId());
            treeView.expandToNode(cachedNotes, any.getId());
            treeView.render(cachedNotes);
            editorManager.loadNote(any);
            statusBar.setTitle(any.getTitle());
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

        noteRepository.save(
            welcomeNote,
            () -> {
                AppUtilities.refreshTreeView();
                treeView.selectNote(welcomeNote.getId());
                editorManager.loadNote(welcomeNote);
                statusBar.setTitle(welcomeNote.getTitle());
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
        return noteRepository.getCachedNotes();
    }

    /**
     * Get the tree view instance
     */
    public static TreeView getTreeView() {
        return treeView;
    }

    /**
     * Get the note repository
     */
    public static NoteRepository getNoteRepository() {
        return noteRepository;
    }
}

