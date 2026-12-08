package com.ivan1pl.lorisui.api.component;

/**
 * The directions in which a {@link Panel} scrolls content that does not fit in its content area.
 *
 * <p>The user scrolls a panel with its scrollbars and, while the panel
 * {@linkplain Panel#isGrabsMouseWheel() grabs the mouse wheel}, with the mouse wheel. A scrollbar is shown only for a
 * direction the panel scrolls in, and only while the content does not fit in that direction. In a direction the panel
 * does not scroll in, content that does not fit is clipped, the panel's scroll position stays 0.0 and a requested
 * scroll position has no effect. A panel that the mouse wheel cannot scroll, because it does not scroll or because
 * its content fits, leaves the mouse wheel to the panel that contains it.
 */
public enum ScrollDirection {
    /**
     * The content does not scroll.
     */
    NONE,
    /**
     * The content scrolls up and down, and the mouse wheel scrolls it up and down. This is the default scroll
     * direction of a panel.
     */
    VERTICAL,
    /**
     * The content scrolls left and right, and the mouse wheel scrolls it left and right: turning the wheel away from
     * the user scrolls to the left.
     */
    HORIZONTAL,
    /**
     * The content scrolls up and down and left and right, and the mouse wheel scrolls it up and down.
     */
    BOTH
}
