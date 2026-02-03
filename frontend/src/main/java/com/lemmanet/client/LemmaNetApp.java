package com.lemmanet.client;

import com.lemmanet.client.editor.EditorManager;
import com.lemmanet.client.model.Note;
import com.lemmanet.client.storage.IndexedDBWrapper;
import com.lemmanet.client.storage.NoteRepository;
import com.lemmanet.client.ui.AutoSaveManager;
import com.lemmanet.client.ui.StatusBar;
import org.teavm.jso.JSBody;
import org.teavm.jso.browser.Window;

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
	
	
    private static StatusBar statusBar;
    private static IndexedDBWrapper indexedDBWrapper;
    private static NoteRepository noteRepository;
    private static EditorManager editorManager;
    private static AutoSaveManager autoSaveManager;
    
    private static boolean indexedDBLoadedSuccessfully = false;

    /**
     * TeaVM entry point
     */
    public static void main(String[] args) {
        Utils.log("Running Entry...");

        // Wait for DOM to be ready
		Window.current().getDocument().addEventListener("DOMContentLoaded", evt -> {
			initializeStatusBar();
			initializeDB();
			if (!indexedDBLoadedSuccessfully) {
				/*TODO handle failure here? Maybe just keep status variable around and handle elsewhere, localStorage fallback?*/
				//Im thinking this app should require indexedDB, maybe just display error to user and block attempt to use app
				return;

			} 
			noteRepository = new NoteRepository(indexedDBWrapper.getDatabase());
			autoSaveManager = new AutoSaveManager(editorManager, noteRepository, statusBar);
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
     * Initializes indexedDB, sets indexedDBLoadedSuccessfully to true if successful,
     * and updates status bar if failure
     */
    private static void initializeDB() {

        indexedDBWrapper = new IndexedDBWrapper();
        indexedDBWrapper.initialize(
            () -> {
                // Database ready
            	indexedDBLoadedSuccessfully = true;
            },
            error -> {
                Utils.log("Fatal error initializing indexedDB: " + error);
                statusBar.setError("Database initialization failed"); //TODO add production message
            }
        );
    }

    private static void initializeEditor() {

        editorManager = new EditorManager();
        editorManager.initialize("editor-container", () -> {
            if (autoSaveManager != null) {
                autoSaveManager.scheduleAutosave();
            }
        });

    }

    private static void loadInitialNote() {
        noteRepository.getAll(
            notes -> {
                if (notes.isEmpty()) {
                    createWelcomeNote();
                } else {
                	//TODO make this an indexedDB field
                    Note mostRecent = notes.get(0);
                    for (Note note : notes) {
                        if (note.getUpdated() > mostRecent.getUpdated()) {
                            mostRecent = note;
                        }
                    }
                    editorManager.loadNote(mostRecent);
                    Utils.log("Loaded most recent note: " + mostRecent.getId());
                }
            },
            error -> {
                Utils.log("Failed to load notes: " + error);
                createWelcomeNote();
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
                statusBar.setError("Failed to create note");
            }
        );
    }

    /**
     * Check if document is ready
     */
    @JSBody(script = "return document.readyState === 'complete' || document.readyState === 'interactive';")
    private static native boolean isDocumentReady();


}
