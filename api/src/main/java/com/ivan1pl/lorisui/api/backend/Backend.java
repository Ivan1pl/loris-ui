package com.ivan1pl.lorisui.api.backend;

import com.ivan1pl.lorisui.api.component.Component;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;

import java.util.List;

/**
 * Draws LorisUI components with a concrete UI toolkit and holds the display scale and the keyboard-navigation settings
 * of the UI it draws.
 * <p>
 * A backend is the port between the toolkit-agnostic component model and a rendering toolkit. Screens pass their
 * component tree to it through {@link com.ivan1pl.lorisui.api.screen.LorisScreen#render}, and host integrations
 * create the backend and drive rendering.
 * <p>
 * <b>Keyboard navigation.</b> While keyboard navigation is enabled, Tab moves the keyboard focus forward and
 * Shift+Tab moves it back through the enabled buttons, text inputs, number inputs and combo boxes, in the order they
 * are drawn, wrapping around at either end. Disabled buttons, inputs and combo boxes are skipped. While a popup is
 * open or a combo box is expanded, the cycle stays inside the innermost one of them, and Tab, Shift+Tab and the Up and
 * Down arrow keys move through the items of an expanded combo box. The {@linkplain #getActivationKey() activation key}
 * presses the focused button, opens the focused combo box and selects the focused combo box item. Escape closes an
 * expanded combo box and returns the focus to it; otherwise it clears the keyboard focus, so that the next Tab starts
 * again from the first element. Escape never closes a popup. Enter that ends the editing of a text or number input
 * submits it, as described for
 * {@link com.ivan1pl.lorisui.api.component.TextInput.Builder#submitAction(Runnable)
 * TextInput.Builder.submitAction} and
 * {@link com.ivan1pl.lorisui.api.component.NumberInput.Builder#submitAction(Runnable)
 * NumberInput.Builder.submitAction}; it is not a navigation key, and it works while keyboard navigation is disabled
 * and whatever the activation key is. An application can also perform these navigation actions without their keys,
 * with {@link #performNavigationAction}.
 * <p>
 * Buttons, inputs and combo boxes are {@link com.ivan1pl.lorisui.api.component.Focusable}: an application reads
 * whether one has the focus and requests the focus for it, also while keyboard navigation is disabled.
 * <p>
 * The display scale and the navigation settings can be changed at any time on the host's UI thread and take effect
 * from the next key event or frame.
 */
public interface Backend {
    /**
     * Draws the given top-level components. Called on the host's UI thread each time the host renders, with the
     * screen size in UI pixels (see the {@code com.ivan1pl.lorisui.api.component} package documentation) and the list
     * most recently returned by {@link com.ivan1pl.lorisui.api.screen.LorisScreen#layout() LorisScreen.layout()} (an
     * empty list before the first layout completes). Backends must not modify the list.
     *
     * <p>Top-level panels that overlap are drawn in list order: a panel covers the panels before it in the list
     * and takes the pointer input where they overlap. Clicking a panel does not bring it to the front.
     *
     * @param w                 screen width in UI pixels
     * @param h                 screen height in UI pixels
     * @param components        top-level components to draw, in order; must not be null
     * @param bundleKeyResolver resolver for localized text; must not be null
     */
    void render(int w, int h, List<Component> components, BundleKeyResolver bundleKeyResolver);

    /**
     * Returns the display scale, the number of logical window pixels that one UI pixel spans. The default is 1.
     *
     * @return the display scale, from 0.25 to 4
     */
    float getDisplayScale();

    /**
     * Sets the display scale, the number of logical window pixels that one UI pixel spans, so that the whole UI is
     * drawn larger, with a scale above 1, or smaller, with a scale below 1. The screen size that screens receive is the
     * window size divided by the display scale, rounded to whole UI pixels, so screens that size their panels from the
     * screen size still fill the window. Mouse input follows the scaled UI. The units are described in the
     * {@code com.ivan1pl.lorisui.api.component} package documentation.
     *
     * <p>Can be called at any time on the host's UI thread; the new scale takes effect from the next frame.
     *
     * @param scale display scale, from 0.25 to 4
     * @throws IllegalArgumentException if {@code scale} is below 0.25, above 4 or not a number
     */
    void setDisplayScale(float scale);

    /**
     * Returns the key that activates the keyboard-focused element. The default is {@link ActivationKey#ENTER}.
     *
     * @return the activation key, never {@code null}
     */
    ActivationKey getActivationKey();

    /**
     * Sets the key that activates the keyboard-focused element: it presses a focused button, opens a focused combo box
     * with the focus on its selected item, and selects a focused combo box item, closing the combo box and returning
     * the focus to it. The key acts when it is pressed without Ctrl, Alt or Super, not when it repeats while held.
     *
     * <p>Can be called at any time on the host's UI thread; the new key takes effect from the next frame.
     *
     * @param activationKey key that activates the focused element; must not be null
     * @throws NullPointerException if {@code activationKey} is null
     */
    void setActivationKey(ActivationKey activationKey);

    /**
     * Returns whether keyboard navigation with Tab, Shift+Tab, the activation key, Escape and the Up and Down arrow
     * keys is enabled. It is enabled by default.
     *
     * @return {@code true} if keyboard navigation is enabled
     */
    boolean isKeyboardNavigationEnabled();

    /**
     * Enables or disables keyboard navigation with Tab, Shift+Tab, the {@linkplain #getActivationKey() activation key},
     * Escape and the Up and Down arrow keys.
     *
     * <p>Keyboard navigation is enabled by default. While it is enabled and an enabled button or combo box has the
     * keyboard focus, an enabled text or number input is about to be edited after receiving it, or a combo box is
     * expanded, the UI captures every key, not only the navigation keys, so hosts keep those key events from the game.
     * On screens where Tab or other keys belong to the game, such as a gameplay HUD with buttons, disable keyboard
     * navigation, so that a stray Tab does not focus a button and take the game's keys until Escape or a click clears
     * the focus, and forward the navigation keys that the game does not use with {@link #performNavigationAction}.
     *
     * <p>Disabling it turns off the navigation keys: Tab, Shift+Tab, the activation key, Escape and the Up and Down
     * arrow keys have no navigation meaning, and the capture that comes from keyboard navigation ends at once, so an
     * element that has the keyboard focus no longer makes the UI capture keys. The UI still captures keys at other
     * times, for example while a text or number input is being edited, and hosts then keep every key event from the
     * game. During that time, Tab and Shift+Tab still move the focus as they do with keyboard navigation enabled,
     * because the game does not receive them, so every Tab press either moves the focus or reaches the game.
     *
     * <p>The focus itself keeps working while keyboard navigation is disabled:
     * {@link com.ivan1pl.lorisui.api.component.Focusable#isFocused()} still reports it, focus requests are still
     * granted, and an element that has the focus keeps it, with its focus look, until the user, the application or the
     * host moves or clears it, for example with a click, a granted focus request, a popup opening over it or closing
     * with it, a screen change or a closed display. While the element is disabled, it neither reports the focus nor
     * shows the look. Tab never reaches the toolkit's own navigation either way, and Ctrl+Tab never moves or highlights
     * panels.
     *
     * <p>Can be called at any time on the host's UI thread; the change takes effect from the next key event or frame.
     *
     * @param enabled {@code true} to enable keyboard navigation, {@code false} to disable it
     */
    void setKeyboardNavigationEnabled(boolean enabled);

    /**
     * Performs a keyboard navigation action as if its key were pressed, from the next frame, whether keyboard
     * navigation is enabled or not. It is meant for applications that disable keyboard navigation because their game
     * uses some of the navigation keys, and forward the keys that the game does not use as actions.
     *
     * <p>All actions performed before a frame apply together in that frame. The focus moves of
     * {@link NavigationAction#FOCUS_NEXT} and {@link NavigationAction#FOCUS_PREVIOUS} add up, and so do those of
     * {@link NavigationAction#UP} and {@link NavigationAction#DOWN}. {@link NavigationAction#ACTIVATE} and
     * {@link NavigationAction#CANCEL} act once however often they were performed, and {@code CANCEL} wins over
     * {@code ACTIVATE}. The focus moves apply first, unless a focus request is granted in the same frame, which wins
     * over them; then {@code UP} and {@code DOWN}; then {@code CANCEL} or {@code ACTIVATE}. While keyboard navigation
     * is enabled, actions combine with the navigation keys pressed for the same frame, so a key that the UI handles
     * itself and that the application also forwards acts twice.
     *
     * <p>An action has no effect before the UI's first frame. {@code ACTIVATE} has no effect while no element has the
     * keyboard focus, and {@code UP} and {@code DOWN} have none while no combo box is expanded. {@code ACTIVATE}
     * ignores the {@linkplain #getActivationKey() activation key} setting and the modifier keys, and does nothing on a
     * text or number input.
     *
     * <p>{@code CANCEL} on a text or number input that is being edited ends the editing and discards the text entered,
     * so the input shows its current value, also one that the application set while the input was being edited.
     *
     * <p>While keyboard navigation is disabled, the keyboard focus that actions give does not make the UI capture keys,
     * except while a text or number input is being edited. While a text or number input is being edited, the game
     * receives no keys to forward and needs none: Tab and Shift+Tab move the focus, as described for
     * {@link #setKeyboardNavigationEnabled}, and the input handles Enter, which submits it, Escape, which ends the
     * editing and discards the text entered, and the arrow keys itself. An expanded combo box leaves the arrow keys to
     * the game, which decides when to forward {@code UP} and {@code DOWN}, for example while the combo box
     * {@linkplain com.ivan1pl.lorisui.api.component.Focusable#isFocused() has the focus}.
     *
     * <p>Can be called at any time on the host's UI thread.
     *
     * @param action navigation action to perform; must not be null
     * @throws NullPointerException if {@code action} is null
     */
    void performNavigationAction(NavigationAction action);
}
