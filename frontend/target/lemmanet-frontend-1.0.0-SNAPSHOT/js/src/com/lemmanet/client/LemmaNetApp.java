package com.lemmanet.client;

import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.IndexedDBWrapper;
import com.lemmanet.client.storage.NoteRepository;
import com.lemmanet.client.storage.SettingsRepository;
import com.lemmanet.client.ui.AutoSaveManager;
import com.lemmanet.client.ui.StatusBar;
import com.lemmanet.client.interop.indexeddb.IDBDatabase;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;
import org.teavm.jso.core.JSPromise;


/**
 * LEMMA NET - Main Application Entry Point
 */
public class LemmaNetApp {
	
	/**
	 * Implications: Utils.log(...) will not do anything in production. 
	 * TODO Can this be macro replaced? Probably. Should add prod log vs debug log, or make user enablable
	 */
	public final static boolean isProduction = false;  
	
	
    private static StatusBar statusBar;
    private static IndexedDBWrapper indexedDBWrapper;
    public static SettingsRepository settingsRepository;
    private static NoteRepository noteRepository;
    private static EditorManager editorManager;
    private static AutoSaveManager autoSaveManager;

    /**
     * Implications: None right now. If indexedDB doesnt load successfully it should gracefully crash.
     * TODO I don't know that it's worth having an alternative, maybe just manual saving to cloud?
     */
    private static boolean indexedDBLoadedSuccessfully = false;

    /**
     * TeaVM entry point
     */
    public static void main(String[] args) {
        Utils.log("Running Entry...");

        // Wait for DOM to be ready
		Window.current().getDocument().addEventListener("DOMContentLoaded", evt -> {
			initializeStatusBar();
			initializeDB().then(db -> {
				indexedDBLoadedSuccessfully = true;
				settingsRepository = new SettingsRepository(db);
				noteRepository = new NoteRepository(db, settingsRepository);
				initializeEditor();
				loadInitialNote();
				return null;
			}).catchError(error -> {
				Utils.crashGracefully("Failed to initialize database. Please ensure your browser supports IndexedDB and try refreshing the page.");
				return null;
			});
		});
	} 

    //INITIALIZATION CHAIN, EXECUTES TOP DOWN

    /**
     * TODO
     */
    private static void initializeStatusBar() {
    	Utils.log("DOM loaded");
        statusBar = new StatusBar();
        statusBar.initialize();
        statusBar.setReady();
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
        // Try to load the MRU (Most Recently Used) note from settings
        settingsRepository.get(
            SettingsRepository.MRU_NOTE_ID,
            mruNoteId -> {
                if (mruNoteId != null) {
                    // Load the MRU note
                    noteRepository.get(
                        mruNoteId,
                        note -> {
                            editorManager.loadNote(note);
                        },
                        error -> {
                            // MRU note not found, this might be an issue.  
                        	//TODO test this state
                            Utils.log("MRU note not found or deleted WARN: " + error);
                            loadAnyNote();
                        }
                    );
                } else {
					Utils.log("No MRU note setting OK");
                    loadAnyNote();
                }
            },
            error -> {
            	//this could just mean first time using app. Probably ok
                Utils.log("Failed to read MRU setting WARN:  " + error);
                loadAnyNote();
            }
        );
    }

    /**
     * Load any note (fallback when MRU is not available)
     */
    private static void loadAnyNote() {
        noteRepository.getAll(
            notes -> {
                if (notes.isEmpty()) {
                    createWelcomeNote();
                } else {
                    // Find the most recently updated note
                    Note any = notes.get(0);
                    editorManager.loadNote(any);
                    Utils.log("Loaded random note: " + any.getId());
                }
            },
            error -> {
                Utils.log("Failed to load notes: " + error);
                Utils.crashGracefully("Failed to load notes from database. Your browser's storage may be corrupted.");
            }
        );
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
            "- Press `i` to enter INSERT mode\n" +
            "- Press `Esc` to return to NORMAL mode\n" +
            "- Use `h`, `j`, `k`, `l` for navigation in NORMAL mode\n" +
            "- Your notes are automatically saved to IndexedDB\n\n" +
            "## Features (Phase 1)\n\n" +
            "- ✓ CodeMirror 6 editor with vim mode\n" +
            "- ✓ Markdown support\n" +
            "- ✓ Autosave (2 second debounce)\n" +
            "- ✓ Local-first storage with IndexedDB\n" +
            "- ✓ Dark theme\n\n" +
            "Start typing to see the autosave in action!\n"
        );

        noteRepository.save(
            welcomeNote,
            () -> {
                editorManager.loadNote(welcomeNote);
                Utils.log("Created welcome note");
            },
            error -> {
                Utils.log("Failed to create welcome note: " + error);
                Utils.crashGracefully("Failed to create initial note. Your browser's storage may be full or corrupted.");
            }
        );
    }


}
