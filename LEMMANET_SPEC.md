# LEMMA NET - PRODUCTION SPECIFICATION

## CORE ARCHITECTURE

**Client-Side (Primary):**
- All editing, rendering, caching runs locally
- IndexedDB for storage
- No server dependency for core features

**Server-Side (Spring Boot):**
- **Primary:** Multi-device sync
- **Secondary:** Library sharing (public/private)
- REST API only (no WebSocket)
- Endpoints:
  - `POST /api/sync` - sync user's libraries
  - `GET/POST /api/libraries` - share/retrieve libraries
  - `POST /api/auth/login|register` - user accounts

**Frontend Architecture:**
- **Java → TeaVM → JavaScript/WebAssembly**
- TeaVM handles business logic, state management, data models
- JavaScript interop via JSO (JavaScript Objects) for external libraries

---

## TECH STACK

**Frontend:**
- Java 17+ with TeaVM 0.10.2
- Editor: **CodeMirror 6** (with vim extension)
- LaTeX: **KaTeX**
- Command Palette: **fuse.js** (fuzzy search)
- Drawing: **Excalidraw** (embedded)
- PDF Export: **jsPDF** + **html2canvas**
- PDF Preview: **PDF.js**
- Storage: **IndexedDB** (idb library for cleaner API)
- Build: **Maven** with TeaVM plugin

**Backend:**
- **Spring Boot 3.2+**
- **Spring Data JPA** (PostgreSQL for user data)
- **Spring Security** (JWT auth)
- File storage for `.lemma` files (local filesystem or S3)

**JSO Bindings Required:**
- CodeMirror 6
- KaTeX
- IndexedDB (via idb library)
- jsPDF + html2canvas
- Excalidraw
- fuse.js

---

## PROJECT STRUCTURE

```
lemmanet/
├── backend/ (Spring Boot)
│   ├── src/main/java/
│   │   └── com/lemmanet/
│   │       ├── controller/
│   │       ├── service/
│   │       ├── model/
│   │       └── repository/
│   └── pom.xml
│
├── frontend/ (TeaVM)
│   ├── src/main/java/
│   │   └── com/lemmanet/client/
│   │       ├── LemmaNetApp.java (entry point)
│   │       ├── model/ (Note, Library, TODO, etc.)
│   │       ├── ui/ (UI components)
│   │       ├── editor/ (CodeMirror wrapper)
│   │       ├── storage/ (IndexedDB wrapper)
│   │       ├── sync/ (sync logic)
│   │       └── interop/ (JSO bindings)
│   ├── src/main/webapp/
│   │   ├── index.html
│   │   └── css/
│   └── pom.xml (TeaVM maven plugin)
```

---

## MVP FEATURES (Priority 1)

### 1. VIM TREE NOTE TRAVERSAL

**Keys:**
- `j/k` - next/prev sibling
- `h` - parent note
- `l` - first child
- `a` - append child to current note
- `N` - new root note
- `R` - rename note (prompt)
- `M` - move note (command palette to select new parent)
- `D` - delete note + all children recursively (confirmation required)

**Implementation:**
- Global keyhandler in normal mode (outside CodeMirror)
- Tree stored as adjacency list: `{id, title, parent_id, content, ...}`
- IndexedDB schema: `notes` object store with `parent_id` index
- UI: Recursive rendering of tree in left sidebar

---

### 2. UNDO/REDO TREE

**Keys:**
- `Ctrl+Z` - linear undo
- `Ctrl+Shift+Z` - linear redo  
- `Ctrl+T` - temporal undo (navigate to previous branch)
- `Ctrl+Shift+T` - temporal redo (navigate to next branch)

**Implementation:**
- Custom undo tree structure:
  ```java
  class UndoNode {
    String content;
    long timestamp;
    UndoNode parent;
    List<UndoNode> children;
  }
  ```
- Store current branch path in memory
- Persist tree to IndexedDB on note close
- CodeMirror's built-in undo disabled (use custom)
- Optional: D3.js tree visualization in sidebar (post-MVP)

**Java Model:**
```java
public class UndoTree {
    private UndoNode root;
    private UndoNode current;
    private String noteId;
    
    public void push(String content) {
        UndoNode newNode = new UndoNode(content, current);
        current.children.add(newNode);
        current = newNode;
    }
    
    public String undo() {
        if (current.parent != null) {
            current = current.parent;
        }
        return current.content;
    }
    
    public String temporalUndo() {
        // Navigate to previous branch
        if (current.parent != null && current.parent.children.size() > 1) {
            int idx = current.parent.children.indexOf(current);
            if (idx > 0) {
                current = current.parent.children.get(idx - 1);
            }
        }
        return current.content;
    }
}
```

---

### 3. LIBRARY SYSTEM

**Concept:** Note + its descendants = library

**Features:**
- Home screen lists all root notes (libraries)
- Export library as `.lemma` file (JSON format)
- Import `.lemma` file (creates new library, generates new IDs)

**File Format:**
```json
{
  "meta": {
    "name": "Library Name",
    "version": 1,
    "exported": "2026-02-03T12:00:00Z",
    "author": "username"
  },
  "notes": [
    {
      "id": "temp-id-1",
      "title": "Root Note",
      "parent_id": null,
      "content": "...",
      "tags": ["homework", "example"],
      "dependencies": ["temp-id-2"],
      "attachments": [{type: "image", data: "base64..."}]
    }
  ]
}
```

**Implementation:**
- Export: Serialize subtree, download blob
- Import: Parse, validate, remap IDs, insert into IndexedDB
- Library picker on home screen (grid/list view)

**Java Model:**
```java
public class Library {
    private String id;
    private String name;
    private String rootNoteId;
    private long lastModified;
    private String checksum;
    
    public LibraryExport toExport(List<Note> allNotes) {
        LibraryExport export = new LibraryExport();
        export.meta.name = this.name;
        export.meta.version = 1;
        export.meta.exported = new Date().toISOString();
        export.notes = allNotes;
        return export;
    }
}
```

---

### 4. CACHING SYSTEM

**Behavior:**
- Lazy-load libraries on access
- Keep recently used libraries in memory (MRU cache)
- Evict LRU when cache exceeds limit

**Settings:**
- `cache_max_size` - default 50MB (adjustable)
- `cache_headroom` - 10% buffer before eviction

**Implementation:**
```java
public class LibraryCache {
    private Map<String, CacheEntry> cache;
    private long maxSize;
    
    public LibraryCache(long maxSize) {
        this.cache = new HashMap<>();
        this.maxSize = maxSize;
    }
    
    public List<Note> get(String libraryId) {
        if (cache.containsKey(libraryId)) {
            cache.get(libraryId).lastAccessed = System.currentTimeMillis();
            return cache.get(libraryId).notes;
        }
        
        // Load from IndexedDB
        List<Note> notes = loadLibraryFromDB(libraryId);
        long size = estimateSize(notes);
        
        // Evict if necessary
        while (currentSize() + size > maxSize) {
            evictLRU();
        }
        
        cache.put(libraryId, new CacheEntry(notes, size));
        return notes;
    }
    
    private void evictLRU() {
        String lruKey = cache.entrySet().stream()
            .min(Comparator.comparing(e -> e.getValue().lastAccessed))
            .map(Map.Entry::getKey)
            .orElse(null);
        
        if (lruKey != null) {
            cache.remove(lruKey);
        }
    }
    
    static class CacheEntry {
        List<Note> notes;
        long size;
        long lastAccessed;
        
        CacheEntry(List<Note> notes, long size) {
            this.notes = notes;
            this.size = size;
            this.lastAccessed = System.currentTimeMillis();
        }
    }
}
```

---

### 5. INLINE LaTeX & SHORTCUTS

**Trigger:** `\` enters LaTeX shortcut mode

**Shortcuts:**
- `\frac` → `\frac{█}{_}` (█ = cursor, _ = placeholder)
- `\sum` → `\sum_{█}^{_}`
- `\int` → `\int_{█}^{_}`
- `\sqrt` → `\sqrt{█}`
- Custom shortcuts definable in settings

**Navigation:**
- `Tab` - next placeholder
- `Shift+Tab` - previous placeholder

**Rendering:**
- Inline LaTeX blocks render with KaTeX
- Click rendered block to edit raw LaTeX
- Vim motions skip over LaTeX blocks (black-box navigation)

**Implementation:**
- Parser: Regex to detect `\shortcut` patterns
- Placeholder system: Replace `█` and `_` with special markers
- CodeMirror widget for rendered LaTeX
- KaTeX rendering in read-only spans
- Edit mode: Replace widget with raw text input
- Copy/paste: Store as raw LaTeX, render on paste

**JSO Binding:**
```java
public class KaTeX {
    @JSBody(params = {"latex", "element", "displayMode"}, script = 
        "katex.render(latex, element, {displayMode: displayMode, throwOnError: false});")
    public static native void render(String latex, HTMLElement element, boolean displayMode);
    
    @JSBody(params = {"latex"}, script = 
        "return katex.renderToString(latex, {throwOnError: false});")
    public static native String renderToString(String latex);
}
```

---

### 6. AUTOSAVE

**Behavior:**
- Save to IndexedDB 2 seconds after last edit (debounced)
- Visual indicator: "Saving..." → "Saved ✓"

**Implementation:**
```java
public class AutoSave {
    private Timer saveTimer;
    private static final int DEBOUNCE_MS = 2000;
    
    public void scheduleAutosave(String noteId, String content) {
        if (saveTimer != null) {
            saveTimer.cancel();
        }
        
        updateStatusBar("Saving...");
        
        saveTimer = new Timer();
        saveTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                noteRepository.saveNote(noteId, content);
                updateStatusBar("Saved ✓");
            }
        }, DEBOUNCE_MS);
    }
}
```

---

### 7. ATTACHMENTS

**Supported Types:**
- Images: png, jpg, gif, webp (preview inline)
- PDFs (PDF.js preview)
- iframes (whitelisted domains only)

**Security (iframes):**
- Whitelist: YouTube, Desmos, CodePen, GitHub Gists (user-configurable)
- Sandbox attribute: `sandbox="allow-scripts allow-same-origin"`
- User confirmation before loading each iframe

**Storage:**
- Images/PDFs: IndexedDB as Blobs (max 10MB each)
- iframes: Store URL only, validate against whitelist

**Implementation:**
- Attachment UI: Drag-drop or button to upload
- Preview: `<img>` tags for images, PDF.js viewer for PDFs
- iframe: Placeholder with "Load iframe?" button
- IndexedDB schema: `attachments` object store with `note_id` index

**Java Model:**
```java
public class Attachment {
    private String id;
    private String noteId;
    private AttachmentType type;
    private String data; // Base64 for images/PDFs, URL for iframes
    private String filename;
    private long size;
    
    public enum AttachmentType {
        IMAGE, PDF, IFRAME
    }
}
```

---

### 8. NOTE REFERENCES & DEPENDENCIES

**Syntax:** `[[Note Title]]` creates link to another note

**Features:**
- Clickable links (navigate to referenced note)
- Dependency list in right sidebar
- Backlinks panel (notes that reference current note)

**Implementation:**
- Parser: Regex `/\[\[(.+?)\]\]/g`
- On note save: Extract all `[[...]]` references, update `dependencies[]`
- Backlinks: Query all notes where `dependencies` includes current note ID
- UI: Clickable links (blue underline), sidebar shows tree of dependencies
- Auto-complete: When typing `[[`, show dropdown of note titles (fuse.js)

**Java Parser:**
```java
public class NoteParser {
    private static final Pattern REFERENCE_PATTERN = Pattern.compile("\\[\\[(.+?)\\]\\]");
    
    public List<String> extractReferences(String content) {
        List<String> refs = new ArrayList<>();
        Matcher matcher = REFERENCE_PATTERN.matcher(content);
        while (matcher.find()) {
            refs.add(matcher.group(1));
        }
        return refs;
    }
}
```

---

### 9. TODO TAGS

**Syntax:** 
- `\todo Task description`
- `\todo[high] Important task`
- `\todo[low] Optional task`

**Features:**
- Dedicated TODO panel in sidebar
- Filter by note, priority, completion status
- Checkbox to mark complete

**Implementation:**
- Parser: `/\\todo(?:\[(\w+)\])?\s+(.+)/g`
- On note save: Extract TODOs, store in separate IndexedDB object store
  ```java
  class TODO {
    String id;
    String noteId;
    String noteTitle;
    String text;
    String priority; // "high", "medium", "low"
    boolean completed;
    long created;
  }
  ```
- UI: Sidebar panel with filterable list, checkbox updates note content

**Java Parser:**
```java
public class TodoParser {
    private static final Pattern TODO_PATTERN = 
        Pattern.compile("\\\\todo(?:\\[([^\\]]+)\\])?\\s+(.+)");
    
    public List<TODO> extractTodos(Note note) {
        List<TODO> todos = new ArrayList<>();
        Matcher matcher = TODO_PATTERN.matcher(note.getContent());
        
        while (matcher.find()) {
            String priority = matcher.group(1) != null ? matcher.group(1) : "medium";
            String text = matcher.group(2);
            todos.add(new TODO(note.getId(), note.getTitle(), text, priority));
        }
        
        return todos;
    }
}
```

---

### 10. VIM MOTIONS

**Modes:** Normal, Insert, Visual

**Motions (in note content):**
- `hjkl` - cursor movement
- `w/b/e` - word navigation
- `0/$` - line start/end
- `gg/G` - document start/end
- `f/t/F/T` - find character
- `i/a/o/O` - insert modes
- `v/V` - visual modes
- `d/y/p` - delete/yank/paste
- `u/.` - undo/repeat

**Implementation:**
- **CodeMirror 6 vim extension** (install `@replit/codemirror-vim`)
- JSO binding for CodeMirror:

```java
public abstract class CodeMirrorEditor implements JSObject {
    @JSBody(params = {"parent", "config"}, script = 
        "return new EditorView({parent: parent, extensions: config.extensions});")
    public static native CodeMirrorEditor create(HTMLElement parent, EditorConfig config);
    
    @JSBody(script = "return this.state.doc.toString();")
    public native String getValue();
    
    @JSBody(params = {"text"}, script = 
        "this.dispatch({changes: {from: 0, to: this.state.doc.length, insert: text}});")
    public native void setValue(String text);
    
    @JSBody(params = {"listener"}, script = 
        "return EditorView.updateListener.of(listener);")
    public native void onChange(ChangeListener listener);
}
```

Note: Tree navigation (jkhl for notes) handled separately in normal mode when editor unfocused

---

### 11. EXPORT TO PDF

**Features:**
- Export current note or entire library
- Include: LaTeX (rendered), images, formatting
- Options: Page size, margins

**Implementation:**
- Library: jsPDF + html2canvas
- Process:
  1. Render note to hidden DOM element
  2. KaTeX renders all LaTeX
  3. html2canvas captures DOM
  4. jsPDF creates PDF from canvas
  5. Download blob

**JSO Binding:**
```java
public class PDFExporter {
    @JSBody(params = {"element"}, script = 
        "return html2canvas(element);")
    private static native JSPromise<Canvas> captureElement(HTMLElement element);
    
    @JSBody(params = {"canvas"}, script = 
        "const pdf = new jsPDF();" +
        "pdf.addImage(canvas.toDataURL('image/png'), 'PNG', 0, 0);" +
        "return pdf.output('blob');")
    private static native Blob createPDF(Canvas canvas);
    
    public void exportNote(Note note) {
        HTMLElement element = renderNoteToDOM(note);
        captureElement(element).then(canvas -> {
            Blob pdfBlob = createPDF(canvas);
            downloadBlob(pdfBlob, note.getTitle() + ".pdf");
            return null;
        });
    }
}
```

---

### 12. DRAWING FEATURE

**Behavior:** Embed drawings within notes

**Implementation:**
- **Excalidraw** embedded as React component (or iframe to excalidraw.com)
- Drawing data stored as JSON attachment
- Render as SVG in note view
- Click to edit (opens Excalidraw modal)

**Attachment Structure:**
```java
class DrawingAttachment extends Attachment {
    String excalidrawJSON; // Excalidraw's native format
    String thumbnailSVG;   // For preview
}
```

---

### 13. AUTOCOMPLETE

**Contexts:**
- `[[` - note title autocomplete (fuzzy search)
- `\` - LaTeX command autocomplete
- `#` - tag autocomplete
- `\todo` - autocomplete with `[high]`, `[medium]`, `[low]`

**Implementation:**
- fuse.js for fuzzy matching
- Dropdown UI (position below cursor)
- Up/down arrows to navigate, Enter to select

**JSO Binding:**
```java
public class FuzzySearch {
    @JSBody(params = {"list", "pattern"}, script = 
        "const fuse = new Fuse(list, {keys: ['title']});" +
        "return fuse.search(pattern).map(r => r.item);")
    public static native JSArray<JSObject> search(JSArray<JSObject> list, String pattern);
}
```

---

### 14. TAGS (Example, Homework, Resource)

**Syntax:** 
- `\example`
- `\homework`
- `\resource`
- Custom: `\tag[custom-name]`

**Features:**
- Tag chips displayed in note header
- Filter sidebar by tag
- Search by tag

**Implementation:**
- Parser: `/\\(example|homework|resource|tag\[.+?\])/g`
- Store: `tags[]` array in note object
- UI: Colored chips, dropdown filter in sidebar

**Java Model:**
```java
public class Note {
    private List<String> tags = new ArrayList<>();
    
    public void parseTags() {
        Pattern pattern = Pattern.compile("\\\\(example|homework|resource|tag\\[(.+?)\\])");
        Matcher matcher = pattern.matcher(content);
        
        tags.clear();
        while (matcher.find()) {
            if (matcher.group(2) != null) {
                tags.add(matcher.group(2)); // Custom tag
            } else {
                tags.add(matcher.group(1)); // Predefined tag
            }
        }
    }
}
```

---

### 15. COMMAND PALETTE

**Trigger:** `:` in normal mode or `Ctrl+P`

**Commands:**
- `:new` - new note
- `:open <fuzzy-name>` - open note by fuzzy search
- `:tag <name>` - add tag
- `:export pdf` - export to PDF
- `:todo` - toggle TODO panel
- `:move <parent-name>` - move note
- `:delete` - delete note
- `:settings` - open settings
- `:sync` - trigger manual sync

**Implementation:**
- Modal overlay with input field
- fuse.js fuzzy search on command names
- Command registry:
  ```java
  public class CommandPalette {
    private Map<String, Command> commands = new HashMap<>();
    
    public void registerCommand(String name, Command cmd) {
        commands.put(name, cmd);
    }
    
    public void execute(String input) {
        String[] parts = input.split(" ", 2);
        String cmdName = parts[0];
        String args = parts.length > 1 ? parts[1] : "";
        
        Command cmd = commands.get(cmdName);
        if (cmd != null) {
            cmd.execute(args);
        }
    }
  }
  
  interface Command {
    void execute(String args);
  }
  ```
- Parse input: `:command arg1 arg2`
- Display filtered commands as you type

---

## POST-MVP FEATURES (Priority 2)

### 16. DEPENDENCY GRAPH VISUALIZATION
- Visual graph of note relationships (postponed)
- Cytoscape.js when implemented

### 17. FULL-TEXT SEARCH
- Search across all note content
- Regex support
- Results panel with context snippets

### 18. TEMPLATES
- Predefined note structures
- Example: Homework template with sections for Problem, Solution, Notes

### 19. IMAGE PASTE
- Paste images from clipboard directly into notes
- Auto-create attachment

### 20. KEYBOARD SHORTCUT HELP
- `?` opens modal with all shortcuts
- Categorized by context (tree nav, vim motions, commands)

### 21. THEMES
- Light/dark mode toggle
- Custom color schemes

### 22. SETTINGS PANEL
- Cache size
- Autosave interval
- Iframe whitelist
- LaTeX shortcuts
- Default tags

---

## BACKEND SPECIFICATION (Spring Boot)

### Endpoints

**Auth:**
- `POST /api/auth/register` - create account
- `POST /api/auth/login` - get JWT token

**Sync:**
- `GET /api/sync` - fetch user's libraries (metadata + last modified)
- `POST /api/sync` - push local changes (diff-based)
- `GET /api/libraries/{id}` - download full library

**Sharing:**
- `POST /api/libraries/share` - upload library for sharing
- `GET /api/libraries/public` - browse public libraries
- `GET /api/libraries/shared/{shareCode}` - download shared library
- `POST /api/libraries/fork/{shareCode}` - fork shared library

### Database Schema (PostgreSQL)

```sql
CREATE TABLE users (
  id UUID PRIMARY KEY,
  username VARCHAR UNIQUE,
  password_hash VARCHAR,
  created_at TIMESTAMP
);

CREATE TABLE libraries (
  id UUID PRIMARY KEY,
  user_id UUID REFERENCES users(id),
  name VARCHAR,
  data JSONB, -- Full .lemma JSON
  last_modified TIMESTAMP,
  is_public BOOLEAN,
  is_forkable BOOLEAN,
  share_code VARCHAR UNIQUE,
  created_at TIMESTAMP
);

CREATE TABLE sync_metadata (
  user_id UUID REFERENCES users(id),
  library_id UUID,
  last_sync TIMESTAMP,
  checksum VARCHAR -- For conflict detection
);

CREATE INDEX idx_libraries_user ON libraries(user_id);
CREATE INDEX idx_libraries_share_code ON libraries(share_code);
```

### Spring Boot Controllers

**SyncController:**
```java
@RestController
@RequestMapping("/api")
public class SyncController {
    
    @Autowired
    private LibraryService libraryService;
    
    @PostMapping("/sync")
    public SyncResponse sync(@RequestBody SyncRequest request, 
                             @AuthenticationPrincipal User user) {
        SyncResponse response = new SyncResponse();
        
        for (LibraryMeta clientMeta : request.libraries) {
            Library serverLibrary = libraryService.findByUserAndId(user, clientMeta.id);
            
            if (serverLibrary == null) {
                // New library on client, needs upload
                response.updates.add(new LibraryUpdate(clientMeta.id, 0, 
                    clientMeta.lastModified, false));
            } else if (serverLibrary.getLastModified() > clientMeta.lastModified) {
                // Server newer (last-write-wins)
                response.updates.add(new LibraryUpdate(
                    clientMeta.id, 
                    serverLibrary.getLastModified(), 
                    clientMeta.lastModified, 
                    true
                ));
            } else if (serverLibrary.getLastModified() < clientMeta.lastModified) {
                // Client newer
                response.updates.add(new LibraryUpdate(
                    clientMeta.id, 
                    serverLibrary.getLastModified(), 
                    clientMeta.lastModified, 
                    false
                ));
            }
        }
        
        return response;
    }
    
    @GetMapping("/libraries/{id}")
    public LibraryExport getLibrary(@PathVariable String id, 
                                     @AuthenticationPrincipal User user) {
        Library library = libraryService.findByUserAndId(user, id);
        return library.toExport();
    }
    
    @PutMapping("/libraries/{id}")
    public void updateLibrary(@PathVariable String id,
                              @RequestBody LibraryExport data,
                              @AuthenticationPrincipal User user) {
        // Enforce 100 library limit
        if (libraryService.countByUser(user) >= 100 && 
            !libraryService.existsByUserAndId(user, id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, 
                "Library limit reached (100 max)");
        }
        
        libraryService.saveOrUpdate(user, id, data);
    }
}
```

**SharingController:**
```java
@RestController
@RequestMapping("/api/libraries")
public class SharingController {
    
    @Autowired
    private LibraryService libraryService;
    
    @PostMapping("/share")
    public ShareResponse shareLibrary(@RequestBody ShareRequest request,
                                      @AuthenticationPrincipal User user) {
        Library library = libraryService.findByUserAndId(user, request.libraryId);
        
        String shareCode = generateShareCode();
        library.setShareCode(shareCode);
        library.setPublic(request.isPublic);
        library.setForkable(request.isForkable);
        
        libraryService.save(library);
        
        return new ShareResponse(shareCode, request.isPublic, request.isForkable);
    }
    
    @GetMapping("/shared/{shareCode}")
    public LibraryExport getSharedLibrary(@PathVariable String shareCode) {
        Library library = libraryService.findByShareCode(shareCode);
        if (library == null || !library.isPublic()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return library.toExport();
    }
    
    @PostMapping("/fork/{shareCode}")
    public String forkLibrary(@PathVariable String shareCode,
                             @AuthenticationPrincipal User user) {
        Library originalLibrary = libraryService.findByShareCode(shareCode);
        
        if (!originalLibrary.isForkable()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, 
                "Library not forkable");
        }
        
        // Enforce 100 library limit
        if (libraryService.countByUser(user) >= 100) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, 
                "Library limit reached (100 max)");
        }
        
        Library forked = libraryService.fork(originalLibrary, user);
        return forked.getId();
    }
    
    private String generateShareCode() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
```

### Sync Strategy
- **Last-write-wins** approach (conflicts mitigated by temporal undo)
- Client sends checksums of local libraries
- Server compares timestamps and checksums
- Client downloads newer versions or uploads local changes
- Incremental sync (only changed notes)

### Library Sharing
- **User-defined permissions:**
  - Public/Private
  - Forkable/Read-only
- **Share codes:** 8-character unique identifiers
- **Forking:** Creates copy with new IDs, preserves all content

### Server Limits
- **100 libraries per user** (enforced on upload/fork)
- **10MB max per library export**
- Rate limiting on API endpoints (100 req/min per user)

---

## INDEXEDDB SCHEMA

```javascript
const db = await openDB('lemmanet', 1, {
  upgrade(db) {
    // Notes
    const notes = db.createObjectStore('notes', {keyPath: 'id'});
    notes.createIndex('parent_id', 'parent_id');
    notes.createIndex('updated', 'updated');
    
    // Attachments
    const attachments = db.createObjectStore('attachments', {keyPath: 'id'});
    attachments.createIndex('note_id', 'note_id');
    
    // TODOs
    const todos = db.createObjectStore('todos', {keyPath: 'id'});
    todos.createIndex('note_id', 'note_id');
    todos.createIndex('completed', 'completed');
    
    // Undo trees
    const undoTrees = db.createObjectStore('undoTrees', {keyPath: 'note_id'});
    
    // Settings
    db.createObjectStore('settings', {keyPath: 'key'});
    
    // Sync metadata
    db.createObjectStore('syncMeta', {keyPath: 'library_id'});
  }
});
```

**Java IndexedDB Wrapper:**
```java
public abstract class IndexedDB implements JSObject {
    
    @JSBody(params = {"dbName", "version"}, script = 
        "return idb.openDB(dbName, version, {" +
        "  upgrade(db) {" +
        "    if (!db.objectStoreNames.contains('notes')) {" +
        "      const notes = db.createObjectStore('notes', {keyPath: 'id'});" +
        "      notes.createIndex('parent_id', 'parent_id');" +
        "    }" +
        "  }" +
        "});")
    public static native JSPromise<IDBDatabase> open(String dbName, int version);
}

public abstract class IDBDatabase implements JSObject {
    @JSBody(params = {"storeName", "value"}, script = 
        "return this.put(storeName, value);")
    public native JSPromise<JSObject> put(String storeName, JSObject value);
    
    @JSBody(params = {"storeName", "key"}, script = 
        "return this.get(storeName, key);")
    public native JSPromise<JSObject> get(String storeName, String key);
    
    @JSBody(params = {"storeName"}, script = 
        "return this.getAll(storeName);")
    public native JSPromise<JSObject[]> getAll(String storeName);
}
```

---

## DEVELOPMENT ROADMAP

**Phase 1: Core Editor (Week 1-2)**
1. TeaVM project setup with Maven
2. CodeMirror 6 JSO bindings
3. Basic note CRUD (create, edit, save)
4. IndexedDB integration wrapper
5. Autosave implementation

**Phase 2: Tree Navigation (Week 3)**
6. Tree rendering in sidebar
7. Vim tree navigation (jkhl, a, N, R, M, D)
8. Library system (import/export)
9. Library cache implementation

**Phase 3: Advanced Features (Week 4-5)**
10. LaTeX shortcuts + rendering (KaTeX)
11. Undo/redo tree
12. Attachments (images, PDFs, iframes)
13. Command palette with fuzzy search

**Phase 4: References & TODOs (Week 6)**
14. Note references (`[[...]]`)
15. Dependencies + backlinks
16. TODO system with sidebar panel

**Phase 5: Export & Drawing (Week 7)**
17. PDF export (jsPDF + html2canvas)
18. Excalidraw integration

**Phase 6: Backend (Week 8-9)**
19. Spring Boot API setup
20. User auth (JWT)
21. Sync implementation (last-write-wins)
22. Library sharing endpoints

**Phase 7: Polish (Week 10)**
23. Settings panel
24. Keyboard shortcuts help modal
25. Testing & bug fixes
26. Performance optimization

---

## KEY DESIGN DECISIONS

1. **Local-First Architecture:** All core features work offline, server only for sync/sharing
2. **Last-Write-Wins Sync:** Simple conflict resolution, temporal undo mitigates data loss
3. **TeaVM for Type Safety:** Java provides better type safety and tooling than pure JS
4. **CodeMirror 6:** Battle-tested vim mode, extensible, good performance
5. **100 Library Limit:** Protects server resources without restricting normal use
6. **User-Defined Sharing:** Flexibility in public/private and forkable/read-only permissions
7. **IndexedDB for Storage:** Browser-native, supports large blobs, good performance
8. **Component-Based Architecture:** Modular design for easier testing and maintenance

---

## SECURITY CONSIDERATIONS

**Client-Side:**
- Iframe sandboxing with strict CSP
- User whitelist for embedded content
- XSS prevention in note rendering
- Input validation for all user data

**Server-Side:**
- JWT authentication with short expiration
- Rate limiting on all endpoints
- Library size limits (10MB max)
- User library count limits (100 max)
- SQL injection prevention (JPA)
- HTTPS-only in production

**Data Privacy:**
- End-to-end note content (stored locally)
- Server only stores for sync (encrypted at rest)
- Optional: Client-side encryption before sync
- No analytics or tracking

---

## TESTING STRATEGY

**Unit Tests (Java):**
- Note parser (references, TODOs, tags, LaTeX)
- Undo tree operations
- Library cache eviction
- Sync conflict detection

**Integration Tests:**
- IndexedDB operations
- API endpoints (Spring Boot)
- Sync roundtrip (client → server → client)

**E2E Tests:**
- Note creation and editing
- Tree navigation
- Library import/export
- Multi-device sync

**Performance Tests:**
- Large library loading (1000+ notes)
- Cache eviction under memory pressure
- Concurrent API requests

---

## OPEN QUESTIONS

1. ~~Delete behavior - recursive or orphan?~~ **RESOLVED: Recursive**
2. ~~Import behavior - merge or new library?~~ **RESOLVED: New library with new IDs**
3. ~~Image storage - base64 or Blob?~~ **RESOLVED: Blob in IndexedDB**
4. ~~TODO dates - yes or no?~~ **RESOLVED: Priority only (post-MVP for dates)**
5. ~~Drawing mode - inline or separate?~~ **RESOLVED: Inline with Excalidraw modal**
6. ~~LibreOffice - keep or drop?~~ **RESOLVED: Drop (out of scope)**
7. ~~Sync strategy?~~ **RESOLVED: Last-write-wins**
8. ~~Sharing permissions?~~ **RESOLVED: User-defined (public/private, forkable/read-only)**
9. ~~Library limits?~~ **RESOLVED: 100 per user**

---

## NEXT STEPS

1. Set up TeaVM Maven project structure
2. Create JSO bindings for CodeMirror 6
3. Implement basic Note and Library models
4. Set up IndexedDB wrapper
5. Build basic editor UI with vim mode
6. Implement tree navigation
7. Add autosave and undo/redo

**Ready to begin implementation!**
