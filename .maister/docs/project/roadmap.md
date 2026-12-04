# Development Roadmap

This roadmap lists the open work for LorisUI. Priorities follow the maintainer's goals: use LorisUI in their own games, stabilise the API, publish it as a reusable library, and support more backends. It is a solo project, so the phases are ordered by dependency rather than by date. Completed work is not tracked here; see the git history and the architecture and tech-stack documents for what exists.

## Current State (2026-12-03)
- **Version**: `1.0-SNAPSHOT`, publishable to the local Maven repository only; pre-1.0 API changes are made without shims
- **Modules**: `api` (`lorisui.api`), `imgui` (`lorisui.imgui`), the internal MIT-only renderer ports `imgui-gles3` (`lorisui.imgui.gles3`) and `imgui-vulkan` (`lorisui.imgui.vulkan`), `jme3` (automatic module `lorisui.jme3`), `lwjgl` (`lorisui.lwjgl`), `examples`
- **Components**: Panel, Button, Text, Image, TextInput, NumberInput, ComboBox, ProgressBar, TabbedPanel, Popup, ModalPopup, Spacer, Canvas (thirteen); keyboard navigation (Tab/Shift+Tab, an Enter or Space activation key, Escape, Up/Down in expanded combo boxes) over the built-in buttons, inputs and combo boxes, configured on `Backend`; inputs and combo boxes can be disabled like buttons; text and number inputs submit on Enter that ends their editing (`submitAction`, with navigation on or off); the four are `Focusable` (focus reporting, a focus action run when the focus is gained or lost, and thread-safe focus requests, with navigation on or off); custom components cannot take the focus; panels (and so buttons and popups) report their vertical scroll position and accept thread-safe scroll position requests; a text can shorten lines that do not fit with three dots or wrap them (`Text.WrapMode`); the whole UI can be scaled with a display scale on `Backend` (0.25 to 4, settable through every display)
- **Gaps**: no CI, no remote publishing. There are no unit tests for `imgui-gles3` or `examples`; the native lifecycle (context, Impl objects, fonts, GL, GLES, GPU and Vulkan textures, GLFW callback chaining, re-attach), the GLES draw path under ANGLE, the whole Vulkan path, the keyboard-navigation integration (focusable renderers, disabled inputs and combo boxes, focus requests and the `isFocused()` write-back end to end, the input submit on Enter, Tab diversion in the five renderer variants, host key capture), the canvas's native side (`CanvasRenderer` hit-testing and wheel take-over, canvas texture uploads and eviction on the four backends), the panel scroll renderer path (the `PanelRenderer` scroll hooks against Dear ImGui's real scroll range, rounding and scrollbar), the drawing of wrapped text (`TextRenderer` against Dear ImGui's real text measurement) the `NONE` panel layout (the drawing and pointer order of overlapping components) and the display scale's native side (Dear ImGui's display and framebuffer scale, the mouse conversion in the platform backends, the font rasterization) are verified only manually by running the examples (procedures in `manual-testing.md`); the canvas's wheel withholding from the game is not observable in any example and is verified by review

## Phase 1: Foundation & Build Hygiene
- [ ] **README usage notes** — the README covers the purpose, the modules, the local build and the example run tasks; still to add: the examples' F1 and "Hide UI" behaviour, `-Dlorisui.example.gpuDebug=true` for SDL_GPU or Vulkan validation (the latter needing `VK_LAYER_KHRONOS_validation`), the Vulkan system loader (MoltenVK from LWJGL's natives on macOS), macOS `-XstartOnFirstThread` for the SDL and GLFW examples, the JDK 25 `--enable-native-access` flag, and module-path notes (resources and resource bundles in a named module need an unconditionally opened package; custom renderers add imgui-java and `requires imgui.binding`) `[Effort: S]`
- [ ] **Minimal CI** — run `./gradlew build` on push (GitHub Actions or similar) `[Effort: S]`

## Phase 2: API Stabilisation
- [ ] **jme3 `module-info`** — blocked while jME3 jars split packages `[Effort: S]`
- [ ] **jME HiDPI manual check** — confirm the jME host's logical-size UI on a display with scale > 1 `[Effort: S]`
- [ ] **Fail once for missing images** — a missing or unreadable image fails the screen's render on every draw; cache the failure or report it once `[Effort: S]`
- [ ] **Bundle-name validation (optional)** — reject resource-bundle names containing `.` in `setResourceBundle`, since keys split at the first dot can't resolve them `[Effort: S]`
- [ ] **Popup open-flag protocol (B2)** — redesign how a popup's open state is bound. A `Popup` nested inside a panel uses the inherited `open(Supplier)` binding (default `false`), so it never shows after `open()` unless `open(() -> true)` is also set `[Effort: M]`
- [ ] **Optional or automatic panel IDs (B3)** — panel IDs are required stable keys that must be unique among siblings `[Effort: S]`
- [ ] **Input validation gaps** — `NumberInput.validateInput(null)` is silently ignored while `TextInput` throws `NullPointerException`; min/max/maxLength suppliers that return `null`, or a negative maxLength, fail late (when the value is committed); a `null` `ComboBox.Item.item` fails at draw time `[Effort: S]`
- [ ] **Stale pending input edit** — if a text or number input stops being drawn while it is being edited, or in the frame its editing ends (a hidden tab or a closed popup), its pending edit is kept and committed when the input is next drawn, which can overwrite a value the application set in the meantime; decide whether to commit the edit when the input is hidden or to drop it. A related case: if the text returns to the bound value in the Enter frame itself (for example a backspace and Enter in one frame at a low frame rate), the outdated pending edit is committed and the submit action sees it `[Effort: S]`
- [ ] **Submit modifiers on macOS** — on macOS Dear ImGui swaps Ctrl and Super (`ConfigMacOSXBehaviors`), so the physical keys that submit a text or number input may differ from the documented "Shift or Ctrl submits; Alt or Super never"; check on a Mac and decide the mapping `[Effort: S]`
- [ ] **ComboBox default size** — a `ComboBox` built with neither `size` nor a sized empty-selection label comes out 0×0 `[Effort: S]`

## Phase 3: Publishing
- [ ] **Versioning & changelog** — choose a versioning scheme, add a CHANGELOG, and cut the first non-SNAPSHOT release `[Effort: S]`
- [ ] **Release to a Maven repository** (Maven Central or GitHub Packages) `[Effort: M]`

## Phase 4: Additional Backends & Hosts
- [ ] **Neutral host SPI** — a toolkit-neutral host contract (`UiRuntime`) covering frame begin/end and input capture `[Effort: M]`
- [ ] **Neutral `Font` abstraction (B4)** — `Font` instances come from a specific backend and work only with it `[Effort: M]`
- [ ] **Toolkit-neutral style vocabulary (B6)** — style properties are passed to the backend as given and may be ignored by backends that lack the feature `[Effort: M]`
- [ ] **Second rendering backend** — a non-ImGui implementation of `Backend` that proves `api` is fully toolkit-agnostic `[Effort: L]`

## Future Enhancements
- [ ] More components as the author's games need them (sliders, checkboxes, lists/tables, tooltips)
- [ ] Theming: a shared style/theme object instead of per-component styles
- [ ] Performance: avoid per-pixel `Color` allocation in texture masking, and cache the superclass renderer lookup
- [ ] Optional hover action for `TabbedPanel` tabs
- [ ] **Custom focusable components** — let custom components implementing `Focusable` take part in keyboard focus: a public registration helper in an exported `imgui` package that custom renderers call (wrapping the internal `KeyboardFocus` registration, with public element kinds and result flags such as the focus look, focus start, activation and input focus/release), plus guidance on component-derived ImGui IDs; today only the built-in renderers register, so `Focusable` on a custom component does nothing `[Effort: M]`
- [ ] **Dynamic font sizes** — register a font once and let `Text`, `TextInput` and `NumberInput` pick its size (`font(Font, size)`), with Dear ImGui 1.92's dynamic fonts. Blocked: they need renderer backends that support `ImGuiBackendFlags_RendererHasTextures`, and imgui-java 1.92.7.1's GL3 and SDL_GPU backends, our GLES3 and Vulkan ports, and the binding itself (no `ImTextureData` or texture-update list) do not; without it the atlas is locked after the first frame, a font is baked only at its load size (a size of 0 fails an assertion that ends the JVM) and other sizes are scaled from it. Dynamic fonts would also let a display scale changed after `initialize()` re-rasterize the fonts, which are rasterized for the scale set at `initialize()` today. Revisit when imgui-java exposes texture updates `[Effort: M]`
- [ ] NEAREST canvas filtering on SDL_GPU (per-texture sampler; needs an `ImGuiImplSdlGpu3` port) — canvas pixels are smoothed there today
- [ ] Deferred canvas uploads on the frame command buffer (optional) — today each edited canvas uploads synchronously with its own submission, and on Vulkan a fence wait and a staging allocation per frame, so frames with canvas edits run with one frame in flight
- [ ] Canvas runtime resize (optional) — display size and resolution are fixed when a `Canvas` is built
- [ ] Track new Java LTS releases as they ship (next expected: Java 29, Sept 2027)

---
**Effort Scale**: `S`: 2-3 days | `M`: 1 week | `L`: 2+ weeks

*Generated during Maister initialization on 2026-10-10 from codebase analysis and maintainer goals; trimmed to open work on 2026-10-12; updated 2026-11-02, 2026-11-19, 2026-11-26, 2026-11-27, 2026-12-02, 2026-12-03 and 2026-12-04.*
