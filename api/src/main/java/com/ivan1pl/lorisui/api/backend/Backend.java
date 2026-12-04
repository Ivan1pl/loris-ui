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
 * and whatever the activation key is.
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
     * the focus.
     *
     * <p>Disabling it turns off the navigation keys: Tab, Shift+Tab, the activation key, Escape and the Up and Down
     * arrow keys have no navigation meaning, and the capture that comes from keyboard navigation ends at once, so the
     * UI captures keys only while a text or number input is being edited. The focus itself keeps working:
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
}
