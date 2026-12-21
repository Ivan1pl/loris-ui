package com.ivan1pl.lorisui.api.component;

/**
 * How a {@link Line} or an {@link Arrow} is drawn along its segments. The pattern of a dashed or dotted line starts at
 * the anchor, continues around the corners and grows with the line's thickness.
 */
public enum LineStyle {
    /**
     * An unbroken line. This is the default line style.
     */
    SOLID,
    /**
     * Dashes with gaps half as long between them.
     */
    DASHED,
    /**
     * Square dots, as long as the line is thick, with gaps twice as long between them.
     */
    DOTTED
}
