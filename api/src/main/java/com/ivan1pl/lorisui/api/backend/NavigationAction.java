package com.ivan1pl.lorisui.api.backend;

/**
 * Keyboard navigation action that an application performs as if its key were pressed. Perform it with
 * {@link Backend#performNavigationAction}.
 */
public enum NavigationAction {
    /**
     * Moves the keyboard focus forward, like Tab.
     */
    FOCUS_NEXT,
    /**
     * Moves the keyboard focus back, like Shift+Tab.
     */
    FOCUS_PREVIOUS,
    /**
     * Activates the keyboard-focused element, like the activation key, whatever {@link ActivationKey} is set and
     * whatever modifier keys are held.
     */
    ACTIVATE,
    /**
     * Closes an expanded combo box or clears the keyboard focus, like Escape, and ends the editing of a text or number
     * input, discarding the text entered, as described for {@link Backend#performNavigationAction}.
     */
    CANCEL,
    /**
     * Moves the keyboard focus to the previous item of an expanded combo box, like the Up arrow key.
     */
    UP,
    /**
     * Moves the keyboard focus to the next item of an expanded combo box, like the Down arrow key.
     */
    DOWN
}
