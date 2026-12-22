# Manual Testing

The manual verification procedures for the parts of LorisUI that unit tests cannot reach (no native context, GPU device or `VkDevice` in tests); the architectural reasons and the accepted gaps are in `architecture.md` › Known Architectural Concerns.

## Running the Examples

The `examples` project is the manual test bed. It has six run tasks, one per host and graphics API:

| Task | Host and graphics API |
|------|-----------------------|
| `./gradlew runJme3Example` | jME, default `ANGLE_GLES3` renderer (OpenGL ES 3 pair) |
| `./gradlew runJme3Gl3Example` | jME, `LWJGL_OPENGL33` (OpenGL 3 pair) |
| `./gradlew runLwjglSdlGl3Example` | LWJGL, SDL3 + OpenGL 3 |
| `./gradlew runLwjglGlfwGl3Example` | LWJGL, GLFW + OpenGL 3 |
| `./gradlew runLwjglSdlGpuExample` | LWJGL, SDL3 + SDL_GPU |
| `./gradlew runLwjglSdlVulkanExample` | LWJGL, SDL3 + Vulkan |

- Run them one at a time, or all six at once with `./gradlew runAllExamples` (each in its own JVM; the task fails naming every failed example once all have exited).
- For SDL_GPU and Vulkan, pass `-Dlorisui.example.gpuDebug=true` (also to `runAllExamples`): SDL_GPU creates its device in debug mode with validation, Vulkan enables `VK_LAYER_KHRONOS_validation` (from the Vulkan SDK) with a debug messenger. Checks run with it must produce no validation errors.
- The five shared screens are used: `ExampleScreen` (components, the "Canvas" tab, "Hide UI", the "Focus" button), `ExampleFocusScreen` (keyboard navigation and focusable components, reached through "Focus", left through "Back"), `ExampleScrollScreen` (the panel scroll position, reached through "Scroll" on the focus screen, left through "Back" to the focus screen), `ExampleLineScreen` (lines and arrows, and panel opacity, reached through "Lines" on the focus screen, left through "Back" to the focus screen) and `ExampleImageScreen` (image rotation, tint and offset, reached through "Image" on the focus screen, left through "Back" to the focus screen).
- In the jME examples F1 toggles the UI (removing and re-adding the display, so it also exercises re-attach); "Hide UI" removes the display from inside a frame. In the LWJGL examples "Hide UI" closes the display for good.

## Native Lifecycle

Verified by hand with the six examples, one at a time or all at once with `runAllExamples`:

1. Context creation and destruction.
2. Impl shutdown.
3. Font replay.
4. GL and GLES texture upload and deletion.
5. GPU texture upload and release, and the SDL_GPU frame.
6. The GLES draw path under ANGLE (see [OpenGL ES under ANGLE](#opengl-es-under-angle)).
7. The Vulkan pipeline, uploads, synchronization, swapchain recreation and teardown (see [Vulkan](#vulkan)).
8. SDL text-input delivery.
9. Native GLFW callback chaining.
10. Re-attach (jME, F1).

## OpenGL ES under ANGLE

The GLES3 draw path under jME's ANGLE renderer (and the ANGLE drivers per platform) is verified only by running:

1. `runJme3Example`,
2. side by side with `runJme3Gl3Example` and the LWJGL examples, comparing the output.

Last checked with jME 3.10.0-beta3.

## SDL_GPU

1. GPU release before submit: in the SDL_GPU example, press "Hide UI" (ideally with `-Dlorisui.example.gpuDebug=true`). Closing the display inside a frame releases GPU resources at the end of `render`, before the application submits that frame's command buffer; there must be no validation error or crash.

## Vulkan

Run `runLwjglSdlVulkanExample` with `-Dlorisui.example.gpuDebug=true`; every check must pass without validation errors. The Vulkan classes cannot be constructed in tests, so these paths behind a successful construction are checked only by hand (the shared display base behavior stays covered by the SDL3 + OpenGL 3 tests):

1. The display's close-during-frame logic: `skipFrameDraw`, the restored frame flag and the deferred release ("Hide UI").
2. Its render check order: its own state checks, then the renderer's command-buffer checks.
3. Calls before `initialize()`.
4. `close()`, and registration after `close()`.
5. The pipeline, uploads, synchronization, swapchain recreation (resize the window) and teardown (see [Native Lifecycle](#native-lifecycle)).

On macOS additionally:

6. Loader sharing: SDL and LWJGL must load the same Vulkan library (the example passes LWJGL's loaded library path to `SDL_Vulkan_LoadLibrary`).
7. Vulkan 1.3 (dynamic rendering) support in the MoltenVK build shipped with LWJGL 3.4.3, which is unverified so far.

## Keyboard Navigation

What this covers: the focusable renderers (registration, focus looks, popup and combo scopes, the internal combo popup ID, the one-frame input activation, `clearActiveID` after the widget and before a disabled input's widget, `beginDisabled` around inputs and the whole combo, `AllowWhenDisabled` clicks), the always-on focus frame in `ImGuiRenderer`, the forwarded navigation actions (focusable-components check (14)), the Tab diversion in the five variants (`SdlKeyEvents` reads native event memory; foreign-window Tab) and the host capture.

The pass uses both example screens. On `ExampleScreen`:

1. Tab and Shift+Tab through the screen:
   1. the disabled `progress_minus` is skipped;
   2. inputs get a caret and keep their edit when tabbed off;
   3. Enter opens the combo, Tab and Up/Down move through its items, Enter selects and returns to the combo, Escape closes and returns;
   4. the selected tab keeps its anchor;
   5. a button re-enabled while focused runs its hover action again.
2. Held Tab across inputs at a low frame rate: no stray caret, the focus matches the active input.
3. Ctrl+Tab does nothing.

On `ExampleFocusScreen`:

4. The two inputs in one panel keep separate edits.
5. The modal traps Tab, and Escape does not close it.
6. A click only sets the anchor.

Host keys:

7. While a button is focused, Escape is consumed: no jME exit and no GLFW close.
8. After the focus is cleared, F1 and Escape reach the game.

The keyboard-navigation checks have not been verified yet (pending the first manual pass).

## Focusable Components

On `ExampleFocusScreen`, on all six examples:

1. Disabled look: the disabled `TextInput` is dimmed with its disabled style; the `NumberInput` and `ComboBox` are dimmed with their normal styles.
2. Tab and Shift+Tab skip all three.
3. A click on one neither edits nor opens it, and the next Tab continues after it.
4. "Toggle (3 s)" makes them reachable again.
5. Disabling while in use: the row starts disabled, so first re-enable it as in check 4. Press "Toggle (3 s)" again and, within the 3 s, start editing one of its two inputs, or expand its combo with Enter or open it with a click, and let the toggle disable it: editing stops with no stray caret, no typed character and no captured keys (in the jME examples F1 toggles the UI), or the list closes. Press "Toggle (3 s)" once more to re-enable the row: Tab works, a combo expanded with Enter gets its look back without expanding, and one opened with a click stays closed.
6. A request releases an edited input: click "Focus number (3 s)", tab to the text input and type until the request lands. The text input loses its caret and keeps its edit, the number input starts editing, and further keys reach only the number input.
7. "Focus number" gives the number input the caret. When pressing the button with Enter, tap the key: held past the key-repeat delay, Enter also submits the focused input (check 13.7).
8. "Focus modal" opens the modal with the caret in its input. Tap Enter here too: held past the key-repeat delay, it submits the modal input, which closes the modal again.
9. "Focus hidden tab" focuses nothing, and switching to tab 2 a moment later does not focus its button.
10. On the first switch to the focus screen in a run, the text input gets the caret from `onStartScreen`, and again on later visits.
11. The status text follows Tab, shows an input edited after a mouse click but not a clicked button, shows the combo while Up/Down moves through its items, and clears on Escape.
12. Navigation off: add a temporary, uncommitted `imGuiJmeDisplay.setKeyboardNavigationEnabled(false);` right after the display is constructed in `LorisJme3Example.simpleInitApp()` (shared by both jME examples; in an LWJGL example, `display.setKeyboardNavigationEnabled(false);` after the display is constructed in `runUi`), run a jME example and revert the call afterwards:
    1. Space does nothing for LorisUI, Tab does nothing for LorisUI while no input is being edited, and Enter only submits an edited input (the "Submitted:" line updates); while an input is being edited (click into it), Tab and Shift+Tab move the focus on or back and keep the edit;
    2. the request buttons and `onStartScreen` still focus their targets;
    3. the status text still follows a mouse-edited input;
    4. keys are not captured while a button is focused: select tab 2 and press "Focus hidden tab", so the status text shows "button 2", then press F1, which hides the UI (F1 again shows it);
    5. last, Escape is not taken by LorisUI either: with a button still focused, it reaches jME and exits the example (in the GLFW example it closes the UI).
13. Submit on Enter (the "Submitted:" line shows the input's name and value after each submit):
    1. Tab into the text input, type, and press Enter. "Submitted:" shows `text input: <new value>` once, with the committed value, the caret is gone, "Focused:" clears, and the next Tab continues after the input.
    2. Keypad Enter does the same, on the number input, in all six examples (jME keypad delivery included).
    3. Enter without an edit submits the current value.
    4. Enter after a mouse click into the field submits.
    5. Space types a space and never submits.
    6. Modifiers, one expected result each (with an edit before each key):
       - Shift+Enter ends the editing, commits the value and submits.
       - Ctrl+Enter ends the editing, commits the value and submits.
       - Alt+Enter keeps the input being edited (the caret stays) and does not submit.
       - Super+Enter, where the OS delivers it, keeps the input being edited and does not submit.
       - Ctrl+Shift+Enter keeps the input being edited (Dear ImGui matches no chord) and does not submit.
    7. Held Enter submits once:
       - with an edit, hold Enter: the editing ends and "Submitted:" updates once;
       - with the default activation key Enter (the examples keep it), hold Enter on "Focus number": the number input gets the caret, and after the key-repeat delay its editing ends and "Submitted:" updates once, to `number input: <value>`.
    8. A character typed in the same frame as Enter, at a low frame rate, is included in the submitted value.
    9. In the number input, clearing the text or typing `-` and then pressing Enter submits the unchanged value. Typing `150` submits `99`.
    10. The disabled row never submits while it is disabled. After "Toggle (3 s)" it submits as `disabled text input` or `disabled number input`. When it is disabled mid-edit (the procedure of check 5), a later Enter does not submit.
    11. "Focus modal", type, Enter: the modal closes and "Submitted:" shows the modal input's value.
    12. Escape, a click elsewhere and Tab off an edited input don't submit. At a low frame rate, a click elsewhere and Enter in the same frame don't submit either (the edit is committed, and "Submitted:" is unchanged).
14. Forwarded navigation actions, in the jME examples, on both example screens. Make a temporary, uncommitted edit in `LorisJme3Example.simpleInitApp()` (shared by both jME examples): call `imGuiJmeDisplay.setKeyboardNavigationEnabled(false)`; before `guiViewPort.addProcessor` add a `RawInputListener` to the input manager that forwards key presses (not repeats) to `imGuiJmeDisplay.performNavigationAction`: Page Up as `FOCUS_PREVIOUS`, Enter as `ACTIVATE`, F2 as `CANCEL`, and Up and Down as `UP` and `DOWN`; and add a `KeyTrigger(KeyInput.KEY_TAB)` input mapping whose `ActionListener` logs every press and every release it receives and forwards `FOCUS_NEXT` on a press. Escape stays jME's exit. Run a jME example, then revert the edit. On `ExampleScreen`, each input's counter (the text input's length, the number input's `/99`) shows its bound value:
    1. On `ExampleFocusScreen`, Tab and Page Up move the focus with wrap-around, and the status text follows.
    2. On `ExampleScreen`, Enter presses a focused button, opens the combo box, and selects an item after Up/Down. F2 in the expanded combo box closes it and returns the focus to it, and F2 elsewhere clears the focus.
    3. No capture while a button is focused: F1 hides the UI (F1 again shows it).
    4. Cancel, on `ExampleScreen`:
       1. Tab into the text input, type a few characters, then press F2. The caret is gone, the input shows its text from before the typing (its bound value), and the length counter never changed.
       2. The same on the number input: type `5` after its value, then press F2. It shows the old value, and the `/99` counter never changed.
       3. Click into the text input, type, then press F2. Same result.
       4. Press F2 right after Tab lands on an input, before typing. No text changes, and the focus clears.
    5. Tab, on `ExampleScreen`, watching the Tab mapping's log:
       1. Click into the text input, type a few characters, then press Tab. The focus moves on by one element, the text stays, the counter updates, and the mapping logs nothing, neither the press nor the release. Shift+Tab while an input is being edited moves the focus back, also with nothing logged.
       2. While no input is being edited (a button has the focus, or nothing has), press Tab: the mapping logs exactly one press and one release, and the forwarded `FOCUS_NEXT` moves the focus by one element. The same when that Tab lands on an input, which then starts being edited: the release is still logged.
       3. Click into an input that a button follows in the focus order, type, then hold Tab for more than one second. The focus walks forward while inputs are being edited and stays on the button once it lands there. Record what the mapping logs for the whole hold. A release logged without its press is the open roadmap item "jME key repeats after a consumed press", not the intended result.
    6. Remove the `setKeyboardNavigationEnabled(false)` call. While nothing has the focus (right after switching to `ExampleScreen`), Tab moves the focus by two elements (the real key and the action the mapping forwards); once an element has the focus, the UI captures Tab, the mapping logs nothing, and each Tab moves the focus by one element.
    7. Stale-commit fix, also without this check's edit and on all six examples, on `ExampleScreen`:
       - Click into the text input, type one character, then delete it with Backspace and keep editing. The length counter stays at its old value throughout (before the fix, it showed the longer length until the editing ended).
       - The same on the number input: append a digit and delete it, and the `/99` counter stays.
       - Then type and press Enter. The counter shows the submitted text's value.
15. Edit action (the "Edited:" line shows the input's name and the text it shows after each change the user makes):
    1. Tab into the text input and type. "Edited:" shows `text input: <text>` after every change, also after Backspace, Delete, a cut and a paste, while "Submitted:" stays unchanged.
    2. Moving the caret, selecting text, tabbing onto and off an input without typing, and "Focus number" don't change "Edited:".
    3. Type one character and delete it again with Backspace. "Edited:" shows the text with the character, then the text from before the typing.
    4. Type more than 30 characters, then click elsewhere. While the input is edited, "Edited:" shows the whole text; after the click it shows the 30 characters the input kept.
    5. In the number input, replace the text with `150`: "Edited:" shows `number input: 150`. Press Enter: "Edited:" shows `number input: 99`, and "Submitted:" shows the same value.
    6. In the number input, clear the text: "Edited:" shows `number input:` with no text. Click elsewhere: "Edited:" shows the unchanged value again.
    7. Type into an input, then press Escape. The input and "Edited:" show the text from before the typing. Escape right after Tab lands on an input, before typing, doesn't change "Edited:".
    8. With the temporary edit of check 14, type into an input, then press F2: the input and "Edited:" show the text from before the typing.
    9. Typing after a commit reports again: type, click elsewhere, click into the input and type one more character. "Edited:" follows.
    10. The disabled row never changes "Edited:" while it is disabled. After "Toggle (3 s)" its inputs report as `disabled text input` and `disabled number input`.
    11. "Focus modal" and type: "Edited:" shows `modal input: <text>`.

The focusable-components checks have not been verified yet (pending the first manual pass).

## Panel Scroll Position

What this covers: the `PanelRenderer` scroll hooks and `PanelScrollTracker` against a real Dear ImGui context (the scroll range, the whole-pixel scroll and the scrollbar), the content child every panel scrolls in (on a padded nested panel and an unpadded modal popup), backgrounds staying in place while the content scrolls, and requests from another thread.

On `ExampleScrollScreen` (reached through "Scroll" on `ExampleFocusScreen`), on all six examples (the Vulkan one also with `-Dlorisui.example.gpuDebug=true`, without validation errors):

1. On every visit the panel ends at the bottom ("Line 30" visible) and the label reads 1.00.
2. "Top", "Middle" and "Bottom" move the content, and the label reads 0.00, 0.50 and 1.00. "Middle" may read 0.49 to 0.51, because the panel scrolls by whole pixels.
3. The wheel and a scrollbar drag update the label live.
4. Press "Bottom (3 s)", then scroll to the top: the panel jumps to the bottom after 3 s (a request from another thread).
5. Press "Bottom (3 s)", then drag the scrollbar grab to the top and hold it still until well after the 3 s: the panel does not jump. After the release it stays at the top and the label reads 0.00, because the drag dropped the request.
6. In both jME examples, F1 twice ends at the bottom with the label at 1.00 (a new Dear ImGui context, and `onStartScreen()` again).
7. Unpadded panel and content that fits: make a temporary, uncommitted change to the scroll panel (`scroll_content`) in `ExampleScrollScreen`, in this order, and revert it afterwards:
    1. padding 0: re-run checks (1) to (5); the panel's background stays in place while the lines scroll;
    2. still padding 0, with the content cut to 3 lines: the buttons do nothing, and the label stays at 0.00;
    3. padding 10 restored, still 3 lines: the same.
8. Growing content: make a temporary, uncommitted change that replaces the 30 lines by one `Text`, whose supplier joins as many numbered lines as a counter holds (starting at 3) with line breaks, and makes "Bottom" increment the counter before it requests 1.0. Press "Bottom" until the content overflows, and a few times more: every press, including the first one that makes the content overflow, ends with the newest line visible and the label at 1.00. Revert the change afterwards.
9. Modal popup (unpadded): press "Modal":
    1. the modal opens at the bottom ("Modal line 30" and "Close" visible) over its background, and the label reads "Modal: 1.00";
    2. the wheel over the modal then scrolls it and updates the modal value, while its background stays in place;
    3. scroll it up a little, keeping "Close" visible (the modal value below 1.00), press "Close", then "Modal" again: it reopens at the bottom with the modal value at 1.00, because every open requests the bottom again (the old position may show for up to two frames).

The panel scroll position checks have not been verified yet (pending the first manual pass).

## Panel Scroll Direction

What this covers: the four `ScrollDirection` values against a real Dear ImGui context (which scrollbars are shown, which way the wheel scrolls, what is clipped), the wheel take-over of a panel that scrolls only horizontally or has its own scroll speed, and the horizontal scroll position.

On `ExampleScrollScreen`, on all six examples. The strip is the row of cells "Cell 1" to "Cell 12" at the top of the vertical panel (scroll that panel to the top to see it). Below the vertical panel are two panels with the same six rows "Row 1 start ... end 1" to "Row 6 start ... end 6", wider and taller than the panels: the left one scrolls both ways, the right one does not scroll. The label below them reads "Strip:" with the strip's horizontal position, and "Both:" and "None:" with the horizontal, then the vertical position of the two panels.

1. Scrollbars: the strip has a horizontal scrollbar and no vertical one; the vertical panel has a vertical scrollbar only; the left panel has both; the right panel has none and shows only the start of rows 1 to 3.
2. The wheel over the strip scrolls it sideways (down or toward the user scrolls right), the "Strip:" value follows, and the vertical panel around it stays in place, also with the strip at either end. Nothing in the strip or around it moves up or down by a pixel while the wheel turns.
3. Wheel lock: with the pointer over the lines below the strip, turn the wheel up without pause until the strip slides under the pointer and beyond: the vertical panel keeps scrolling and the strip does not move sideways. After a pause of a second, the wheel over the strip scrolls the strip again.
4. A drag of the strip's scrollbar scrolls it and updates the "Strip:" value.
5. The wheel over the left panel scrolls it up and down, Shift with the wheel scrolls it sideways, and both scrollbars can be dragged; the two "Both:" values follow.
6. The wheel over the right panel, and Shift with the wheel, do not move its rows, and the "None:" values stay at 0.00, 0.00. Shift with the wheel over the lines of the vertical panel does not move them sideways.
7. "End" moves the strip to "Cell 12" ("Strip: 1.00") and the left panel to its bottom right corner ("end 6" visible, "Both: 1.00, 1.00"); "Start" moves both back (0.00). The right panel does not move, and "None:" stays at 0.00, 0.00.
8. A horizontal panel whose content fits: make a temporary, uncommitted change that cuts the strip to 3 cells: the strip shows no scrollbar, and the wheel over it scrolls the vertical panel. Revert the change afterwards.
9. A horizontal panel that ignores mouse input: make a temporary, uncommitted change that adds `ignoreMouseInput(true)` to the strip (12 cells): the wheel over it scrolls the vertical panel, and "End" still scrolls the strip. Revert the change afterwards.
10. A panel that does not grab the mouse wheel: make a temporary, uncommitted change that adds `grabsMouseWheel(false)` to the top-level panel (`scroll_panel`): the wheel, also with Shift, scrolls neither the vertical panel nor the strip nor the left panel; their scrollbars can still be dragged, and "Top", "Bottom", "Start" and "End" still move them. The modal popup, which is a top-level component of its own, still scrolls with the wheel. Revert the change afterwards.
11. A top-level panel and a popup that scroll only horizontally: make a temporary, uncommitted change that gives the modal popup (`scroll_modal`) `scrollDirection(ScrollDirection.HORIZONTAL)` and `layout(Layout.HORIZONTAL)`: the modal shows a horizontal scrollbar only, the wheel over it scrolls its lines sideways, and its background stays in place. Revert the change afterwards.
12. Scroll speed: the "-" and "+" buttons below the vertical panel halve and double the speed of the vertical panel ("Vertical speed:") and of the strip ("Strip speed:"), from 0.25 to 4.00, and the button at a limit is disabled. The wheel scrolls each of the two panels by its own speed, the other one is not affected, and at 1.00 both scroll as fast as before any change. The strip still scrolls without moving the vertical panel. No background or row moves by a pixel, and no scrollbar flashes at a panel's edge, while the wheel turns or when a speed changes to or from 1.00. Scrollbar drags and the position buttons work as before at any speed, and a touchpad scrolls slowly at 0.25 without getting stuck.
13. Scroll speed of a panel that scrolls both ways: make a temporary, uncommitted change that adds `scrollSpeed(3f)` in `createWidePanel`: the wheel scrolls the left panel about three times as far per notch as before, also sideways with Shift, and the right panel still does not scroll. Revert the change afterwards.
14. The wheel over a cut-off text: make a temporary, uncommitted change that makes the strip's cell texts wider than their 90 px (`"A long text in cell " + cell`): the wheel over a cell, also sideways or with Shift, scrolls the strip, and the letters do not move inside their cell. Revert the change afterwards.

The panel scroll direction checks have not been verified yet (pending the first manual pass). Which window the wheel scrolls, which scrollbars Dear ImGui enables and the reported positions were checked against a headless Dear ImGui 1.92.7 context (2026-12-08), and so were the scroll distances at several scroll speeds (2026-12-21) and the wheel over a cut-off text (2026-12-22); the drawing, the scrollbar drags and real input events were not.

## Text Wrap Modes

What this covers: `TextRenderer` with `TextFitting` against Dear ImGui's real fonts and text measurement (where lines end, the height of wrapped text, the alignment of every line, the text area of a width of 0 or less) and the unchanged drawing of text that is not wrapped.

On all six examples, on `ExampleScreen`:

1. "Tab 1" (`WORD_WRAP`): below the heading and an empty line, the paragraph is broken after whole words, no line is cut off at the right or reaches under the scrollbar, and the lines are as close together as those of "Tab 3".
2. "Tab 2" (`ELLIPSIS`): below the heading and an empty line, the paragraph is one line that ends with `...` left of the scrollbar.
3. "Tab 3", the labels and the button and tab texts (`NO_WRAP`) look as before: "Tab 3" keeps its own line breaks, and the button and tab texts are centered.
4. Make temporary, uncommitted changes to the text of "Tab 1", and revert them afterwards:
    1. width 100: more and shorter lines, still broken after whole words;
    2. width 100 and a word in the text that is wider than that: the word starts on a new line and is broken inside, and its last part is followed by the next words;
    3. width 300 with `Align.CENTER`, then `Align.RIGHT`, in both wrap modes: every line is centered or right-aligned on its own, and with `ELLIPSIS` and `RIGHT` the dots end at the right edge of the 300 px;
    4. width 0: the lines end left of the scrollbar;
    5. a `color`: every line has it.

Checks (1), (3) and (4.4), and (4.2) and (4.3) in part (a word broken at width 200; `WORD_WRAP` with `CENTER` and `RIGHT`, `ELLIPSIS` with `RIGHT`), were last verified with Dear ImGui 1.92.7 on the GLFW + OpenGL 3 example (2026-12-02), where text that is not wrapped was also compared pixel by pixel with its drawing before the wrap modes existed; the other checks and examples are pending.

## Text Underline

What this covers: the underline of `TextRenderer` against Dear ImGui's real text drawing (where the line sits under each line of text, its width, thickness and color).

On one example (the underline is drawn the same way with every host and graphics API), on `ExampleScreen`:

1. "Tab 3": the green percentage is underlined in green, just below the baseline; the line is as wide as the text and stays centered under it while "+" and "-" change the value.
2. Make temporary, uncommitted changes, and revert them afterwards:
    1. `underline(true)` on the text of "Tab 3" (`NO_WRAP` with its own line breaks): every line is underlined over its own width, the empty line is not, and the text is where it was without the underline;
    2. `underline(true)` on the text of "Tab 1" with `Align.CENTER`, then on that of "Tab 2" with `Align.RIGHT`: every line is underlined over its own width, also the one that ends with the dots;
    3. a `color` on an underlined text: the line has it;
    4. an underlined text in a font of size 40, in a 13 px font and without a font: the line is thicker with the large font, sharp in all three, and crosses the tails of g, j, p, q and y just below the baseline;
    5. `display.setDisplayScale(1.5f)` as for the [display scale checks](#display-scale): the underline is scaled with the text.

Checks (2.1) to (2.5) were last verified with Dear ImGui 1.92.7 on GLFW + OpenGL 3 (2026-12-07), with equivalent texts in a screen of their own drawn into a hidden window and read back; check (1) is pending.

## Text Outline and Shadow

What this covers: the outline and shadow of `TextRenderer` against Dear ImGui's real text drawing (gaps between the copies, what cuts the effects off, their drawing order and how they fade), the clip area of a `Text` layer in a `NONE` panel and the limit on the number of copies.

On one example unless a check says otherwise (the effects are drawn the same way with every host and graphics API), on `ExampleScreen`:

1. "Tab 3": the green, underlined percentage has a black outline and behind it a white shadow, 2 px right and down, with the outlined shape. The underline has both. The text stays centered and where it was while "+" and "-" change the value, and nothing is cut off at the text's own edge.
2. Make temporary, uncommitted changes to the percentage text, and revert them afterwards:
   1. `outlineThickness` 1, 2, 3 and 4: the outline has no gaps or notches, also around the dot of an `i`, the circles of `%` and thin strokes (add `.append(" ij1l.")` to the text);
   2. `shadowOffset(-3f, -3f)`: the shadow is left of and above the outline;
   3. without `outlineColor`: the shadow is a single sharp copy of the letters and the underline.
3. Wrapped and aligned text: make a temporary, uncommitted change that gives the text of "Tab 1" (`WORD_WRAP`) and of "Tab 2" (`ELLIPSIS`) an `outlineColor` and a `shadowColor`, with `Align.CENTER`, then `Align.RIGHT`: every line has both, the dots included, no line's effect covers the letters of another line, and the lines break where they did without the effects. Revert the change afterwards.
4. Text at the panel edge: make a temporary, uncommitted change that gives the paragraph below the image on "Tab 3" `outlineColor(Color.BLACK)`, `outlineThickness(4f)`, `shadowColor(Color.BLUE)` and `shadowOffset(8f, 8f)`: the effects are cut off only at the edges of the tab content's area inside its padding and at its scrollbar, also while the content is scrolled, and nothing of them is drawn over the tab buttons or the padding. Revert the change afterwards.
5. Disabled content: make a temporary, uncommitted change that gives the "-" text of `progress_minus` an `outlineColor` and a `shadowColor`: at 0% the effects are dimmed with the text, and after "+" they are not. Revert the change afterwards.
6. Fading: make a temporary, uncommitted change that adds `opacity(0.5f)` to `tab3_layers`: the percentage fades with its outline and shadow. The outlined text stays stronger than what surrounds it, and the outline shows through its letters, because the copies overlap. Revert the change afterwards.
7. `display.setDisplayScale(1.5f)` as for the [display scale checks](#display-scale): the outline and shadow are scaled with the text and have no gaps.
8. A long outlined text, on `runJme3Example`: make a temporary, uncommitted change that replaces `localizedText("global.tab3.content")` on "Tab 3" by `text("outline ".repeat(50))` with `wrapMode(Text.WrapMode.WORD_WRAP)`, `outlineColor(Color.BLACK)` and `outlineThickness(4f)`, then repeat with 100 and 300 in place of 50. The outline is 3 px, then 1 px, then absent, the letters are all drawn and the example keeps running. Revert the change afterwards.

The text outline and shadow checks have not been verified yet (pending the first manual pass). Where the copies are drawn and cut off, their order, their fading and the copy limit were checked against a headless Dear ImGui 1.92.7 context (2026-12-22); the look on screen was not.

## Panel `NONE` Layout

What this covers: the layer windows of `PanelRenderer` against a real Dear ImGui context: the position, the drawing order and the pointer order of the overlapping components of a `Layout.NONE` panel, and the wheel over them.

On all six examples, on `ExampleScreen`'s "Tab 3":

1. The image, the "+" button, the progress bar and the percentage all start at the top-left corner of the image. The button is drawn over the image, the bar over the left half of the button and the percentage over the bar.
2. The right half of the button shows its hover look under the pointer and counts one hover ("Hovers: n"), and a click on it raises the progress in both progress bars and both percentages.
3. The left half of the button, under the bar and the percentage, shows no hover look, and a click on it changes nothing.
4. The wheel over the button, the bar and the image scrolls the tab's content, like the wheel over the text below.
5. Switching to another tab and back shows the four components as in check (1).

The panel `NONE` layout checks have not been verified yet (pending the first manual pass).

## Lines and Arrows

What this covers: the drawing of `LineRenderer` with Dear ImGui's real draw list, and lines above other components in a `Layout.NONE` panel.

On one example (lines are drawn the same way with every host and graphics API), on `ExampleLineScreen`, whose status text names the current style:

1. "Line", "Thickness", "Color", "Arrow" and "Head" change every line and arrow at once, except the brown one at the bottom right.
2. Horizontal and vertical lines are sharp at every thickness, and so are their dashes and dots.
3. Dashes and dots continue around the corners, and the line that turns back sharply has no long spike at its corner.
4. Every arrow points along its last segment, with its tip at the same point in all three arrow styles, and there is no gap between a solid line and its head.
5. In the translucent red, a solid line is not darker at its right-angled corners or where it meets its head. It is darker only where it crosses itself, at the sharp corner.
6. The "Clicks" button shows its hover look and counts a click also under the arrow that crosses it.
7. "Move" moves the end of one arrow, and resizing the window moves the end of another; neither stays clipped.

Checks (2) to (5) and the click of check (6) were last verified with Dear ImGui 1.92.7 on GLFW + OpenGL 3 (2026-12-21), for a part of the style combinations, with the screen drawn into a hidden window and read back; checks (1) and (7) and the hover look of check (6) are pending.

## Panels That Ignore Mouse Input

What this covers: `Panel.ignoreMouseInput` against a real Dear ImGui context: the mouse passing through a panel that ignores it, a nested button inside it still taking the mouse, and the wheel and the keyboard over it.

On all six examples, on `ExampleScreen`'s "Tab 3", where the tinted overlay over the whole layered area ignores mouse input and holds the "-" button:

1. The right half of the "+" button, under the overlay, shows its hover look under the pointer, counts one hover ("Hovers: n"), and a click on it raises the progress, as in the [panel `NONE` layout checks](#panel-none-layout) (2).
2. The "-" button shows its hover look under the pointer, counts one hover, and a click on it lowers the progress in both progress bars and both percentages.
3. The wheel over the overlay, also over the "-" button, scrolls the tab's content.
4. Tab reaches the "-" button, which shows its focus look, and the activation key lowers the progress.

The checks of panels that ignore mouse input have not been verified yet (pending the first manual pass).

## Panel Opacity

What this covers: `Panel.opacity` against a real Dear ImGui context: the fading of everything in a panel, and the mouse, keyboard, popups and layout at opacity 0.

On all six examples:

1. On `ExampleLineScreen`, "Opacity" in the bottom row cycles the drawing panel through 1, 0.5 and 0. At 0.5 its background, lines, arrows and the "Clicks" button with its image and text are faded together, and what lies below shows through what is drawn over it. At 0 nothing of the panel is drawn. The rows below it never move.
2. At 0.5 the "Clicks" button shows its hover look, counts clicks and is reached with Tab. At 0 it shows no hover look, a click where it is changes nothing (the count is the same at 1 again), and Tab skips it.
3. On `ExampleFocusScreen`, "Open modal" fades the modal popup in over about half a second, and so does every later opening after "Close". "Focus modal" fades it in too, with the caret in its input from the start, and after a submit with Enter the next opening fades again.

The next checks need an opacity that reaches 0 while something is in use. Where they say "blinking", add, temporarily and uncommitted, `.opacity(() -> System.nanoTime() / 3_000_000_000L % 2 == 0 ? 1f : 0f)` to the named panel, which then is visible and invisible in turns of 3 s, and revert it afterwards.

4. `focus_inputs` blinking: type in the text input until it vanishes. The editing ends, further keys are not captured (in the jME examples F1 toggles the UI), "Focused:" clears, Tab skips both inputs, and the text input keeps what was typed. When the row is back, the focus does not return by itself.
5. `row4_combo` on `ExampleScreen` blinking: open the combo box and wait. The list closes when the box vanishes, and does not reopen.
6. `row1` on `ExampleScreen` blinking: hold the mouse button on "+" until the row vanishes, then release: the progress does not change, and "Hovers: n" does not grow while the row is invisible.
7. `scroll_content` on `ExampleScrollScreen` blinking: drag the scrollbar grab until the panel vanishes and keep moving the mouse with the button held. When the panel is back, it no longer follows the drag, and it has moved at most one step since it vanished. While it is invisible, the wheel does not scroll it.
8. The modal popup of `ExampleFocusScreen` blinking (in place of its `opacity(this::modalOpacity)`): while it is invisible, the dark layer behind it stays, nothing behind reacts to the mouse, Tab or the activation key, and the popup stays open: it is back 3 s later.
9. Nested panels and popups: make a temporary, uncommitted change that adds `opacity(0.5f)` to `line_panel`, and cycle "Opacity": the whole panel is faded, and at 0.5 the drawing is fainter than the rest of it. Then add `opacity(0.5f)` to `example_panel`: the whole panel is faded, also the open combo box list. Revert the changes afterwards.

The panel opacity checks have not been verified yet (pending the first manual pass). The alpha of what is drawn, the input, popups and scroll requests at opacity 0 were checked against a headless Dear ImGui 1.92.7 context (2026-12-22); the look on screen and real input events were not.

## Image Rotation, Tint and Offset

What this covers: the drawing of `ImGuiBackend.renderTexture` and the image window of `ImageRenderer` against a real Dear ImGui context: rotated and tinted images in every image mode, where their corners are cut off, and the layout and mouse behavior of an image with a rotation or an offset.

On `ExampleImageScreen` unless a check says otherwise; checks (1) and (2) on all six examples, the others on one:

1. "Rotate left" and "Rotate right" turn both images together by 5°, "Rotate right" clockwise. All corners stay visible at every angle, and the 9-slice image has no gaps.
2. "Tint" steps both images through none, red, green, blue and half-transparent white. Every tint shows its color, half-transparent white shows the background through the images, and "Reset" clears the angle and the tint.
3. The status text shows the current angle and tint, and "Back" returns to the focus screen, also with the keyboard.
4. Make temporary, uncommitted changes, and revert them afterwards:
    1. each image mode (`repeat`, `fit`, `subImage`, `sprite`, `spriteResize`, `subImageResize`) turned by 30°: the whole picture is turned, without gaps;
    2. a turned image without an offset in a padded panel: its corners are cut off at the edge of the panel's content, inside the padding;
    3. a turned image in a vertical, a horizontal and a `NONE` panel, partly scrolled out of view: it is drawn up to the edge of the panel's content;
    4. a turned image in a half-transparent panel: it is faded with the panel;
    5. a `repeat` image larger than its panel: it is cut off at the panel's content, upright and turned.
5. With temporary, uncommitted changes, reverted afterwards: an image with an offset moves the next component and the scroll range of its panel, by the same amount at 0° and at 45°.
6. The other shared screens look as before, their panel backgrounds and the canvas included.
7. With temporary, uncommitted changes, reverted afterwards:
    1. a button that a turned corner covers, outside the image's own area, still reacts to the mouse;
    2. in a `NONE` panel, a button below the free space of an offset does not react to the mouse.

The image rotation, tint and offset checks (1) to (7) have not been verified yet (pending the first manual pass). The draw data of upright, untinted images, panel backgrounds and canvases was compared with the earlier drawing, and clip areas, layout and mouse behavior were checked, against a headless Dear ImGui 1.92.7 context (2026-12-22); the look on screen and real input events were not.

## Canvas

What this covers: `CanvasRenderer` (hit-testing, `itemHoverable`, the wheel-consuming child), the native canvas texture paths of the four backends (create, partial update, GL state restore, SDL_GPU and Vulkan uploads, eviction and release) and the wheel withholding in the hosts (see [Not Covered](#not-covered-by-the-examples)).

On all six examples (also with `runAllExamples`, and the Vulkan one with `-Dlorisui.example.gpuDebug=true` without validation errors), on `ExampleScreen`'s "Canvas" tab:

1. The tab shows the canvas with its background.
2. Painted pixels match the swatch exactly.
3. Paint, erase, pan and zoom work.
4. A left, right or middle drag that leaves the canvas keeps painting, erasing or panning until release, and another button pressed mid-gesture changes nothing.
5. In both jME examples, F1 pressed during a left, right and middle canvas drag toggles the UI (no keyboard capture).
6. A drag passing over "Clear" may show its hover look but never clears on release.
7. Zoomed pixels are sharp, except blurred on SDL_GPU.
8. The wheel over the canvas zooms without scrolling the tab content, while the wheel elsewhere in the tab scrolls it, also right after the content was scrolled (wheel lock) and on the first frames after the tab opens.
9. Switching tabs away and back keeps the drawing (eviction and re-upload).
10. Clear works.
11. "Hide UI" and showing it again, and jME re-attach, keep the drawing.
12. No GL state corruption in either jME example.

The canvas wheel take-over was last verified with Dear ImGui 1.92.7 on all six examples (2026-11-19).

## Display Scale

What this covers: Dear ImGui's display size and framebuffer scale under a display scale, the mouse conversion of the SDL and GLFW variants and the fonts rasterized for the scale (see `architecture.md` › loris-ui-imgui).

Add a temporary, uncommitted `display.setDisplayScale(1.5f);` right after the display is constructed in `runUi` of each LWJGL example (`imGuiJmeDisplay.setDisplayScale(1.5f);` right after the display is constructed in `LorisJme3Example.simpleInitApp()` for both jME examples), run all six examples (the Vulkan one with `-Dlorisui.example.gpuDebug=true` without validation errors), repeat with `0.75f` and revert the calls afterwards:

1. The whole UI is drawn 1.5 (0.75) times as large and centered, and text is as sharp as at scale 1. At 1.5 the example's fixed 600 × 400 panel is wider than the 533 × 400 UI screen of the 800 × 600 window, so it overflows at the left and right edges.
2. Hover, clicks, drags and the wheel act on what is under the cursor, also at the window edges: buttons, inputs, the combo box and its items, the tab buttons, the tab content's scrollbar, and the canvas, which paints the pixel under the cursor.
3. A canvas or scrollbar drag that leaves the window and comes back keeps following the cursor; in the GLFW example also while the cursor is outside the window.
4. After resizing the window, the UI still fills it and the cursor still hits its target without being moved.
5. Typing into the text input, its caret and selecting text with the mouse work.

## Aggregated Javadoc Site

The tabbed index page runs only in a browser:

1. Run `./gradlew :javadocs:aggregateJavadocs` and open `javadocs/build/javadocs/index.html`.
2. There is one tab per published library, and the first one is selected.
3. Each tab opens its own library's module page (the package page for the non-modular `loris-ui-jme3`), and the Javadoc search and links work inside the tab.

## imgui-java Upgrade

LorisUI relies on Dear ImGui internals, and the runtime range `[1.92.7.1,1.93)` admits any later 1.92.x, so on every imgui-java upgrade (also within the range):

1. Re-check `BeginCombo`'s `"##ComboPopup"` popup-ID seed.
2. Re-check the `itemHoverable` signature and the early return of the empty-space move path on a hovered item (F1 must still reach the jME example during a left canvas drag).
3. Re-check the canvas wheel take-over: the wheeling window chosen from the hovered window, `ScrollMax` from the previous frame's content size, `SetNextWindowScroll` overriding the wheel's scroll target.
4. Re-check the `clearActiveID` and `SetKeyboardFocusHere` semantics: the request is activated in the next `NewFrame`, and an input requested by navigation is not re-activated while it is active; `clearActiveID` before a disabled input's widget ends the edit cleanly.
5. Re-check `InputTextEx` Enter handling: a single-line Enter (also Ctrl+ and Shift+) sets `validated`/`clear_active_id` and clears the active ID at the end of the widget; key handling is skipped on the just-activated frame and after a click-away; characters are processed before Enter; `Shortcut()` claims only the modifiers of Enter; Enter is read with key repeat (`Shortcut()` with `Repeat`), on the same repeat delay and rate as `isKeyPressed(key, true)`.
6. Re-check the `BeginDisabled` interplay: a block spanning the combo popup and preview child, `AllowWhenDisabled` hover on a disabled input and combo frame, a combo closing while its items are drawn disabled.
7. Re-check the panel scroll assumptions: `ScrollMax` is computed from the previous frame's content size (0 in a window's first frame); `SetNextWindowScroll` is applied in that window's `Begin`, rounded to whole pixels and clamped to `ScrollMax` (the 0.51 px tolerance of `PanelScrollTracker` and the two-decimal label of `ExampleScrollScreen` depend on the rounding); the wheel and keyboard scroll targets are set before `Begin` and replaced by it; the scrollbar is the only thing that moves the scroll inside `Begin` after the requested scroll (the drag rule depends on it, and anything else would drop requests as if the user had dragged).
8. Re-run the manual canvas checks:
   1. wheel take-over: the wheel over a canvas in a scrollable panel runs `wheel()` without scrolling the panel;
   2. no keyboard capture during canvas drags: F1 pressed during a left, right or middle canvas drag still toggles the jME examples' UI.
9. Re-run the manual keyboard checks:
   1. inputs: Tab into a text or number input shows the caret, typing and Tab off keep the edit and deactivate it; holding Tab across inputs at a low frame rate leaves no stray caret; Enter in an edited input submits once, after its value is committed, and ends the editing;
   2. combo boxes: a focused combo opens on Enter at its selected item, Tab, Shift+Tab, Up and Down move with the highlight, Enter selects, closes and returns the focus.
10. Re-run the [focusable-components checks](#focusable-components) (1) to (14) on `ExampleFocusScreen` (check (14) also on `ExampleScreen`).
11. Re-run the [panel scroll position checks](#panel-scroll-position) (1) to (9) on `ExampleScrollScreen`. Then re-check the panel scroll direction assumptions: a content height set with `SetNextWindowContentSize` that fits the window, also above a horizontal scrollbar, leaves it no vertical scroll range and no vertical scrollbar; a window without `HorizontalScrollbar` still has a horizontal scroll range, which `SetNextWindowScroll` holds at 0; the wheel goes to the innermost hovered window that has a scroll range in the wheel's direction, and a child window without one (or with `NoScrollWithMouse`) passes it on; a scroll offset set with `SetScrollY` after `Begin` applies at that window's next `Begin`, unless the wheel sets a new one before; one wheel notch scrolls by five lines of text vertically and two sideways, at most 0.67 of the window (the wheel step constants of `PanelRenderer`). Re-run the [panel scroll direction checks](#panel-scroll-direction) (1) to (14).
12. Re-check the text area assumption of `TextRenderer`: a child window begun with a width of 0 or less is as wide as the available content width plus that width, at least 4 px; then re-run the [text wrap mode checks](#text-wrap-modes).
13. Re-check the top-level panel order assumptions: `CreateNewWindow` puts a `NoBringToFrontOnFocus` window at the back of the display order; `FocusWindow` does not raise such a window; `BringWindowToDisplayBehind` places a window directly behind another in either direction; `EndFrame` keeps the order of root windows.
14. Re-check the `NONE` layout assumptions: a window's own draw list is drawn before those of its child windows; sibling child windows are drawn and hit-tested in the order they were begun; a child begun with `AutoResizeX | AutoResizeY` takes the size of its content; then re-run the [panel `NONE` layout checks](#panel-none-layout).
15. Re-check the text measuring assumptions of `TextMetrics`: `ImGui::CalcTextSize` sums each character's advance per line (`\n` ends a line, `\r` is skipped, a last line counts only with width or as the only line) and rounds the width up with `IM_TRUNC(x + 0.99999f)`; imgui-java passes strings as modified UTF-8, which Dear ImGui decodes to U+FFFD for a NUL and for each surrogate; with a renderer backend without `RendererHasTextures` the atlas preloads the glyph ranges, the tab, the fallback and the ellipsis glyphs and is locked during frames, so any other character is drawn with the fallback advance; the font size is the load size (no style or window font scale is set). Then compare `ImGuiFont.measureX` and `measureY` with `ImGui.calcTextSize` under the pushed font inside a frame, for multi-line, accented, CJK, emoji and tab text.
16. Re-check the display scale assumptions: the SDL3 and GLFW platform backends set `DisplaySize` and `DisplayFramebufferScale` in every `newFrame`; the SDL3 backend takes mouse positions only from `SDL_EVENT_MOUSE_MOTION` events (its global-mouse fallback is not ported, and button and wheel positions are ignored); the GLFW backend takes them only from the cursor position callback, the position it restores on cursor enter and its own `glfwGetCursorPos` poll while the cursor is outside the focused window; every renderer backend (also the GLES3 and Vulkan ports) sizes the framebuffer as the truncated `DisplaySize * FramebufferScale` and scales clip rectangles by `FramebufferScale`; `ImFontConfig.RasterizerDensity` is honored without `RendererHasTextures` and leaves the glyph advances unchanged. Then re-run the [display scale checks](#display-scale).
17. Re-check the input cancel and commit assumptions: `clearActiveID()` called after an input's widget does not make Dear ImGui re-apply the abandoned text in the next frame (the input is still the last item when its active ID is cleared, so it is not reported as deactivated, and `InputTextEx`'s deactivation re-apply does not run); an active input reports an edit exactly when its text differs from the buffer passed in, compared before it deactivates at the end of the widget call (so the Enter and Escape frames still compare). Then re-run focusable-components checks (14.4), (14.7) and (15).
18. Re-check the mouse transparency assumptions: the hovered window is found by testing each window, child windows included, on its own and skipping those with `NoMouseInputs`, so a child without the flag is hovered inside a parent with it; `IsWindowHovered(ChildWindows)` follows the parent chain whatever the flags; `WantCaptureMouse` is false while no window is hovered and no button is held. Then re-run the [checks of panels that ignore mouse input](#panels-that-ignore-mouse-input).
19. Re-check the underline assumptions of `TextRenderer`: text is drawn from its position truncated to whole pixels, and the lines of a text with line breaks are drawn left-aligned and one font size (`GetTextLineHeight`) apart; then re-run the [text underline checks](#text-underline).
20. Re-check the font loading assumptions of `ImGuiRenderer.loadFonts`: `AddFontFromMemoryCompressedTTF` decompresses into a buffer the atlas owns, and its decoder accepts the literal-only stream of `StbCompressedFontData` (header, `0x07` blocks, `05 FA` and the Adler-32); a font added without glyph ranges preloads `U+0020` to `U+00FF`; every `Build()` re-runs the legacy preload without clearing the atlas, and that preload loads each font's `FallbackChar` with `FindGlyph`, which rasterizes the glyph at any font size; a `FallbackChar` changed after the first build does not change the font's fallback glyph. If imgui-java's binding now copies font data and glyph ranges, or supports `RendererHasTextures`, the workaround can go. Then temporarily register a font with glyph ranges beyond Latin-1 (for example Cyrillic) at a size of 128 px or more in an example, and check that those characters draw, also after re-attaching (jME, F1).
21. Re-check the panel opacity assumptions of `PanelRenderer` and `PanelOpacity`: at a style alpha of `Float.MIN_NORMAL` every vertex has an alpha of 0, while popups stay open (at 0 they are closed) and windows lay out their content and keep their sizes and scroll ranges; `getWindowScrollbarID` gives the ID that is active while a window's scrollbar is dragged, and `clearActiveID` right after that window's `Begin` ends the drag, which `NoInputs` alone does not. Then re-run the [panel opacity checks](#panel-opacity).
22. Re-check the text effect assumptions of `TextRenderer` and `TextEffects`: text is drawn from its position truncated to whole pixels (by `textUnformatted` and by a draw list's `addText`); a glyph and a filled rectangle take at most 4 vertices; imgui-java passes a character outside the Basic Multilingual Plane to Dear ImGui as two characters, each of which can be drawn (the copy count relies on it); and a clip rectangle pushed without intersection on a `NONE` layer replaces the layer's clip area, also for the child windows begun in it. Then re-run the [text outline and shadow checks](#text-outline-and-shadow).
23. Re-check the image drawing assumptions of `ImageRenderer` and `ImGuiBackend.renderTexture`: a clip rectangle pushed without intersection on a child window's draw list reaches past that window; `BeginChild` reports a child window that is out of view as not visible, and nothing is drawn in it then; and `ImDrawList::AddImageQuad` gives an upright image the same vertices as `ImGui::Image`. Then re-run the [image rotation, tint and offset checks](#image-rotation-tint-and-offset).

## Not Covered by the Examples

These paths have no example control or are not observable in the examples; they are covered only by unit tests and review (accepted gaps, see `architecture.md`):

1. A display's navigation setter reaching its private backend: verified by review and with the examples.
2. The navigation switch and the `SPACE` activation key end to end: unit tests and review only, apart from the temporary local edits of focusable-components checks (12) and (14); check (14) also forwards every navigation action from the jME examples.
3. The Tab trap of a non-modal `Popup` (no example contains one): `KeyboardFocusTest` and review only.
4. The wheel withholding from the game over an enabled canvas: the jME examples disable the fly camera and no LWJGL example reads the wheel, so it is verified by review only.
5. Content or a panel that changes height in every frame, so a scroll request is never reached and stays applied: `PanelScrollTrackerTest` and review only (the growing content of panel scroll position check (8) settles after each press).
6. Enter that confirms an IME composition: it is expected to be consumed by the IME and not to submit the input, which can be checked only where an IME is available (not verified yet).
7. The order of overlapping top-level panels (a later one in the layout covers an earlier one, also for clicks, and a click raises neither): no example screen has two top-level panels, so it is verified by review only.
