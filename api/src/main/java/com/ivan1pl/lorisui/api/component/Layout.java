package com.ivan1pl.lorisui.api.component;

/**
 * How a {@link Panel} arranges its content.
 */
public enum Layout {
    /**
     * Places the content side by side, from left to right, in the order it was added.
     */
    HORIZONTAL,
    /**
     * Stacks the content from top to bottom, in the order it was added. This is the default layout of a panel.
     */
    VERTICAL,
    /**
     * Does not arrange the content: every component is placed at the top-left corner of the panel's content area, so
     * the components overlap. A component added later is drawn on top of the components added before it and, within
     * its bounds, takes the pointer input instead of them, except for a {@link Line}, which never takes it.
     */
    NONE
}
