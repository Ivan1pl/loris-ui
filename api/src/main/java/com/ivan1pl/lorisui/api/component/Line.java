package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.IntBinaryOperator;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A line made of straight segments. It starts at its anchor, and each segment connects the end of the previous one
 * with a new point. An {@link Arrow} is a line with a head at its end.
 *
 * <p>The points are in pixels from the top-left corner of the line component, which its panel places like any other
 * component. In a panel with {@link Layout#NONE} that is the top-left corner of the panel's content area, so several
 * lines, and the components they connect, share one coordinate system. The functions that compute the points receive
 * the screen width and height.
 *
 * <p>A coordinate names the boundary between two pixels, and the line is centered on it: a horizontal line of thickness
 * 2 at y = 10 covers the pixel rows 9 and 10. A line of odd thickness is moved by half a pixel to stay sharp, so with
 * thickness 1 it covers row 10, and with thickness 3 the rows 9 to 11.
 *
 * <p>The component takes up the space from its top-left corner to the rightmost and lowest pixel it draws. Anything
 * drawn above or to the left of that corner can be clipped, also half of the thickness of a line at coordinate 0. In a
 * panel with {@link Layout#NONE}, a line whose points move can be clipped to its previous size for one frame.
 *
 * <p>A line takes no input, and the mouse reaches the components below it. A line without segments, or whose points
 * are all the same, draws nothing.
 *
 * <p>Create a line with {@link #lineBuilder()}.
 */
public class Line implements Component {
    private final List<Point> points;
    private final Supplier<LineStyle> lineStyle;
    private final Supplier<Float> thickness;
    private final Supplier<Color> color;

    Line(List<Point> points, Supplier<LineStyle> lineStyle, Supplier<Float> thickness, Supplier<Color> color) {
        this.points = Collections.unmodifiableList(points);
        this.lineStyle = lineStyle;
        this.thickness = thickness;
        this.color = color;
    }

    /**
     * Returns the number of points: the anchor and the end of each segment.
     *
     * @return the number of points, at least 1
     */
    public int getPointCount() {
        return points.size();
    }

    /**
     * Returns the horizontal position of a point, evaluated on each call.
     *
     * @param index the index of the point: 0 for the anchor, then the ends of the segments in the order they were added
     * @param w     the screen width, in pixels
     * @param h     the screen height, in pixels
     * @return the horizontal position, in pixels from the left edge of the component
     * @throws IndexOutOfBoundsException if there is no point with that index
     */
    public int getPointX(int index, int w, int h) {
        return points.get(index).x().applyAsInt(w, h);
    }

    /**
     * Returns the vertical position of a point, evaluated on each call.
     *
     * @param index the index of the point, as for {@link #getPointX(int, int, int)}
     * @param w     the screen width, in pixels
     * @param h     the screen height, in pixels
     * @return the vertical position, in pixels from the top edge of the component
     * @throws IndexOutOfBoundsException if there is no point with that index
     */
    public int getPointY(int index, int w, int h) {
        return points.get(index).y().applyAsInt(w, h);
    }

    /**
     * Returns the line style, evaluated on each call.
     *
     * @return the line style; never {@code null}
     * @throws NullPointerException if the supplied line style is {@code null}
     */
    public LineStyle getLineStyle() {
        return Objects.requireNonNull(lineStyle.get(), "lineStyle");
    }

    /**
     * Returns the thickness of the line, evaluated on each call. Backends may draw a line thinner than 1 pixel as 1
     * pixel thick.
     *
     * @return the thickness, in pixels; always finite and greater than 0
     * @throws IllegalArgumentException if the supplied thickness is not finite or not greater than 0
     */
    public float getThickness() {
        float thickness = this.thickness.get();
        requirePositive(thickness, "Thickness");
        return thickness;
    }

    /**
     * Returns the color of the line, evaluated on each call.
     *
     * @return the color, or {@code null} to use the toolkit's text color
     */
    public Color getColor() {
        return color.get();
    }

    /**
     * Returns a new builder for a line.
     *
     * @return a new line builder
     */
    public static Builder lineBuilder() {
        return new Builder();
    }

    static void requirePositive(float value, String name) {
        if (!Float.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(name + " must be finite and greater than 0: " + value);
        }
    }

    record Point(IntBinaryOperator x, IntBinaryOperator y) {
    }

    abstract static class BaseBuilder<LineType extends Line, BuilderType extends BaseBuilder<LineType, BuilderType>> {
        private Point anchor = new Point((_, _) -> 0, (_, _) -> 0);
        private final List<Point> segments = new ArrayList<>();
        private Supplier<LineStyle> lineStyle = () -> LineStyle.SOLID;
        private Supplier<Float> thickness = () -> 1f;
        private Supplier<Color> color = () -> null;

        BaseBuilder() {}

        /**
         * Sets a fixed start of the line. Defaults to (0, 0).
         *
         * @param x the horizontal position, in pixels from the left edge of the component
         * @param y the vertical position, in pixels from the top edge of the component
         * @return this builder
         */
        public BuilderType anchor(int x, int y) {
            return anchor((_, _) -> x, (_, _) -> y);
        }

        /**
         * Sets the start of the line from suppliers, evaluated each time the line is drawn.
         *
         * @param x supplies the horizontal position, in pixels from the left edge of the component; must not be null
         * @param y supplies the vertical position, in pixels from the top edge of the component; must not be null
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}
         * @see #anchor(int, int)
         */
        public BuilderType anchor(IntSupplier x, IntSupplier y) {
            Objects.requireNonNull(x, "x");
            Objects.requireNonNull(y, "y");
            return anchor((_, _) -> x.getAsInt(), (_, _) -> y.getAsInt());
        }

        /**
         * Sets the start of the line as functions of the screen width and height, evaluated each time the line is
         * drawn.
         *
         * @param x computes the horizontal position, in pixels from the left edge of the component, from the screen
         *          width and height; must not be null
         * @param y computes the vertical position, in pixels from the top edge of the component, from the screen width
         *          and height; must not be null
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}
         * @see #anchor(int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType anchor(IntBinaryOperator x, IntBinaryOperator y) {
            this.anchor = new Point(Objects.requireNonNull(x, "x"), Objects.requireNonNull(y, "y"));
            return (BuilderType) this;
        }

        /**
         * Adds a segment from the end of the previous segment, or from the anchor for the first one, to a fixed point.
         *
         * @param x the horizontal position of the segment's end, in pixels from the left edge of the component
         * @param y the vertical position of the segment's end, in pixels from the top edge of the component
         * @return this builder
         */
        public BuilderType addSegment(int x, int y) {
            return addSegment((_, _) -> x, (_, _) -> y);
        }

        /**
         * Adds a segment whose end comes from suppliers, evaluated each time the line is drawn.
         *
         * @param x supplies the horizontal position of the segment's end, in pixels from the left edge of the
         *          component; must not be null
         * @param y supplies the vertical position of the segment's end, in pixels from the top edge of the component;
         *          must not be null
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}
         * @see #addSegment(int, int)
         */
        public BuilderType addSegment(IntSupplier x, IntSupplier y) {
            Objects.requireNonNull(x, "x");
            Objects.requireNonNull(y, "y");
            return addSegment((_, _) -> x.getAsInt(), (_, _) -> y.getAsInt());
        }

        /**
         * Adds a segment whose end is computed by functions of the screen width and height, evaluated each time the
         * line is drawn.
         *
         * @param x computes the horizontal position of the segment's end, in pixels from the left edge of the
         *          component, from the screen width and height; must not be null
         * @param y computes the vertical position of the segment's end, in pixels from the top edge of the component,
         *          from the screen width and height; must not be null
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}
         * @see #addSegment(int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType addSegment(IntBinaryOperator x, IntBinaryOperator y) {
            this.segments.add(new Point(Objects.requireNonNull(x, "x"), Objects.requireNonNull(y, "y")));
            return (BuilderType) this;
        }

        /**
         * Sets a fixed line style. Defaults to {@link LineStyle#SOLID}.
         *
         * @param lineStyle the line style; must not be null
         * @return this builder
         * @throws NullPointerException if {@code lineStyle} is {@code null}
         */
        public BuilderType lineStyle(LineStyle lineStyle) {
            Objects.requireNonNull(lineStyle, "lineStyle");
            return lineStyle(() -> lineStyle);
        }

        /**
         * Sets a dynamic line style, evaluated each time the line is drawn.
         *
         * @param lineStyle supplies the line style; must not be null and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code lineStyle} is {@code null}
         * @see #lineStyle(LineStyle)
         */
        @SuppressWarnings("unchecked")
        public BuilderType lineStyle(Supplier<LineStyle> lineStyle) {
            this.lineStyle = Objects.requireNonNull(lineStyle, "lineStyle");
            return (BuilderType) this;
        }

        /**
         * Sets a fixed thickness. Defaults to 1.
         *
         * @param thickness the thickness, in pixels; must be finite and greater than 0
         * @return this builder
         * @throws IllegalArgumentException if {@code thickness} is not finite or not greater than 0
         */
        public BuilderType thickness(float thickness) {
            requirePositive(thickness, "Thickness");
            return thickness(() -> thickness);
        }

        /**
         * Sets a dynamic thickness, evaluated each time the line is drawn.
         *
         * @param thickness supplies the thickness, in pixels; must not be null and must not return {@code null} or a
         *                  value that is not finite or not greater than 0
         * @return this builder
         * @throws NullPointerException if {@code thickness} is {@code null}
         * @see #thickness(float)
         */
        @SuppressWarnings("unchecked")
        public BuilderType thickness(Supplier<Float> thickness) {
            this.thickness = Objects.requireNonNull(thickness, "thickness");
            return (BuilderType) this;
        }

        /**
         * Sets a fixed color. By default, the line has the toolkit's text color.
         *
         * @param color the color, or {@code null} to use the toolkit's text color
         * @return this builder
         */
        public BuilderType color(Color color) {
            return color(() -> color);
        }

        /**
         * Sets a dynamic color, evaluated each time the line is drawn.
         *
         * @param color supplies the color, or {@code null} to use the toolkit's text color; must not be null itself
         * @return this builder
         * @throws NullPointerException if {@code color} is {@code null}
         * @see #color(Color)
         */
        @SuppressWarnings("unchecked")
        public BuilderType color(Supplier<Color> color) {
            this.color = Objects.requireNonNull(color, "color");
            return (BuilderType) this;
        }

        /**
         * Builds the component.
         *
         * @return a new component with the points and properties set so far
         */
        public abstract LineType build();

        LineType doBuild(LineFactory<LineType> factory) {
            List<Point> points = new ArrayList<>(segments.size() + 1);
            points.add(anchor);
            points.addAll(segments);
            return factory.create(points, lineStyle, thickness, color);
        }

        @FunctionalInterface
        interface LineFactory<LineType extends Line> {
            LineType create(List<Point> points, Supplier<LineStyle> lineStyle, Supplier<Float> thickness,
                            Supplier<Color> color);
        }
    }

    /**
     * Builds a {@link Line}. Obtain one with {@link Line#lineBuilder()}.
     *
     * <p>No property is required, but only a line with at least one segment draws anything. The anchor defaults to
     * (0, 0), the line style to {@link LineStyle#SOLID}, the thickness to 1 and the color to the toolkit's text color.
     */
    public static class Builder extends BaseBuilder<Line, Builder> {
        private Builder() {}

        @Override
        public Line build() {
            return doBuild(Line::new);
        }
    }
}
