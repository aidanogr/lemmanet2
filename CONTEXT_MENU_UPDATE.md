# Context Menu Implementation

## Summary
Added right-click context menu support to the tree view, making the UI more accessible for users who prefer mouse interaction over vim keybindings.

## Changes Made

### New Files Created
1. **ContextMenu.java** - New component for displaying and managing context menus
   - Displays menu at mouse position
   - Supports menu items with actions
   - Supports dividers between menu items
   - Automatically hides when clicking outside
   - Full dark theme styling

### Modified Files

#### TreeOperations.java
- Changed all operation methods from `private` to `public` to allow context menu access:
  - `appendChild()` - Create child note
  - `createNewRoot()` - Create root note
  - `renameNote()` - Rename note
  - `moveNote()` - Move note to different parent
  - `deleteNote()` - Delete note and descendants
  - `exportLibrary()` - Export as .lemma file
  - `importLibrary()` - Import .lemma file

#### TreeView.java
- Added `ContextMenu` instance
- Added `TreeOperations` reference via `setTreeOperations()`
- Added right-click handler to tree nodes
- Added `handleContextMenu()` method to build and display menu
- Added JSO helper methods for context menu events:
  - `ContextMenuHandler` interface
  - `addContextMenuHandler()` for event binding
  - `preventDefaultAndStop()` to suppress browser context menu
  - `getClientX()` and `getClientY()` for mouse position

#### LemmaNetApp.java
- Added `treeView.setTreeOperations(treeOperations)` to wire up the context menu

#### styles.css
- Added context menu styling:
  - `.context-menu` - Menu container with shadow and border
  - `.context-menu-item` - Menu items with hover effects
  - `.context-menu-item.disabled` - Disabled menu item styling
  - `.context-menu-divider` - Separator between menu sections

## Features

### Context Menu Options
Right-clicking any tree node shows a menu with:
1. **New Child Note** - Create a child under the selected note
2. **New Root Note** - Create a new root-level note
3. **Rename** - Rename the selected note
4. **Move** - Move note to different parent
5. **Delete** - Delete note and all descendants (with confirmation)
6. **Export as Library** - Export note subtree as .lemma file
7. **Import Library** - Import notes from .lemma file

### User Experience
- Right-click automatically selects the node before showing menu
- Menu appears at mouse cursor position
- Clicking outside the menu closes it
- Menu items have hover effects
- Consistent with existing dark theme

## Compatibility
- Works alongside existing vim keybindings (a, N, R, M, D, E, I)
- No conflicts with existing functionality
- Provides mouse-based alternative for all tree operations

## Testing Recommendations
1. Right-click various tree nodes to verify menu appears
2. Test all menu options (create, rename, move, delete, export, import)
3. Verify menu closes when clicking outside
4. Confirm menu doesn't interfere with vim keybindings
5. Check menu positioning near screen edges
