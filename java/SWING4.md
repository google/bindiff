# Building the Swing UI

The [application](ui/src/main/java/com/google/security/zynamics/bindiff/BinDiff.java)
and [tab manager](ui/src/main/java/com/google/security/zynamics/bindiff/gui/tabpanels/TabPanelManager.java)
use Swing 4 in the default Gradle build. Both projects compile their full
`src/main/java` trees. Neither uses the 2.x SDK or an alternate source set.
See [remaining work](#what-remains) before evaluating feature parity.

## Run from the repository root

Tested on Windows with Gradle 8.14.3 on JDK 23.0.1 (Java 11 compilation target)
and yFiles for Java Swing Complete 4.0.0.1. Use a desktop JVM. The offscreen
check opens no windows. Use an authorized local SDK and keep it outside the checkout.

1. Set `YFILES_SWING_JAR` to the absolute path of the Swing Complete JAR under
   the SDK's `lib` directory. Do not use the SDK ZIP or the old `y.jar`.
2. If your SDK requires a separate classpath resource for licensing, set
   `YFILES_SWING_RESOURCES` to its **directory**, not the file. For the tested
   evaluation distribution this was `demos/toolkit/src/main/resources` under
   the SDK root. Leave it unset if not required. Do not copy or commit licensing
   material.
3. With `gradle` on PATH, run:

```sh
gradle -p java clean build --no-scan --no-build-cache --rerun-tasks
```

The first build may need to resolve public dependencies. Add `--offline`
with a populated cache. For a focused rerun, use `gradle -p java :ui:test`.
The normal `check` task also runs these checks. To launch the local UI,
run `gradle -p java :ui:run`. Add `--dry-run` to inspect the task graph
without launching the application.

## Local and release inputs

To populate a dependency cache before mounting a private SDK, run
`gradle -p java resolveDependencies` without the yFiles environment variables.
This resolves public dependencies only. Compiling the UI still requires
`YFILES_SWING_JAR`.

The local SDK is used only for compilation, tests and `:ui:run`. Neither the
SDK nor the private resource directory is included in the development JARs
or archives. Use the Gradle run task, not a standalone development archive.
Do not distribute evaluation builds, share vendor materials, or commit keys.

For `:ui:obfuscatedJar` the release job must additionally supply
`YFILES_SWING_RELEASE_CONFIG`, an approved, private ProGuard configuration
that includes the licensed production input and all required vendor rules.
Both paths used by the Kokoro container must resolve inside its read-only
vendor mount. The release job must stage the updated script and dependencies
in its offline environment. The local checks do not verify this setup.

## Evaluate the result

Require Gradle's `BUILD SUCCESSFUL` and check the
[UI tests](ui/src/test/java/com/google/security/zynamics/bindiff/graph/SwingGraphViewsTest.java)
in `java/ui/build/reports/tests/test/index.html`. Expect 131 test methods and
no failures. GraphImageWriteTest's symbolic link case requires permission to
create a link. If the OS denies it, rerun that suite on a filesystem with
link support. Investigate any other skip. Stop on any SDK or licensing error.
The [Gradle build](ui/build.gradle) tests the same
[Swing classes](ui/src/main/java/com/google/security/zynamics/bindiff/graph/)
that run in the application.

The offscreen checks exercise:

- The [disk-backed loader test](ui/src/test/java/com/google/security/zynamics/bindiff/graph/ProjectGraphLoadingTest.java)
  creates an ordinary diff with two synthetic BinExport files and an SQLite
  database. It loads a call tab, selects a function, opens a paired flow,
  selects a block and switches between tabs. It closes and reopens the flow,
  checks primary-only and secondary-only functions and closes all views.
  Open Call Graph directly from the workspace without a requested address.
  Both panes should show their graphs immediately, without clicking Fit.
  Switch to Combined and verify its initial view too.
- The [call graph loader](ui/src/main/java/com/google/security/zynamics/bindiff/project/diff/CallGraphViewLoader.java)
  on its worker thread with an in-memory project. The manager opens a call
  graph, a one-sided flow without a match and a detached function view.
  Check requested focus after resize, independent and synchronized cameras,
  paired addresses, tab colors, close notifications and reopening.
  Matched labels must occupy separate columns after repeated layout.
  Compare two long labels differing only in their last character on the
  canvas and in a viewport export, especially at 85% and 112.5% zoom.
  Check the exported SVG for text, not just glyph outlines.
- The [tab initializer](ui/src/main/java/com/google/security/zynamics/bindiff/gui/tabpanels/viewtabpanel/ViewTabPanelInitializer.java)
  shared by the call and flow loaders. The driver mounts the application panes
  in a Swing tab, paints them offscreen, clicks the mode, layout and Fit buttons
  and checks selection, focus, splitters and camera state on return. It also
  opens a tab before it has a size and closes one before the queued fit.
  A worker starts a flow view, checks that callbacks run on Swing's event
  thread and verifies failure propagation and interrupt preservation.
  View registration follows tab insertion. Injected failures before and
  after insertion check that cleanup releases the failed tab, preserves
  an existing view at the same addresses and reports the original error.
- Drag a node at fractional zoom. Check both ends of a selected edge move
  together, the bends only move once and cancel restores the starting layout.
  In linked normal views, the corresponding node moves by the same distance.
  The combined view keeps a separate layout. Ctrl-drag on a node moves it;
  Ctrl-drag on a bend moves just that bend. A plain drag on a bend pans.
  Try holding Ctrl before and after moving the pointer over the bend.
  Click an edge to center the farther endpoint. If you drag from the edge,
  distance is measured at release. Shift toggles the edge instead; two
  rapid Shift-clicks should restore the original selection. Check edge
  previews at normal zoom and node previews when zoomed out. Include
  names with angle brackets and hover over a hidden-neighbor count.
- Middle-click or Alt-click a label. Copy part of one column, press Escape
  and check that the graph selection is unchanged. In the comment editor,
  switch between two locations and check that each has its own Undo and Redo.
  With a matched block, check that the column divider leaves the two label
  bounds aligned. Select an unmatched instruction, highlight a search match,
  clear both and compare the restored colors.
- Check the wheel in both scroll and zoom modes. Ctrl swaps the two.
  Alt-scroll pans horizontally. Shift-zoom centers on the selection.
- Drag the background with the left button to pan. Start a Ctrl-drag on empty space
  to add visible nodes to the selection without moving the viewport. Repeat
  the box in reverse and check that selected nodes stay selected. Verify
  Ctrl-click still toggles a single node. Check undo and redo in synchronized
  views with both matched and one-sided nodes.
- Synthetic mouse moves, presses, drags, releases and clicks through the Swing input surface.
  Double-click a function in either side or the combined graph. Verify the
  address order, one-sided calls with the same address, and reuse of an open flow
  tab. Loading a new flow from disk is outside this check.
- With the graph focused, try arrow keys (50 screen pixels per step), M
  (fit), S (zoom to selection), plus and minus. Check linked and independent
  panes at fractional zoom. Repeat an arrow or scroll the wheel to the edge.
  The graph should stay in reach. Reverse direction and check that movement
  resumes immediately without a zoom change.
- Use Ctrl+A to select the visible nodes and Ctrl+C
  to copy selected label text in model order (Command on macOS). An empty
  selection must not overwrite the clipboard. Verify that Undo restores the
  previous selection in one step. The tests dispatch synthetic Swing keys
  to the canvas and capture text locally. Check physical layouts, focus
  transitions, and shortcuts in search fields separately.
- Right-click a function or block in the graph or node sidebar. Check zoom,
  opening a flow view from a function and copying the correct side's name or
  hex address. A one-sided block should not offer the absent side. Test rows
  after sorting and filtering, and empty space below the last row. Offscreen
  tests capture the popup request and copy values without displaying a menu
  or using the system clipboard. Native placement and clipboard access still
  need verification.
- BinDiff's view records, lookup by primary and secondary addresses, tab
  names, icons and graph titles. The [Save As check](ui/src/test/java/com/google/security/zynamics/bindiff/project/diff/ViewOwnershipTest.java)
  transfers just one view between in-memory projects and rejects a foreign
  owner. The separate file checks below use temporary SQLite databases.
- Primary, secondary, combined and layout-only graphs; matched and one-sided
  nodes, parallel edges, filtering, Shift-click and queued selection on close.
- The nine selection actions on the shared graph model: parents, children,
  neighbors, ancestors, successors, inversion and deselecting roots, leaves
  or both. Check both independent and synchronized views, frozen visibility
  and parallel jumps with unmatched edges on either side.
- Search menu and toolbar: check literal and regular-expression searches,
  case sensitivity, visibility and selection filters. Cancel Search Settings
  and check that the menu is unchanged. Repeat with OK. Cycle between nodes,
  then navigate individual occurrences in the results table. Check both sides,
  unmatched items with identical addresses, repeated text, invalid patterns
  and clearing highlights after a border color change. Try independent tabs.
  Matches are line-local. Zero-width matches do not create results.
  Check that only matched characters have an orange background. Include
  repeated occurrences, a blank line and a trailing newline. Pan and zoom
  a secondary-only node, compare the viewport export and clear the query.
  Edit a matching block comment, repeat the search and verify the row
  numbers and stored text after reopening.
- Check jump patterns before and after hide/show and recoloring. Combined
  jumps use solid lines for matches, dashed for primary-only and dotted for
  secondary-only. Each side uses dashes for unmatched jumps. Call edges stay
  solid. Hover over a node to emphasize incident edges and the matching node
  in the synchronized pane. Edge hover stays local. Switch sync off and on,
  move to empty space and switch tabs. Check that search borders survive and
  self-loops and parallel jumps return to their previous line patterns. The
  offscreen test dispatches mouse movements; native pixel parity is pending.
- Color selected, unselected and invisible nodes with synchronization on and
  off. Verify an existing search marker keeps its border, new colors appear
  in the criteria palette, and Reset Default Node Colors restores both sides
  and the combined view, including a flow with just one side. The offscreen
  tests apply the color directly; native chooser interaction is still pending.
- Selection > Select by Criteria: [condition tests](ui/src/test/java/com/google/security/zynamics/bindiff/gui/dialogs/criteriadialog/CriteriaTest.java)
  exercise the tree, seven conditions and nested AND, OR and NOT expressions.
  Check a condition matching only the secondary label: synchronized selection
  should include its pair, independent selection should affect only the focused
  side, and combined mode should search both columns. Undo the whole selection
  in one step. Check that a failed condition does not partly change selection.
- Sidebar: search by name, address or label text and press Enter. Edit a
  comment in a flow tab with an active query. In the node options, switch to
  case-sensitive regex, limit a combined search to one side, and search within
  the last results. Try an invalid pattern, then correct it. Clear the sidebar
  and toolbar highlights independently. Check the filtered/total count,
  match icons and visibility. Press Enter on a selected row to reveal and
  center that node without recording another selection.
  Collapse and reopen the header without losing the filter or selection.
  Right-click it to copy image metadata in call graphs or function details
  in flow graphs. A one-sided flow offers only the present side. Test plain,
  Ctrl, Shift and Ctrl+Shift clicks, and blank space below the last row.
- Filter by match, selection, visibility, side or inclusive address range.
  Set up multiple sort levels, change direction and reset the Sort tab.
  Select after sorting without filtering, then while a selected row is hidden.
  Undo and redo without losing hidden selections. Clear removes the query and
  filters but retains sorting and search options. The checks use actual panels
  offscreen; verify native OK, Cancel, Escape and close separately.
- In Selection History, expand a saved group, then select a different set
  of nodes. Right-click the earlier group to copy its names or addresses.
  Check that each side skips missing members and that an empty result leaves
  the clipboard unchanged. In flow graphs, only addresses are available.
  After Undo, click a member to toggle it without discarding Redo. Select the
  group to restore it, then click it again to clear the selection without
  deleting the saved group. Check a new selection after Undo, the 30-entry limit,
  closing the tab and replacing a graph after a match edit.
- Mode: switch between Normal and Combined (Ctrl+1 and Ctrl+2, Command
  on macOS). Check that toolbar changes also update the radio buttons.
  Disable synchronization (F8), change each camera and select different
  nodes. Re-link in normal mode to merge both selections, or in combined
  mode to adopt the combined selection. Verify Undo and Redo, including
  one-sided nodes. Check that the cameras align at different pane widths.
  Re-link with automatic layout (F5) both enabled and disabled.
- Enable Proximity Browsing (F6). Check parent and child depths around
  a selection, then freeze (F7), change selection and unfreeze. Confirm
  that clearing selection leaves a usable view. Check hidden results,
  printing availability, replacing an edited graph and turning proximity
  off. Click the upper or lower count to reveal only direct hidden parents
  or children, including when an edge runs through the count. After an
  automatic layout finishes, newly revealed nodes should be in view.
  Parallel edges to the same neighbor count once. Counts
  must not enter copied text or selection history. Exercise large-expansion
  confirmation and cancellation on desktop. In F2 > Browsing, change both
  depths with the panes linked. Check zero, ten, and unlimited separately.
  Reopen the dialog to check that a configured depth above ten is preserved.
  At a warning threshold of one, expanding one hidden neighbor should not
  prompt. Switching browsing off asks when there are hidden nodes and the
  current visible edge count meets the threshold. With a threshold of zero,
  both actions ask before revealing hidden nodes. Decline and check that the
  graph stays filtered. A blank threshold must prevent changes on all tabs,
  including layout distances.
  The focused offscreen tests are `gradle -p java :ui:test --tests '*SwingGraphViewsTest.graphModes*'`.
- Graphs menu and toolbar: zoom in and out around the current center, and
  fit selected nodes without including incident edges. An empty selection
  must not move the camera. Include a node present only on the opposite
  side when synchronizing unequal panes.
- Window menu and dividers: check the first usable sizes without a reset.
  Maximize each side (F9/F10), toggle the overviews (F11), and reset the
  active layout (F12). Combined and one-sided views disable the side toggles.
  Verify search and zoom while the secondary pane is expanded.
  Fit a linked graph wider than 400 world units with nodes at negative
  coordinates. Check that **both** overview panes show every visible node,
  including after a drag beyond the old bounds or a match edit.
- Graphs > Graph Settings (F2): blank or zero distances must not change any
  settings. The three layout panels affect the next layout. Scrollbars,
  mouse controls and Edges > Draw bends update the live canvases. Toggle
  the markers on a routed edge before and after selecting it: white turns
  orange, and hiding markers preserves selection and fit bounds. Check
  pan, zoom, hide/show, and viewport and whole-graph exports on both sides
  and in combined mode. The busy-clipboard test uses an in-memory clipboard,
  not desktop data.
- Three layout families, shared and independent cameras, overview splitters,
  title placement and listener removal.
  With synchronized horizontal hierarchical layout, check the combined
  graph's paired nodes: primary-only links use the lower third, shared
  links the middle and secondary-only links the upper third. Compare both
  ends of parallel links, a reverse link and a one-sided node. A reversed
  edge sharing a face with a forward edge must get a distinct port. Check
  that ordinary branches follow the order of their destinations. At a
  two-way split or join with one link per side, reverse the insertion
  order and check that the links still do not cross. Repeat with both
  polyline and orthogonal routing.
  For nested jumps to a one-sided exit, check that the outer branch from the
  matched entry stays outside the inner branches at both ends. Repeat
  with the sides exchanged and the jumps inserted in reverse order.
  For a matched block linked in both directions to a one-sided neighbor,
  check that the two jumps keep their relative order at both ends, even
  with a third block on a parallel path. A self-loop should clear both
  jumps above the block. Repeat with orthogonal routing.
  In vertical layouts the non-loop ports share the middle third. Exact bends
  and order need not match the old SDK.
  Initial layout from the project loaders runs on a detached graph on the
  loader thread. Check the resulting node rectangles and edge routes against
  synchronous layout in both synchronization modes. Close a tab or change a
  pane before completion and check that stale results are ignored. On the
  desktop run each layout from the Graphs menu and cancel one mid-calculation;
  a canceled or failed calculation must not apply partial geometry.
- In Graphs > Graph Settings > Miscellaneous, enable Layout animation. Compare the fast and
  slow endpoints (100 and 1,000 ms) and disable it again. Run a layout
  in combined, linked and independent views with unequal pane widths.
  Switch modes after the layout. Both synchronized modes should fit the
  new geometry without a manual Fit. Independent layouts should leave
  the other cameras alone. In a combined flow, check the shaft of a
  secondary-only jump for visible dots and gaps, including in a PNG export.
  Interrupt a transition with a second layout, Fit, a tab switch, print
  preview or export. The interrupted graph must settle first. Close a
  tab during motion and check that no late event updates a closed pane.
  Follow an edge and navigate to a search hit. Interrupt the motion with
  a mouse wheel gesture; a later frame must not override the new camera.
  With automatic layout enabled, change the proximity selection twice
  before calculation finishes. Check that both independent panes update
  and only the latest result is applied.
  Run the focused tests with
  `gradle -p java :ui:test --tests '*SwingGraphViewsTest.*Layout*' --tests '*SwingGraphViewsTest.*ombinedRoutes*' --tests '*SwingGraphViewsTest.cameraNavigation*'`.
- Compare a dense graph with 999, 1,000, 3,000 and 3,001 visible edges.
  The overview hides edges at 1,000. The main canvas hides edges above
  3,000 only below 10% zoom. Check bend markers at 20% and text at 30%,
  then export the whole graph without changing the viewport.
- Whole graph versus viewport for PNG, JPEG, GIF, SVG and printable pages;
  output dimensions, clipping, destination validation and failure cleanup.
  Each image in an export is encoded to a sibling temporary file before
  any destination is replaced. A paint or encoding failure should leave
  existing files intact. Final moves are per file, not a transaction across
  files. Symbolic links are rejected. An existing hard link to the old image
  must retain its contents. Atomic replacement depends on filesystem support.
  Collapse a pane and check that whole-graph printing remains available.
  Without a usable viewport, printing should offer only Graph and a View
  export should fail before writing any image.
  Whole-graph exports round the left and top down and the right and bottom
  up before adding a 15-pixel margin on each side. A viewport crop keeps
  the inner canvas size and the current pan and zoom.

## Flow graph comments

This version uses a dialog instead of inline editing. Open a flow graph in
a workspace, select one block and choose **View > Edit
Comments**. Pick a side and location (block, above an instruction, or end of
line). Switch locations to draft multiple edits. Cancel should change nothing.
OK updates the labels and enables **View > Save Comments**. Save, close and
reopen to verify the text. Clearing a workspace note removes its row. Clearing
an imported note stores an empty override so the original stays hidden.

The tests use disposable SQLite workspaces and synthetic graphs. They check
label placement, cancellation, search after edits, independent sides at the
same address, both instruction placements, save on close, and a reload into
a fresh model. A forced database error must roll back both edits and leave
them available for retry. The tests exercise the editor panel without opening
a modal dialog. Check instruction colors before and after a search, then
export to SVG and check that instructions and comments remain text.
With Automatic Layout enabled, add a long comment on one side and confirm
both panes leave room for the wider block. With it off, manual positions
should stay unchanged.
Check a stored comment containing CR, LF and CRLF with literal and regex
search. Display line breaks must not rewrite the saved text.

## Save a function view

In a loaded single-function tab use **View > Save View As...**. Choose a
new view name and distinct export names. The app stages a SQLite snapshot
and both exports, then registers the new view with the workspace. Existing
exports can be shared only if their contents match. Overwriting another
view or replacing different exports is not supported. Comments belong to
the workspace: save pending edits separately with **Save Comments** or on
close. Even without pending edits, a loaded view must reject a snapshot
with changed pairings, including when the stored totals are unchanged.
Check the new tab title and icon, then reopen the workspace.
For a standalone function view opened before a workspace, load the workspace
when prompted by Save View As. Existing comments should appear, and editing
should be available without reopening the tab.

The offscreen tests use temporary SQLite workspaces and synthetic protobuf
exports. The [function loader](ui/src/main/java/com/google/security/zynamics/bindiff/project/diff/FunctionDiffViewLoader.java)
reopens a saved copy in a fresh tab manager. Check the view title, both
columns, the connecting edge and a comment saved on only one side. Separate
tests cover direct and preloaded opening with unequal addresses, a new
request with explicit addresses, and missing or replaced databases. Reopening
a pair with no block matches must show the two sides independently and leave
the match list empty. A separate database check keeps an actual pair at
address zero, multiple rows in one block and a block without matched rows.
Save conflict tests cover a late destination, a failed workspace insert and retry.
They do not exercise native dialogs or recovery after process termination.

## Edit basic block matches

In an open, paired flow graph select one unmatched block on each side.
Choose **View > Add Basic Block Match** or use a selected block's context menu.
To split pairs, select one or more matched blocks and choose **Delete Basic
Block Matches**. In unsynchronized side-by-side views, selecting only one
half must not split a pair. Neither operation infers instruction matches.
Check selection Undo and Redo after splitting and rejoining a pair. History
follows the blocks by side and address, not their previous row numbers.
Automatic layout follows the tab setting.
With Automatic Layout enabled, try canceling a match edit during calculation.
The existing panes, selection and any earlier pending edit must stay in place.
Retry the edit, then reopen the view after saving. With Automatic Layout
disabled, editing should not request a layout.

**Save Changes** writes the edited pair in place for a saved view. A new
function view needs a destination first. **Save View As** writes the edits
to the copy only. Comments have separate workspace storage. After a match
save succeeds, a failed comment save leaves the comments pending for retry.
Closing without saving discards pending changes. With unsaved edits in
a standalone tab, cancel the exit prompt and verify that the app and edits
remain open. Repeat after a failed save. On a disposable copy, discard the
edits and check that the workspace remains unchanged on disk.

Run the focused offscreen cases with:

```sh
gradle -p java :ui:test --tests '*SwingGraphViewsTest.manual*' --tests '*SwingGraphViewsTest.unlinkedMatch*'
```

These exercise menu commands in loaded tabs, stale popups, cameras,
discard, rollback and retry, comments, conflicting stored rows and
reopening the copy. Tests inject cancellation, failure and tab closure
at the layout step. They do not exercise the native dialogs.
The model tests cover batch removal, a self-loop and parallel jumps.

With two synthetic function pairs, force an error while saving
the counts. The caller must see the error and a separate connection must still
read the original data. Retry on the same connection, reload, and save again.
Check the manual algorithm by name, retained and cleared evaluation flags,
a large block ID, and removal of the last pair without changing the other
function. A different, unloaded or incomplete target must not replace rows.

## What remains

Ordinary and function-view loaders read synthetic fixtures from disk.
Repeat the workspace and tab checks with representative projects, including
reopening the same view twice. With the super graph debug view enabled,
check that changing tabs, editing a match and closing the tab do not leave a
stale preview or change the graph used for layout.
Text search marks matching node borders and highlights occurrences in the
table and graph labels. Check other fonts, display scales and scripts. Address
lookup is exact hexadecimal. Check native results dialog ownership, hiding and
reopening on tab switches. Verify that canceling or closing the native criteria
dialog after a prior Execute does not repeat the action. The node sidebar
uses a collapsible group of rows. Check native context menus, focus and
modifier keys. Check native match and save dialogs, input, sidebar groups,
placement of proximity counts on dense graphs and responsiveness on large
graphs. Check native layout cancellation during a long calculation, print
device settings and failure handling in export dialogs.
On a visible canvas, manual match edits calculate the replacement layout on
a worker before swapping panes. Visible automatic proximity updates use a
worker with stale-result checks. Constructing panes, snapshotting the graph,
direct event-thread initialization and comment saves still run on the event
thread. The sidebar and history support groups of rows, not nested graph
folding.

Check for direct 2.x references in production and tests from the repository root:

```sh
git grep -n -E '^import (static )?(y|yext)[.]' -- 'java/**/*.java'
```

Expect no matches (exit code 1). This check alone does not establish behavior.
Compare against the old application, finish the remaining behaviors and
verify obfuscation, CI and the packaged runtimes before release.
