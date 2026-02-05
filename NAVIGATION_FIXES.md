# Navigation and Keybinding Fixes

## Summary
Fixed tree navigation behavior and keybindings to match user specifications, and added focus management between tree and editor.

## Changes Made

### 1. H/L Key Behavior (Expand/Collapse)

**Previous Behavior:**
- **H**: Navigate to parent node
- **L**: Navigate to first child node

**New Behavior:**
- **H**: Collapse current node if expanded, otherwise move up (like K)
- **L**: Expand current node if collapsed and has children, otherwise move down (like J)

**Files Modified:**
- `TreeNavigator.java:45-58` - Updated key handlers to call new methods
- `TreeNavigator.java:69-145` - Implemented new navigation logic:
  - `navigateDown()` - J key (unchanged)
  - `navigateUp()` - K key (unchanged)
  - `collapseOrMoveUp()` - H key (new behavior)
  - `expandOrMoveDown()` - L key (new behavior)
- `TreeView.java:259-272` - Added helper methods:
  - `isExpanded(noteId)` - Check if node is expanded
  - `toggleExpand(noteId)` - Toggle expand/collapse state

### 2. Rename Keybinding Fix

**Previous Behavior:**
- **R** (Shift+R): Rename note

**New Behavior:**
- **r** (lowercase): Rename note

**Files Modified:**
- `TreeOperations.java:58` - Changed `case "R":` to `case "r":`

### 3. Focus Management (Ctrl+H / Ctrl+L)

**New Feature:**
- **Ctrl+H**: Focus tree sidebar
- **Ctrl+L**: Focus editor

**Files Created:**
- `FocusManager.java` - New component for focus management
  - Listens for Ctrl+H and Ctrl+L globally
  - Focuses tree container or CodeMirror editor

**Files Modified:**
- `LemmaNetApp.java:12` - Added FocusManager import
- `LemmaNetApp.java:43` - Added focusManager field
- `LemmaNetApp.java:118-119` - Initialize FocusManager in initializeTreeView()
- `index.html:111` - Added `tabindex="0"` to tree-container for focusability
- `styles.css:114-118` - Added focus styles for tree-container (removes outline)

## Keybinding Summary

### Tree Navigation (when tree focused)
- **j**: Move to next visible node
- **k**: Move to previous visible node
- **h**: Collapse node (or move up if already collapsed)
- **l**: Expand node (or move down if no children or already expanded)

### Tree Operations (when tree focused)
- **a**: Append child note
- **N**: Create new root note (uppercase N)
- **r**: Rename note (lowercase r)
- **M**: Move note (uppercase M)
- **D**: Delete note (uppercase D)
- **E**: Export library (uppercase E)
- **I**: Import library (uppercase I)

### Focus Switching (global)
- **Ctrl+H**: Focus tree sidebar
- **Ctrl+L**: Focus editor

### Right-Click Context Menu (unchanged)
All tree operations are also available via right-click context menu

## Behavioral Details

### H/L Navigation Logic

**L key (expandOrMoveDown):**
1. If current node has children:
   - Expand it (if not already expanded)
   - **AND** move to first child (in one action)
2. If current node has no children → Move down (like J - to next sibling/uncle)

**H key (collapseOrMoveUp):**
1. If current node has children AND is expanded:
   - Collapse it
   - **AND** move to parent (in one action)
2. If no children OR already collapsed → Move up (like K - to previous sibling/uncle)

This provides efficient navigation where expand/collapse and movement happen in a single keypress. Both H and L fall back to sequential navigation (K/J) when their primary action isn't applicable.

## Testing Recommendations

1. **H/L Behavior:**
   - Navigate to a collapsed parent node, press L → Should expand AND move to first child (one action)
   - Navigate to an expanded parent, press L → Should move to first child
   - Navigate to a leaf node, press L → Should move down to next sibling/uncle (like J)
   - Navigate to a child of expanded parent, press H → Should collapse parent AND move to parent (one action)
   - Navigate to a collapsed parent, press H → Should move up to previous sibling/uncle (like K)
   - Navigate to a leaf node, press H → Should move up to previous sibling/uncle (like K)

   **Key Point**: Both H and L are symmetric - they perform their primary action (expand/collapse + navigate) when applicable, and fall back to sequential navigation (K/J) when not.

2. **Rename Keybinding:**
   - Select a node in tree
   - Press 'r' (lowercase) → Should prompt for rename
   - Verify uppercase R does nothing

3. **Focus Management:**
   - In editor, press Ctrl+H → Should focus tree (tree keybindings should work)
   - In tree, press Ctrl+L → Should focus editor (vim mode should work)
   - Test on Mac with Cmd+H and Cmd+L

4. **Context Menu:**
   - Verify all operations still work via right-click menu
   - Verify menu appears at cursor position
