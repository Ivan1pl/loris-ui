package com.ivan1pl.lorisui.api.component;

/**
 * The shape of the head of an {@link Arrow}. The two sides of every head meet at its tip at a right angle, so a head is
 * about twice as wide as it is long.
 */
public enum ArrowStyle {
    /**
     * A filled triangle with a slightly blunt tip, half as wide as the line. Its default length is 3 times the line's
     * thickness. This is the default arrow style.
     */
    FILLED,
    /**
     * Two strokes, as thick as the line, that meet at the tip. Its default length is 5 times the line's thickness.
     */
    OPEN,
    /**
     * The outline of a triangle, as thick as the line, with nothing drawn inside it. Its default length is 5 times the
     * line's thickness.
     */
    HOLLOW
}
