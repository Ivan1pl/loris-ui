package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * A {@link Line} with a head at the end of its last segment, which it points along.
 *
 * <p>The tip of the head is at the end of the last segment, and the line stops where the head begins. A last segment
 * shorter than the head is hidden by it, so give the last segment at least the length of the head.
 *
 * <p>Create an arrow with {@link #arrowBuilder()}.
 */
public class Arrow extends Line {
    private final Supplier<ArrowStyle> arrowStyle;
    private final Supplier<Float> headSize;

    private Arrow(List<Point> points, Supplier<LineStyle> lineStyle, Supplier<Float> thickness, Supplier<Color> color,
                  Supplier<ArrowStyle> arrowStyle, Supplier<Float> headSize) {
        super(points, lineStyle, thickness, color);
        this.arrowStyle = arrowStyle;
        this.headSize = headSize;
    }

    /**
     * Returns the arrow style, evaluated on each call.
     *
     * @return the arrow style; never {@code null}
     * @throws NullPointerException if the supplied arrow style is {@code null}
     */
    public ArrowStyle getArrowStyle() {
        return Objects.requireNonNull(arrowStyle.get(), "arrowStyle");
    }

    /**
     * Returns the length of the head, evaluated on each call.
     *
     * @return the length of the head, in pixels, always finite and greater than 0, or {@code null} to use the default
     *         length of the {@linkplain ArrowStyle arrow style}
     * @throws IllegalArgumentException if the supplied length is not finite or not greater than 0
     */
    public Float getHeadSize() {
        Float headSize = this.headSize.get();
        if (headSize != null) {
            requirePositive(headSize, "Head size");
        }
        return headSize;
    }

    /**
     * Returns a new builder for an arrow.
     *
     * @return a new arrow builder
     */
    public static Builder arrowBuilder() {
        return new Builder();
    }

    /**
     * Builds an {@link Arrow}. Obtain one with {@link Arrow#arrowBuilder()}.
     *
     * <p>No property is required, but only an arrow with at least one segment draws anything. The arrow style defaults
     * to {@link ArrowStyle#FILLED} and the head size to the default length of the arrow style; the other defaults are
     * those of {@link Line.Builder}.
     */
    public static class Builder extends BaseBuilder<Arrow, Builder> {
        private Supplier<ArrowStyle> arrowStyle = () -> ArrowStyle.FILLED;
        private Supplier<Float> headSize = () -> null;

        private Builder() {}

        /**
         * Sets a fixed arrow style. Defaults to {@link ArrowStyle#FILLED}.
         *
         * @param arrowStyle the arrow style; must not be null
         * @return this builder
         * @throws NullPointerException if {@code arrowStyle} is {@code null}
         */
        public Builder arrowStyle(ArrowStyle arrowStyle) {
            Objects.requireNonNull(arrowStyle, "arrowStyle");
            return arrowStyle(() -> arrowStyle);
        }

        /**
         * Sets a dynamic arrow style, evaluated each time the arrow is drawn.
         *
         * @param arrowStyle supplies the arrow style; must not be null and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code arrowStyle} is {@code null}
         * @see #arrowStyle(ArrowStyle)
         */
        public Builder arrowStyle(Supplier<ArrowStyle> arrowStyle) {
            this.arrowStyle = Objects.requireNonNull(arrowStyle, "arrowStyle");
            return this;
        }

        /**
         * Sets a fixed length of the head, from its base to its tip. Backends may draw an open or hollow head that is
         * too short for the line's thickness as a filled one.
         *
         * @param headSize the length of the head, in pixels; must be finite and greater than 0
         * @return this builder
         * @throws IllegalArgumentException if {@code headSize} is not finite or not greater than 0
         */
        public Builder headSize(float headSize) {
            requirePositive(headSize, "Head size");
            return headSize(() -> headSize);
        }

        /**
         * Sets a dynamic length of the head, evaluated each time the arrow is drawn.
         *
         * @param headSize supplies the length of the head, in pixels, or {@code null} to use the default length of the
         *                 {@linkplain ArrowStyle arrow style}; must not be null itself and must not return a value that
         *                 is not finite or not greater than 0
         * @return this builder
         * @throws NullPointerException if {@code headSize} is {@code null}
         * @see #headSize(float)
         */
        public Builder headSize(Supplier<Float> headSize) {
            this.headSize = Objects.requireNonNull(headSize, "headSize");
            return this;
        }

        @Override
        public Arrow build() {
            return doBuild((points, lineStyle, thickness, color) ->
                    new Arrow(points, lineStyle, thickness, color, arrowStyle, headSize));
        }
    }
}
