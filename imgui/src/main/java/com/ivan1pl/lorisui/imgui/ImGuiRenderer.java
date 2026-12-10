package com.ivan1pl.lorisui.imgui;

import com.ivan1pl.lorisui.api.backend.ActivationKey;
import com.ivan1pl.lorisui.api.backend.NavigationAction;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.api.screen.DeferredRelease;
import com.ivan1pl.lorisui.api.screen.LorisScreen;
import com.ivan1pl.lorisui.imgui.backend.ImGuiBackend;
import com.ivan1pl.lorisui.imgui.impl.BackendAccess;
import com.ivan1pl.lorisui.imgui.impl.ClassPathResources;
import com.ivan1pl.lorisui.imgui.impl.ImGuiState;
import com.ivan1pl.lorisui.imgui.impl.KeyboardFocus;
import com.ivan1pl.lorisui.imgui.impl.PendingNavigationActions;
import com.ivan1pl.lorisui.imgui.impl.StbCompressedFontData;
import com.ivan1pl.lorisui.imgui.renderer.ImGuiColors;
import imgui.ImFont;
import imgui.ImFontAtlas;
import imgui.ImFontConfig;
import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.ImGuiStyle;
import imgui.ImVec4;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiMouseButton;
import imgui.internal.ImGuiContext;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Renders LorisUI screens into a window with Dear ImGui, one frame at a time. This is the common base of the renderer
 * variants, each of which pairs one Dear ImGui platform backend with one Dear ImGui renderer backend.
 *
 * <p>The renderer is the entry point for host integrations, such as the jMonkeyEngine host. A host constructs the
 * variant that matches its window and graphics API: {@link ImGuiSdlGl3Renderer} for an SDL3 window with an OpenGL
 * context, {@link ImGuiGlfwGl3Renderer} for a GLFW window with an OpenGL context, {@link ImGuiSdlGles3Renderer} for an
 * SDL3 window with an OpenGL ES 3.0 context, such as jMonkeyEngine's ANGLE renderer, {@link ImGuiSdlGpuRenderer} for
 * an SDL3 window claimed for an SDL_GPU device, or {@link ImGuiSdlVulkanRenderer} for an SDL3 window created with
 * {@code SDL_WINDOW_VULKAN} and a Vulkan 1.3 device. The renderer owns its own Dear ImGui context and releases
 * everything it created when it is disposed.
 *
 * <h2>Lifecycle</h2>
 * <ol>
 *     <li>Construct the renderer. Construction does not touch Dear ImGui, the window or the graphics API.</li>
 *     <li>Register fonts with the {@code registerFont*} methods. Fonts can be registered only while the renderer is
 *     not initialized. The renderer keeps each font's TrueType data in memory for its whole life, so that the font
 *     can be loaded again on every {@link #initialize()}; this is worth keeping in mind for large fonts, such as fonts
 *     with CJK characters.</li>
 *     <li>Call {@link #initialize()} once the window's graphics context is ready, as the variant describes.</li>
 *     <li>Each frame, forward the window's input events to the variant and call the variant's {@code render} method
 *     once. Between frames, {@link #wantsMouseInput()}, {@link #wantsKeyboardInput()} and
 *     {@link #isHoveringScrollablePanel()} report which input the UI consumes. The SDL3 variants start and stop SDL
 *     text input for their window themselves, as each variant describes.</li>
 *     <li>Call {@link #dispose()} before the window or its graphics context is destroyed. It releases the Dear ImGui
 *     context, the platform and graphics resources of the renderer, and every texture the backend has loaded.</li>
 *     <li>Optionally call {@link #initialize()} again to show the UI again. The registered fonts are restored, and the
 *     {@link ImGuiFont} instances returned at registration stay valid.</li>
 * </ol>
 * {@link #initialize()} and {@link #dispose()} cannot be called while a frame is being rendered, for example from a
 * component callback; a host that wants to tear the UI down from inside a frame must defer the teardown until the
 * variant's {@code render} method has returned.
 *
 * <p>Dear ImGui UI state, such as selected tabs, scroll positions, open popups and keyboard focus, starts fresh after
 * {@link #dispose()} and {@link #initialize()}. State held by LorisUI components and their bindings is not affected,
 * except that {@link com.ivan1pl.lorisui.api.component.Focusable#isFocused()} becomes {@code false}. LorisUI's panel
 * scroll state is not affected either: a panel's reported scroll positions keep their last values and a pending
 * request stays pending, as described for
 * {@link com.ivan1pl.lorisui.api.component.Panel#setVerticalScrollPosition(float)}.
 *
 * <p>Every method that talks to Dear ImGui first makes the renderer's context current and leaves it current when it
 * returns. An application that uses a Dear ImGui context of its own must make that context current again after calling
 * the renderer. Only one renderer may be in use at a time.
 *
 * <p>Initializing a renderer can change global state of its windowing library, such as SDL hints or GLFW's monitor
 * callback; each variant documents these effects.
 *
 * <h2>Keyboard navigation</h2>
 * Tab and Shift+Tab move LorisUI's keyboard focus through the screen's enabled buttons, text and number inputs and
 * combo boxes, as described for {@link com.ivan1pl.lorisui.api.backend.Backend}. Choose the key that activates the
 * focused element with {@link #setActivationKey}, turn the navigation keys off with
 * {@link #setKeyboardNavigationEnabled}, forward the navigation keys that the game does not use with
 * {@link #performNavigationAction}, and use {@link #wantsKeyboardInput()} to keep the key events that the UI captures
 * from the game. The renderer reports the focus and grants focus requests through
 * {@link com.ivan1pl.lorisui.api.component.Focusable}, also while navigation is disabled.
 *
 * <h2>Dear ImGui assertions</h2>
 * A failed Dear ImGui assertion terminates the JVM: imgui-java reports it and then calls {@code System.exit(1)}, and
 * execution cannot continue past it. The renderer disables the assertions of Dear ImGui's error recovery, so an
 * exception thrown while a frame is drawn reaches the host as an exception instead; assertions that error recovery
 * does not cover still terminate the JVM. An application can install its own handler with imgui-java's
 * {@code ImGui.setAssertCallback(ImAssertCallback)}, for example to log the assertion to its own log or choose the
 * exit code; the JVM still terminates once the handler returns.
 *
 * <h2>Threading</h2>
 * The renderer is not thread-safe. All methods must be called on the host's UI thread, the thread that owns the
 * window and its graphics context.
 */
public abstract sealed class ImGuiRenderer
        permits ImGuiSdlGl3Renderer, ImGuiGlfwGl3Renderer, ImGuiSdlGpuRenderer, ImGuiSdlGles3Renderer,
        ImGuiSdlVulkanRenderer {
    // Dear ImGui asserts that font data is longer than this, and a failed assertion terminates the JVM
    private static final int MAX_REJECTED_FONT_DATA_SIZE = 100;

    private final ImGuiBackend backend;
    // The backend's navigation actions, drained by every frame's KeyboardFocus
    private final PendingNavigationActions pendingNavigationActions;
    private final long windowHandle;
    private final List<ImGuiFont> fonts = new ArrayList<>();
    private final KeyboardFocus keyboardFocus = new KeyboardFocus();
    private final DisplayScaling displayScaling = new DisplayScaling();
    private ImGuiContext context;
    private boolean rendering = false;

    ImGuiRenderer(ImGuiBackend backend, long windowHandle) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.pendingNavigationActions = BackendAccess.pendingNavigationActions(backend);
        this.windowHandle = windowHandle;
    }

    /**
     * Reads a TrueType font from a file and registers it with this renderer. The font covers the default glyph
     * ranges, Basic Latin and Latin-1 Supplement ({@code U+0020} to {@code U+00FF}). The file is read during this
     * call. Register only fonts from trusted sources, because Dear ImGui's font loader is not hardened against
     * malicious font data.
     *
     * @param file path of the TrueType file on the file system; must not be null
     * @param size font size in pixels; must be positive
     * @return the registered font, which works only with this renderer
     * @throws NullPointerException     if {@code file} is {@code null}
     * @throws IllegalArgumentException if {@code size} is not positive
     * @throws IllegalStateException    if the renderer is initialized
     * @throws IOException              if the file cannot be read, or is too short to be a font (100 bytes or less);
     *                                  the message names {@code file}
     */
    public ImGuiFont registerFontFromFile(String file, int size) throws IOException {
        checkFontRegistration(file, "file", size);
        return addFont(readFile(file), file, size, ImGuiFont.DEFAULT_GLYPH_RANGES);
    }

    /**
     * Reads a TrueType font from a file and registers it with this renderer. The font covers the given characters in
     * addition to Basic Latin and Latin-1 Supplement, as described for {@link ImGuiFont}. The file is read during this
     * call. Register only fonts from trusted sources, because Dear ImGui's font loader is not hardened against
     * malicious font data.
     *
     * @param file        path of the TrueType file on the file system; must not be null
     * @param size        font size in pixels; must be positive
     * @param glyphRanges characters to include in addition to Basic Latin and Latin-1 Supplement, in Dear ImGui's
     *                    zero-terminated range-pair format (see {@link ImGuiFont}); must not be null
     * @return the registered font, which works only with this renderer
     * @throws NullPointerException     if {@code file} or {@code glyphRanges} is {@code null}
     * @throws IllegalArgumentException if {@code size} is not positive, or if {@code glyphRanges} has no range, is not
     *                                  zero-terminated or has a range whose first code point is above its last
     * @throws IllegalStateException    if the renderer is initialized
     * @throws IOException              if the file cannot be read, or is too short to be a font (100 bytes or less);
     *                                  the message names {@code file}
     */
    public ImGuiFont registerFontFromFile(String file, int size, short[] glyphRanges) throws IOException {
        Objects.requireNonNull(glyphRanges, "glyphRanges");
        checkFontRegistration(file, "file", size);
        short[] ranges = ImGuiFont.buildGlyphRanges(glyphRanges);
        return addFont(readFile(file), file, size, ranges);
    }

    /**
     * Reads a TrueType font from a class-path resource and registers it with this renderer. The font covers the
     * default glyph ranges, Basic Latin and Latin-1 Supplement ({@code U+0020} to {@code U+00FF}). The resource is read
     * during this call. Register only fonts from trusted sources, because Dear ImGui's font loader is not hardened
     * against malicious font data.
     *
     * <p>{@code resource} is a class-path resource name, where a leading {@code /} is optional. On the module path the
     * resource must be outside any Java package of a named module, or in a package that the application module opens
     * unconditionally ({@code opens pkg;}). A qualified {@code opens pkg to ...} is not enough.
     *
     * @param resource class-path resource name of the TrueType font; must not be null
     * @param size     font size in pixels; must be positive
     * @return the registered font, which works only with this renderer
     * @throws NullPointerException     if {@code resource} is {@code null}
     * @throws IllegalArgumentException if {@code size} is not positive
     * @throws IllegalStateException    if the renderer is initialized
     * @throws IOException              if the resource does not exist, cannot be read, or is too short to be a font
     *                                  (100 bytes or less); the message names {@code resource}
     */
    public ImGuiFont registerFontFromResources(String resource, int size) throws IOException {
        checkFontRegistration(resource, "resource", size);
        return addFont(readResource(resource), resource, size, ImGuiFont.DEFAULT_GLYPH_RANGES);
    }

    /**
     * Reads a TrueType font from a class-path resource and registers it with this renderer. The font covers the given
     * characters in addition to Basic Latin and Latin-1 Supplement, as described for {@link ImGuiFont}. The resource is
     * read during this call. Register only fonts from trusted sources, because Dear ImGui's font loader is not hardened
     * against malicious font data.
     *
     * <p>{@code resource} is a class-path resource name, where a leading {@code /} is optional. On the module path the
     * resource must be outside any Java package of a named module, or in a package that the application module opens
     * unconditionally ({@code opens pkg;}). A qualified {@code opens pkg to ...} is not enough.
     *
     * @param resource    class-path resource name of the TrueType font; must not be null
     * @param size        font size in pixels; must be positive
     * @param glyphRanges characters to include in addition to Basic Latin and Latin-1 Supplement, in Dear ImGui's
     *                    zero-terminated range-pair format (see {@link ImGuiFont}); must not be null
     * @return the registered font, which works only with this renderer
     * @throws NullPointerException     if {@code resource} or {@code glyphRanges} is {@code null}
     * @throws IllegalArgumentException if {@code size} is not positive, or if {@code glyphRanges} has no range, is not
     *                                  zero-terminated or has a range whose first code point is above its last
     * @throws IllegalStateException    if the renderer is initialized
     * @throws IOException              if the resource does not exist, cannot be read, or is too short to be a font
     *                                  (100 bytes or less); the message names {@code resource}
     */
    public ImGuiFont registerFontFromResources(String resource, int size, short[] glyphRanges) throws IOException {
        Objects.requireNonNull(glyphRanges, "glyphRanges");
        checkFontRegistration(resource, "resource", size);
        short[] ranges = ImGuiFont.buildGlyphRanges(glyphRanges);
        return addFont(readResource(resource), resource, size, ranges);
    }

    /**
     * Prepares Dear ImGui for rendering into the window: creates the renderer's Dear ImGui context, loads the
     * registered fonts, initializes the variant's Dear ImGui platform and renderer backends and applies the LorisUI
     * default style. Call it once the window's graphics context is ready, as the variant describes (with an OpenGL or
     * OpenGL ES context current; for SDL_GPU with the window claimed for the GPU device; for Vulkan with the device
     * alive), before the first frame is rendered. After {@link #dispose()} it can be called again.
     *
     * <p>If initialization fails, everything it had set up is released again and the renderer stays uninitialized, so
     * the call can be retried, for example after a transient windowing or graphics failure. A failure caused by a
     * registered font recurs on every retry, because fonts cannot be unregistered.
     *
     * <p>Initializing can change global state of the windowing library, such as SDL hints or GLFW's monitor callback;
     * the variant documents these effects.
     *
     * @throws IllegalStateException if the renderer is already initialized or a frame is being rendered (both checked
     *                               before any state change); if Dear ImGui's platform or renderer backend fails to
     *                               initialize; or if a registered font cannot be loaded, for example because its data
     *                               is not a valid TrueType font
     */
    public void initialize() {
        if (rendering) {
            throw new IllegalStateException("Cannot initialize the renderer while a frame is being rendered");
        }
        if (context != null) {
            throw new IllegalStateException("Renderer is already initialized");
        }
        try {
            context = ImGui.createContext();
            makeContextCurrent();
            ImGui.styleColorsDark();
            convertStyleColorsToLinear();
            ImGuiIO io = ImGui.getIO();
            io.setIniFilename(null);
            io.setLogFilename(null);
            io.setWantSaveIniSettings(false);
            // A renderer exception can leave windows and style stacks open when the frame is closed. Error recovery
            // unwinds them, but with its assert enabled imgui-java's default assert callback calls System.exit(1) and
            // the original exception is lost. The recovery tooltip is disabled too, as it offers to re-enable the
            // assert.
            io.setConfigErrorRecoveryEnableAssert(false);
            io.setConfigErrorRecoveryEnableTooltip(false);
            float displayScale = backend.getDisplayScale();
            displayScaling.reset(displayScale);
            loadFonts(io.getFonts(), displayScale);
            for (ImGuiFont font : fonts) {
                font.loadMetrics();
            }

            initBackends();

            ImGui.getStyle().setWindowBorderSize(0f);
            ImGui.getStyle().setWindowPadding(0f, 0f);
            ImGui.getStyle().setAlpha(1f);
            ImGui.getStyle().setItemSpacing(0f, 0f);
            ImGui.getStyle().setColor(ImGuiCol.ModalWindowDimBg, 0f, 0f, 0f, 0.6f);
        } catch (Throwable failure) {
            DeferredRelease.runAfterFailure(failure, this::release);
            throw failure;
        }
    }

    /**
     * Returns whether the UI wants mouse input, that is whether the pointer is over LorisUI content or a mouse drag
     * started on it. Hosts use this to keep mouse events that the UI handles away from the game.
     *
     * <p>The result describes the most recently rendered frame.
     *
     * @return {@code true} if Dear ImGui wants to capture the mouse; {@code false} if it does not, or if the renderer
     *         is not initialized
     */
    public boolean wantsMouseInput() {
        if (context == null) {
            return false;
        }
        makeContextCurrent();
        return ImGui.getIO().getWantCaptureMouse();
    }

    /**
     * Returns whether the UI wants keyboard input. It does while Dear ImGui wants it, for example while a LorisUI text
     * or number input is being edited, and, while keyboard navigation is enabled, also while an enabled button or
     * combo box has keyboard focus, an enabled text or number input has received keyboard focus, or a combo box is
     * expanded. While navigation is disabled, an input that a focus request gave the focus is reported only once it is
     * being edited, from the frame after it received the focus, so a key pressed in between may reach the game.
     * Likewise, while navigation is disabled, a button or combo box that a
     * {@linkplain #performNavigationAction navigation action} focused is not reported, and an input that a forwarded
     * focus move focused is reported from the frame after its editing starts. Hosts use this to keep key events that
     * the UI handles away from the game. Because the result changes while keys are held, a host should decide a key's
     * release by the key's press rather than by this result: pass the release to the game exactly when the game
     * received the key's press or a repeat of it; otherwise the game sees the key held down, or a release it never saw
     * pressed.
     *
     * <p>The result describes the most recently rendered frame. The keyboard navigation switch is read on every call,
     * so disabling navigation ends the capture that comes from it at once. Tab presses that move the keyboard focus
     * are queued and applied by the next frame, and so are navigation actions. A host must therefore render every
     * frame while it forwards input events or navigation actions to the renderer: if it stops rendering, for example
     * while the UI is hidden, the capture of the last rendered frame stays in effect, so the game keeps losing key
     * events, and the queued Tab presses and actions add up and apply together on the next frame. While the UI is
     * hidden, dispose the renderer, or at least disable keyboard navigation; a text or number input that was being
     * edited still captures the keyboard then.
     *
     * @return {@code true} if the UI wants to capture the keyboard; {@code false} if it does not, or if the renderer
     *         is not initialized
     */
    public boolean wantsKeyboardInput() {
        if (context == null) {
            return false;
        }
        makeContextCurrent();
        return ImGui.getIO().getWantCaptureKeyboard()
                || (backend.isKeyboardNavigationEnabled() && keyboardFocus.wantsCapture());
    }

    /**
     * Returns whether the pointer is over a top-level panel that
     * {@linkplain com.ivan1pl.lorisui.api.component.Panel#isGrabsMouseWheel() takes the mouse wheel} or over an
     * enabled canvas, either of which takes mouse input. A panel that
     * {@linkplain com.ivan1pl.lorisui.api.component.Panel#isIgnoreMouseInput() ignores mouse input} does not count,
     * and neither does a canvas inside it. Hosts use this to decide whether a mouse wheel event belongs to the UI or
     * to the game.
     *
     * <p>The result describes the most recently rendered frame.
     *
     * @return {@code true} if the pointer hovered a top-level panel that takes the mouse wheel or an enabled canvas
     *         that takes mouse input during the last frame; {@code false} otherwise, or if the renderer is not
     *         initialized
     */
    public boolean isHoveringScrollablePanel() {
        if (context == null) {
            return false;
        }
        makeContextCurrent();
        return ImGuiState.hoveringScrollableWindow;
    }

    /**
     * Sets the display scale on the backend this renderer draws with, as described for
     * {@link ImGuiBackend#setDisplayScale}. The default is 1. The variant's {@code render} method still takes the
     * window size in logical window coordinates; the screens receive it in UI pixels.
     *
     * <p>Can be called at any time on the host's UI thread, whether or not the renderer is initialized; the new scale
     * takes effect from the next frame.
     *
     * @param scale display scale, from 0.25 to 4
     * @throws IllegalArgumentException if {@code scale} is below 0.25, above 4 or not a number
     */
    public void setDisplayScale(float scale) {
        backend.setDisplayScale(scale);
    }

    /**
     * Sets the key that activates the keyboard-focused element on the backend this renderer draws with, as described
     * for {@link com.ivan1pl.lorisui.api.backend.Backend#setActivationKey}. The default is
     * {@link ActivationKey#ENTER}.
     *
     * <p>Can be called at any time on the host's UI thread, whether or not the renderer is initialized; the new key
     * takes effect from the next frame.
     *
     * @param activationKey key that activates the focused element; must not be null
     * @throws NullPointerException if {@code activationKey} is null
     */
    public void setActivationKey(ActivationKey activationKey) {
        backend.setActivationKey(activationKey);
    }

    /**
     * Enables or disables keyboard navigation with Tab, Shift+Tab, the activation key, Escape and the Up and Down arrow
     * keys on the backend this renderer draws with. It is enabled by default; disable it on screens where Tab or other
     * keys belong to the game, and forward the navigation keys that the game does not use with
     * {@link #performNavigationAction}. Disabling it turns off the navigation keys and ends the capture that comes from
     * keyboard navigation at once, so a focused element no longer makes {@link #wantsKeyboardInput()} report keyboard
     * input; while it still reports it, for example while a text or number input is being edited, Tab and Shift+Tab
     * still move the focus, and the focus itself keeps working, as described for
     * {@link com.ivan1pl.lorisui.api.backend.Backend#setKeyboardNavigationEnabled}.
     *
     * <p>Can be called at any time on the host's UI thread, whether or not the renderer is initialized; the change
     * takes effect from the next key event or frame.
     *
     * @param enabled {@code true} to enable keyboard navigation, {@code false} to disable it
     */
    public void setKeyboardNavigationEnabled(boolean enabled) {
        backend.setKeyboardNavigationEnabled(enabled);
    }

    /**
     * Performs a keyboard navigation action on the backend this renderer draws with, as described for
     * {@link com.ivan1pl.lorisui.api.backend.Backend#performNavigationAction}. Actions performed before the first frame
     * after {@link #initialize()}, including those performed while the renderer is not initialized, have no effect.
     *
     * <p>Can be called at any time on the host's UI thread, whether or not the renderer is initialized.
     *
     * @param action navigation action to perform; must not be null
     * @throws NullPointerException if {@code action} is null
     */
    public void performNavigationAction(NavigationAction action) {
        backend.performNavigationAction(action);
    }

    /**
     * Releases everything the renderer set up in {@link #initialize()}: every texture the backend has loaded, the
     * platform and graphics resources of Dear ImGui, and the renderer's Dear ImGui context. Call it with the window's
     * graphics context ready, as for {@link #initialize()} (with an OpenGL or OpenGL ES context current; for SDL_GPU
     * with the window claimed for the GPU device; for Vulkan with the device alive), before the window or its graphics
     * context is destroyed.
     * Afterwards the renderer can be initialized again, and the registered fonts stay valid. The keyboard focus is
     * cleared: every {@link com.ivan1pl.lorisui.api.component.Focusable} that had it reports
     * {@link com.ivan1pl.lorisui.api.component.Focusable#isFocused() isFocused()} {@code false} and, as the last
     * release step, runs its focus action with {@code false}; as for a new renderer, pending focus requests are kept
     * however old they are until a frame that draws a button, input or combo box completes.
     *
     * <p>Does nothing if the renderer is not initialized. Every release step runs even when an earlier one fails, and
     * the renderer is uninitialized afterwards in any case.
     *
     * @throws IllegalStateException if a frame is being rendered, for example when called from a component callback;
     *                               nothing is released then
     * @throws RuntimeException      the first failure of a release step, after all other steps have run; failures of
     *                               later steps are added to it as suppressed exceptions
     */
    public void dispose() {
        if (rendering) {
            throw new IllegalStateException("Cannot dispose the renderer while a frame is being rendered");
        }
        if (context == null) {
            return;
        }
        release();
    }

    long getWindowHandle() {
        return windowHandle;
    }

    boolean isRendering() {
        return rendering;
    }

    void makeContextCurrent() {
        ImGui.setCurrentContext(context);
        ImGuiState.currentContextPtr = context.ptr;
    }

    DisplayScaling getDisplayScaling() {
        return displayScaling;
    }

    void checkInitialized() {
        if (context == null) {
            throw new IllegalStateException("Renderer is not initialized");
        }
    }

    // The variants pass every key event's Tab classification here as events arrive; returns whether the event is
    // withheld from Dear ImGui
    boolean divertTab(TabKeyFilter.Result result) {
        boolean move = result == TabKeyFilter.Result.MOVE_FORWARD || result == TabKeyFilter.Result.MOVE_BACK;
        return divertTab(result, move && !backend.isKeyboardNavigationEnabled() && wantsKeyboardInput());
    }

    // keyboardCaptured is wantsKeyboardInput(), the capture by which the hosts keep the event from the game. While
    // keyboard navigation is enabled, a move is queued as a real key. While it is disabled, a move is recorded like a
    // forwarded focus move, but only while the UI captures the keyboard, so every Tab press moves the focus or reaches
    // the game, never both or neither
    boolean divertTab(TabKeyFilter.Result result, boolean keyboardCaptured) {
        int step = switch (result) {
            case PASS, WITHHOLD -> 0;
            case MOVE_FORWARD -> 1;
            case MOVE_BACK -> -1;
        };
        if (step != 0 && backend.isKeyboardNavigationEnabled()) {
            keyboardFocus.queueMove(step);
        } else if (step != 0 && keyboardCaptured) {
            pendingNavigationActions.record(step > 0 ? NavigationAction.FOCUS_NEXT : NavigationAction.FOCUS_PREVIOUS);
        }
        return result != TabKeyFilter.Result.PASS;
    }

    void renderFrame(LorisScreen screen, int w, int h, BundleKeyResolver bundleKeyResolver, Runnable drawData) {
        checkInitialized();
        if (rendering) {
            throw new IllegalStateException("A frame is already being rendered");
        }
        Objects.requireNonNull(screen, "screen");
        Objects.requireNonNull(bundleKeyResolver, "bundleKeyResolver");
        makeContextCurrent();
        rendering = true;
        try {
            newBackendFrame();
            float displayScale = backend.getDisplayScale();
            int uiWidth = DisplayScaling.uiSize(w, displayScale);
            int uiHeight = DisplayScaling.uiSize(h, displayScale);
            setDisplaySize(w, h, uiWidth, uiHeight);
            ImGui.newFrame();

            ImGuiState.hoveringScrollableWindow = false;
            try {
                beginKeyboardFocusFrame();
                screen.render(backend, uiWidth, uiHeight, bundleKeyResolver);
                // Committed before drawing, so a failure while drawing or updating text input keeps this frame's focus.
                // It runs the focus actions last, so one that throws reaches the catch with the frame committed, and
                // discardFrame then changes nothing
                keyboardFocus.endFrame();
            } catch (Throwable failure) {
                keyboardFocus.discardFrame();
                DeferredRelease.runAfterFailure(failure, () -> endFrame(drawData));
                throw failure;
            }
            endFrame(drawData);
            updateTextInput(ImGui.getIO().getWantTextInput());
        } finally {
            ImGuiState.keyboardFocus = null;
            rendering = false;
        }
    }

    // Dear ImGui's display is the window in UI pixels, mapped onto the framebuffer pixels that the platform backend
    // measured this frame
    private void setDisplaySize(int w, int h, int uiWidth, int uiHeight) {
        ImGuiIO io = ImGui.getIO();
        io.setDisplayFramebufferScale(
                DisplayScaling.framebufferScale(w, io.getDisplayFramebufferScaleX(), uiWidth),
                DisplayScaling.framebufferScale(h, io.getDisplayFramebufferScaleY(), uiHeight));
        io.setDisplaySize(uiWidth, uiHeight);
        if (displayScaling.update(w, h, uiWidth, uiHeight)) {
            io.addMousePosEvent(displayScaling.getUiMouseX(), displayScaling.getUiMouseY());
        }
    }

    // initBackends creates fresh Dear ImGui backend objects and keeps each only after its init succeeded, so that a
    // failed initialize() releases only what exists; each shutdown hook skips an object that is not kept.
    // clearBackends drops the kept objects; the release always calls it last, even when a step threw an Error
    abstract void initBackends();
    abstract void newBackendFrame();
    abstract void shutdownRendererBackend();
    abstract void shutdownPlatformBackend();
    abstract void clearBackends();

    // Variants whose graphics device works asynchronously wait here before textures and backends are released
    void awaitDeviceIdle() {}

    // The SDL variants start and stop SDL text input for their window here, after each frame that completes
    void updateTextInput(boolean wanted) {}

    // The SDL variants stop SDL text input for their window here if they started it
    void releaseTextInput() {}

    // Focus tracking runs whether keyboard navigation is enabled or not, so the renderers always see the KeyboardFocus
    // during the frame; the switch, read once per frame, only makes KeyboardFocus ignore the LorisUI keys and queued
    // moves, and wantsKeyboardInput() leaves out its capture. The backend's forwarded navigation actions are drained
    // here and apply either way
    private void beginKeyboardFocusFrame() {
        boolean navigationEnabled = backend.isKeyboardNavigationEnabled();
        ImGuiIO io = ImGui.getIO();
        boolean plainKey = !io.getKeyCtrl() && !io.getKeyAlt() && !io.getKeySuper();
        keyboardFocus.beginFrame(
                System.nanoTime(),
                navigationEnabled,
                plainKey && isActivationKeyPressed(),
                plainKey && ImGui.isKeyPressed(ImGuiKey.Escape, false),
                plainKey && ImGui.isKeyPressed(ImGuiKey.UpArrow, true),
                plainKey && ImGui.isKeyPressed(ImGuiKey.DownArrow, true),
                ImGui.isMouseClicked(ImGuiMouseButton.Left),
                pendingNavigationActions);
        ImGuiState.keyboardFocus = keyboardFocus;
    }

    private boolean isActivationKeyPressed() {
        return switch (backend.getActivationKey()) {
            case ENTER -> ImGui.isKeyPressed(ImGuiKey.Enter, false) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false);
            case SPACE -> ImGui.isKeyPressed(ImGuiKey.Space, false);
        };
    }

    private static void endFrame(Runnable drawData) {
        ImGui.render();
        drawData.run();
    }

    private void checkFontRegistration(String source, String sourceName, int size) {
        Objects.requireNonNull(source, sourceName);
        if (size <= 0) {
            throw new IllegalArgumentException("Font size must be positive: " + size);
        }
        if (context != null) {
            throw new IllegalStateException(
                    "Fonts can only be registered while the renderer is not initialized; register them before "
                            + "initializing it, or dispose it first");
        }
    }

    private ImGuiFont addFont(byte[] data, String source, int size, short[] glyphRanges) {
        ImGuiFont font = new ImGuiFont(StbCompressedFontData.encode(data), source, size, glyphRanges);
        fonts.add(font);
        return font;
    }

    private static byte[] readFile(String file) throws IOException {
        byte[] data;
        try {
            data = Files.readAllBytes(Path.of(file));
        } catch (IOException e) {
            throw new IOException("Cannot read font file '" + file + "'", e);
        }
        return checkFontDataSize(data, "Font file '" + file + "'");
    }

    private static byte[] readResource(String resource) throws IOException {
        try (InputStream inputStream = ClassPathResources.open(resource)) {
            if (inputStream == null) {
                throw new IOException("Resource '" + resource + "' not found");
            }
            return checkFontDataSize(inputStream.readAllBytes(), "Font resource '" + resource + "'");
        }
    }

    private static byte[] checkFontDataSize(byte[] data, String source) throws IOException {
        if (data.length <= MAX_REJECTED_FONT_DATA_SIZE) {
            throw new IOException(source + " is empty or truncated (" + data.length + " bytes); a TrueType font has "
                    + "more than " + MAX_REJECTED_FONT_DATA_SIZE + " bytes");
        }
        return data;
    }

    // Dear ImGui's default colors are sRGB values, like the colors that renderers push through ImGuiColors
    private static void convertStyleColorsToLinear() {
        ImGuiStyle style = ImGui.getStyle();
        ImVec4[] colors = style.getColors();
        for (int i = 0; i < colors.length; i++) {
            ImVec4 color = colors[i];
            style.setColor(i, ImGuiColors.toLinear(color.x), ImGuiColors.toLinear(color.y),
                    ImGuiColors.toLinear(color.z), color.w);
        }
    }

    // Dear ImGui keeps pointers to uncompressed font data and to glyph ranges instead of copying them, and imgui-java
    // passes them from Java arrays that the garbage collector may move once the call returns. So the fonts are passed
    // compressed, which Dear ImGui decompresses into memory of its own, and without glyph ranges, so Dear ImGui loads
    // only the default characters; the other characters are loaded by loadGlyphs
    private void loadFonts(ImFontAtlas atlas, float displayScale) {
        List<ImFont> loaded = new ArrayList<>(fonts.size());
        for (ImGuiFont font : fonts) {
            ImFontConfig config = new ImFontConfig();
            ImFont imFont;
            try {
                // Rasterized for the display scale, so that scaled text stays sharp; the metrics stay in UI pixels
                config.setRasterizerDensity(displayScale);
                imFont = atlas.addFontFromMemoryCompressedTTF(font.getCompressedData(), font.getSize(), config);
            } finally {
                config.destroy();
            }
            if (!imFont.isValidPtr()) {
                throw new IllegalStateException("Dear ImGui cannot load the font '" + font.getSource()
                        + "'; check that it is a valid TrueType font");
            }
            font.bind(context.ptr, imFont);
            loaded.add(imFont);
        }
        atlas.build();
        loadGlyphs(atlas, loaded);
    }

    // Every build of the atlas loads the glyph of each font's fallback character, at any font size (loading a glyph by
    // measuring it loads only its advance from 128 px on). So each build loads the next character of every font's
    // glyph ranges as its fallback character, and the fallback characters are restored afterwards. The first build
    // must have run, so that each font's fallback glyph is the one of its own fallback character
    private void loadGlyphs(ImFontAtlas atlas, List<ImFont> loaded) {
        List<char[]> characters = new ArrayList<>(fonts.size());
        short[] fallbackChars = new short[fonts.size()];
        int builds = 0;
        for (int index = 0; index < fonts.size(); index++) {
            char[] fontCharacters = charactersOf(fonts.get(index).getGlyphRanges());
            characters.add(fontCharacters);
            fallbackChars[index] = loaded.get(index).getFallbackChar();
            builds = Math.max(builds, fontCharacters.length);
        }
        for (int build = 0; build < builds; build++) {
            for (int index = 0; index < fonts.size(); index++) {
                char[] fontCharacters = characters.get(index);
                if (build < fontCharacters.length) {
                    loaded.get(index).setFallbackChar((short) fontCharacters[build]);
                }
            }
            atlas.build();
        }
        for (int index = 0; index < fonts.size(); index++) {
            loaded.get(index).setFallbackChar(fallbackChars[index]);
        }
    }

    private static char[] charactersOf(short[] glyphRanges) {
        int count = 0;
        for (int index = 0; glyphRanges[index] != 0; index += 2) {
            count += Short.toUnsignedInt(glyphRanges[index + 1]) - Short.toUnsignedInt(glyphRanges[index]) + 1;
        }
        char[] characters = new char[count];
        int position = 0;
        for (int index = 0; glyphRanges[index] != 0; index += 2) {
            int last = Short.toUnsignedInt(glyphRanges[index + 1]);
            for (int c = Short.toUnsignedInt(glyphRanges[index]); c <= last; c++) {
                characters[position++] = (char) c;
            }
        }
        return characters;
    }

    // The focus actions of the released focus run as the last step, outside releaseResources' finally, so a throwing
    // action cannot skip a cleanup
    private void release() {
        DeferredRelease.runAll(this::releaseResources, keyboardFocus::runAllFocusActions);
    }

    private void releaseResources() {
        try {
            if (context != null) {
                ImGuiContext destroyed = context;
                DeferredRelease.runAll(
                        this::makeContextCurrent,
                        this::releaseTextInput,
                        this::awaitDeviceIdle,
                        backend::unloadTextures,
                        this::shutdownRendererBackend,
                        this::shutdownPlatformBackend,
                        () -> ImGui.destroyContext(destroyed));
            }
        } finally {
            for (ImGuiFont font : fonts) {
                font.unbind();
            }
            clearBackends();
            context = null;
            keyboardFocus.reset();
            pendingNavigationActions.clear();
            ImGuiState.hoveringScrollableWindow = false;
            ImGuiState.currentContextPtr = 0L;
            ImGuiState.keyboardFocus = null;
        }
    }
}
