# Project Vision

## Pitch
LorisUI is a declarative Java UI library that helps game developers build in-game menus, HUDs and tool screens by describing them as plain component trees (panels, buttons, text, inputs, images, popups, pixel canvases) and rendering them through a pluggable backend. Today that backend is Dear ImGui, rendering with OpenGL 3, OpenGL ES 3, SDL_GPU or Vulkan, hosted in jMonkeyEngine 3 (on its default ANGLE renderer or on OpenGL) or in an application's own LWJGL loop with SDL3 or GLFW.

## Problem Statement
Immediate-mode GUI libraries such as Dear ImGui are fast and flexible. But using them directly couples game UI code to the toolkit's API, the render loop and its global state. Retained-mode alternatives tied to a particular engine are hard to move between engines and are usually heavyweight.

LorisUI separates *what* the UI is (a toolkit-agnostic component model in `loris-ui-api`) from *how* it gets drawn (the backend modules). Game code describes screens once. The backend handles rendering, input, fonts, textures and styling.

## Target Users
- **Primary**: the author's own game projects. LorisUI was extracted from a game codebase.
- **Secondary**: Java game developers, especially jMonkeyEngine users and developers with their own LWJGL loop on SDL3 or GLFW (with OpenGL, SDL_GPU or Vulkan), who want a lightweight, themeable UI layer built on modern Java.
- **Future**: developers on other Java hosts and renderers once more backends exist.

## Key Features
- **Toolkit-agnostic component model** (`api` module, zero external dependencies): `Panel`, `Button`, `Text`, `Image`, `TextInput`, `NumberInput`, `ComboBox`, `ProgressBar`, `TabbedPanel`, `Popup`/`ModalPopup`, `Spacer`, `Canvas`, `Line`, `Arrow`, plus layout, background and style types.
- **Builder-based, declarative screens**: subclass `LorisScreen`, implement `layout()`, and return a `List<Component>`. Layout is recomputed off the render thread when invalidated.
- **Pluggable backend** (`Backend` interface): the port is a toolkit-neutral `render` call that receives the screen's components, plus the toolkit-neutral keyboard-navigation settings (the `ActivationKey`, `ENTER` or `SPACE`, and an on/off switch) and a method that performs a `NavigationAction` as if its key were pressed; textures, fonts and input capture belong to the backend and its host. The Dear ImGui backend is included, rendering with OpenGL 3 (SDL3 or GLFW windows), OpenGL ES 3 (jMonkeyEngine's ANGLE renderer), SDL_GPU or Vulkan 1.3 (SDL3 windows). Each component type has its own renderer and each style type has its own style applier, both looked up in registries with superclass fallback; custom components and styles plug in by registering their renderers and style appliers on the backend or on a host display, which also replaces built-in ones.
- **Keyboard navigation**: Tab and Shift+Tab move the keyboard focus through enabled buttons (including `TabbedPanel` tabs), text and number inputs, combo boxes and the items of an expanded combo box, in draw order with wrap-around, skipping disabled ones (inputs and combo boxes can be disabled like buttons, with an optional disabled style); an open popup or modal and an expanded combo box trap the cycle. The activation key (Enter by default, or Space) presses the focused button, opens the focused combo box and selects the focused item, Up/Down move through an expanded combo box, and Escape closes it or clears the focus. Text and number inputs submit on the Enter that ends their editing. A focused element shows its hovered look, and while something has keyboard focus the hosts keep the keys away from the game. Dear ImGui's own Ctrl+Tab window switching is disabled. Navigation can be switched off and the activation key chosen on the backend, the renderer or any display; a game that uses some of the navigation keys itself switches navigation off and forwards the keys it does not use as navigation actions (`performNavigationAction`), so its menus stay keyboard-navigable without taking the game's keys. Buttons, inputs and combo boxes are `Focusable`: applications read `isFocused()`, run a focus action when the focus is gained or lost, and request the focus with `setRequestsFocus(true)` from any thread, also while navigation is switched off, which turns off only the navigation keys and their key capture; Tab still moves the focus while the UI captures the keyboard, for example while an input is being edited.
- **Pixel canvas**: a `Canvas` shows an application-owned pixel image (for a minimap, a heat map or a sprite editor) whose pixels can be set from any thread, at a fixed display size and resolution with a pannable and zoomable visible region; it reports mouse clicks, drags and wheel motion in image pixels with the pressed `MouseButton`, takes the wheel instead of its scrolling parent and the game, never captures the keyboard, and its pixels match the colors of other widgets on every backend (drawn as sharp squares when scaled, except smoothed on SDL_GPU).
- **Rich image handling**: a sealed `ImageMode` (repeat, fit, sub-image, sprite, nine-slice-style resize variants) and RGB-channel colour masking for recolourable textures; an `Image` can also be rotated, tinted and offset, with values that may change on every draw.
- **i18n**: text is resolved through `BundleKeyResolver` using `ResourceBundle`s.
- **Engine and loop integration**: `ImGuiJmeDisplay` plugs into jMonkeyEngine as a `SceneProcessor` and selects OpenGL ES 3 (jME's default ANGLE renderer) or OpenGL 3 automatically from jME's renderer setting, and four LWJGL displays embed into an application's own window and loop: `ImGuiLwjglSdlGl3Display` (SDL3 + OpenGL 3), `ImGuiLwjglGlfwGl3Display` (GLFW + OpenGL 3, chaining the window's input callbacks), `ImGuiLwjglSdlGpuDisplay` (SDL3 + SDL_GPU, drawing into the application's command buffer) and `ImGuiLwjglSdlVulkanDisplay` (SDL3 + Vulkan, recording into the application's command buffer and swapchain image view). All provide input routing, screen lifecycle hooks (through the host-neutral `ScreenManager`), font registration, and a release-and-reuse lifecycle: a jME display can be removed and attached again, and every display can be torn down safely from inside a frame or a screen hook.

## Success Criteria
- The author's game(s) use LorisUI as their only UI layer, without workarounds.
- The public API is stable, documented (Javadoc) and covered by automated tests.
- The library is published to a Maven repository and can be consumed with a standard dependency declaration.
- At least one additional backend or host is implemented without changing `loris-ui-api`. This shows the abstraction holds.

## Differentiators
- A strict API/implementation split: `loris-ui-api` has no dependencies and is a JPMS module (`lorisui.api`), with internal packages unexported and a documented public API.
- Built on the latest LTS Java (currently Java 25): records, sealed types, pattern matching and JPMS.
- ImGui's performance and maturity, with a declarative, styleable, game-oriented component model on top.

## Constraints
- **`loris-ui-api` must stay dependency-free** and toolkit-agnostic. All toolkit, engine and graphics dependencies belong in backend or host modules.
- **Track the latest Java LTS release** (currently 25). Adopt new language features, but don't target non-LTS releases.
- **Solo developer**: keep process, tooling and CI lightweight.

---
*Generated during Maister initialization on 2026-10-10 from codebase analysis and maintainer input; updated 2026-10-11, 2026-10-12, 2026-11-19, 2026-11-26 and 2026-12-22.*
