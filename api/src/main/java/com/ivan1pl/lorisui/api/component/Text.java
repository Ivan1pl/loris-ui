package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.font.Font;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * Static, dynamic or localized text.
 * <p>
 * The text is composed from pieces set with the builder's {@code text}, {@code localizedText}, {@code append} and
 * {@code appendLocalized} methods. Pieces backed by a {@link Supplier} or {@link Function} are evaluated each time the
 * text is drawn, so the displayed text follows changes in the application state. Create instances with
 * {@link #builder()}.
 * <p>
 * A text can have an outline, set with {@link Builder#outlineColor(Color)} and
 * {@link Builder#outlineThickness(float)}, and a shadow, set with {@link Builder#shadowColor(Color)} and
 * {@link Builder#shadowOffset(float, float)}. The shadow is a sharp-edged copy of the text behind the outline, and with
 * an outline it has the outlined shape. Both effects are drawn behind the letters and the underline and cover the
 * underline too. They do not change the size, wrapping or position of the text. They are not cut off at the edge of the
 * text itself, only at the edge of the content area of the panel that contains it, and components drawn later can cover
 * them.
 * <p>
 * Thickness and offsets are in logical pixels. Backends may round them to whole pixels, and on a very long text may
 * draw a thinner outline than requested, or leave out the outline or the shadow. The work to draw an outline grows with
 * the square of its thickness, so a thickness of a few pixels is meant. Backends that lack these effects may ignore
 * them.
 */
public class Text implements Component {
    private final Function<BundleKeyResolver, String> text;
    private final IntUnaryOperator width;
    private final Align align;
    private final WrapMode wrapMode;
    private final Font font;
    private final Supplier<Color> color;
    private final Supplier<Boolean> underline;
    private final Supplier<Color> outlineColor;
    private final Supplier<Float> outlineThickness;
    private final Supplier<Color> shadowColor;
    private final Supplier<Float> shadowOffsetX;
    private final Supplier<Float> shadowOffsetY;

    private Text(Function<BundleKeyResolver, String> text, IntUnaryOperator width, Align align, WrapMode wrapMode,
                 Font font, Supplier<Color> color, Supplier<Boolean> underline, Supplier<Color> outlineColor,
                 Supplier<Float> outlineThickness, Supplier<Color> shadowColor, Supplier<Float> shadowOffsetX,
                 Supplier<Float> shadowOffsetY) {
        this.text = text;
        this.width = width;
        this.align = align;
        this.wrapMode = wrapMode;
        this.font = font;
        this.color = color;
        this.underline = underline;
        this.outlineColor = outlineColor;
        this.outlineThickness = outlineThickness;
        this.shadowColor = shadowColor;
        this.shadowOffsetX = shadowOffsetX;
        this.shadowOffsetY = shadowOffsetY;
    }

    /**
     * Returns the composed text, evaluated on each call. Pieces produced by a Supplier or Function that resolve to
     * {@code null} contribute an empty string.
     *
     * @param resolver resolver used for localized pieces
     * @return the text, or an empty string when no text was set; never {@code null}
     */
    public String getText(BundleKeyResolver resolver) {
        return text == null ? "" : text.apply(resolver);
    }

    /**
     * Returns the width of the text area for the given screen width, evaluated on each call.
     *
     * @param w screen width
     * @return the width in pixels; when it is 0 or less, the backend chooses the width and the alignment is not
     *         applied
     */
    public int getWidth(int w) {
        return width.applyAsInt(w);
    }

    /**
     * Returns the horizontal alignment of the text within its width.
     *
     * @return the alignment; never {@code null}
     */
    public Align getAlign() {
        return align;
    }

    /**
     * Returns how the text is fit into the width of its text area.
     *
     * @return the wrap mode; never {@code null}
     */
    public WrapMode getWrapMode() {
        return wrapMode;
    }

    /**
     * Returns the font used to draw the text.
     *
     * @return the font, or {@code null} to keep the toolkit default
     */
    public Font getFont() {
        return font;
    }

    /**
     * Returns the text color, evaluated on each call.
     *
     * @return the text color, or {@code null} to keep the toolkit default
     */
    public Color getColor() {
        return color.get();
    }

    /**
     * Returns whether the text is underlined, as described for {@link Builder#underline(boolean)}, evaluated on each
     * call.
     *
     * @return {@code true} when the text is underlined
     */
    public boolean isUnderline() {
        return underline.get();
    }

    /**
     * Returns the outline color, evaluated on each call.
     *
     * @return the outline color, or {@code null} when the text has no outline
     */
    public Color getOutlineColor() {
        return outlineColor.get();
    }

    /**
     * Returns the outline thickness, evaluated on each call, also when the text has no outline.
     *
     * @return the thickness, in logical pixels; always finite and greater than 0
     * @throws IllegalArgumentException if the supplied thickness is not finite or not greater than 0
     */
    public float getOutlineThickness() {
        float thickness = outlineThickness.get();
        requireOutlineThickness(thickness);
        return thickness;
    }

    /**
     * Returns the shadow color, evaluated on each call.
     *
     * @return the shadow color, or {@code null} when the text has no shadow
     */
    public Color getShadowColor() {
        return shadowColor.get();
    }

    /**
     * Returns the horizontal offset of the shadow from the text, evaluated on each call, also when the text has no
     * shadow.
     *
     * @return the offset, in logical pixels, positive to the right; always finite
     * @throws IllegalArgumentException if the supplied offset is not finite
     */
    public float getShadowOffsetX() {
        float x = shadowOffsetX.get();
        requireShadowOffset(x, "Horizontal");
        return x;
    }

    /**
     * Returns the vertical offset of the shadow from the text, evaluated on each call, also when the text has no
     * shadow.
     *
     * @return the offset, in logical pixels, positive downwards; always finite
     * @throws IllegalArgumentException if the supplied offset is not finite
     */
    public float getShadowOffsetY() {
        float y = shadowOffsetY.get();
        requireShadowOffset(y, "Vertical");
        return y;
    }

    private static void requireOutlineThickness(float thickness) {
        if (!Float.isFinite(thickness) || thickness <= 0) {
            throw new IllegalArgumentException("Outline thickness must be finite and greater than 0: " + thickness);
        }
    }

    private static void requireShadowOffset(float offset, String axis) {
        if (!Float.isFinite(offset)) {
            throw new IllegalArgumentException(axis + " shadow offset must be finite: " + offset);
        }
    }

    /**
     * Creates a builder for a text component.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Horizontal alignment of text within the width of a {@link Text}. Alignment applies only when the width is
     * greater than 0.
     */
    public enum Align {
        /** Aligns the text to the left edge. */
        LEFT,
        /** Aligns the text to the right edge. */
        RIGHT,
        /** Centers the text horizontally. */
        CENTER
    }

    /**
     * How a {@link Text} handles a line that is wider than its text area. The text area is as wide as the width of
     * the text component or, when that is 0 or less, as wide as the backend chooses. Line breaks contained in the
     * text are kept in every mode.
     */
    public enum WrapMode {
        /** Draws the text as it is; the part that does not fit in the text area is cut off. */
        NO_WRAP,
        /**
         * Shortens every line that does not fit and ends it with three dots ({@code ...}). Each line is aligned on
         * its own.
         */
        ELLIPSIS,
        /**
         * Continues a line that does not fit on the next line, so the text takes as many lines as it needs. A line
         * is broken after the last word that fits; when even its first word does not fit, the line is broken inside
         * that word. Each line is aligned on its own.
         */
        WORD_WRAP
    }

    /**
     * Builder for {@link Text}, obtained from {@link Text#builder()}.
     * <p>
     * The width is required: set it with one of the {@code width} methods before calling {@link #build()}. The text
     * is optional; a text component with no text draws an empty string. The {@code text} and {@code localizedText}
     * methods replace the text set so far, and the {@code append} and {@code appendLocalized} methods add a piece to
     * its end. Unless set, the text is aligned to the left, not wrapped, not underlined, drawn with the toolkit's
     * default font and color, and has no outline and no shadow. The outline thickness defaults to 1 and the shadow
     * offset to 1 to the right and 1 down.
     */
    public static class Builder {
        // null means "nothing set yet", so append* starts a new composition instead of extending one
        private Function<BundleKeyResolver, String> text;
        private IntUnaryOperator width;
        private Align align = Align.LEFT;
        private WrapMode wrapMode = WrapMode.NO_WRAP;
        private Font font;
        private Supplier<Color> color = () -> null;
        private Supplier<Boolean> underline = () -> false;
        private Supplier<Color> outlineColor = () -> null;
        private Supplier<Float> outlineThickness = () -> 1f;
        private Supplier<Color> shadowColor = () -> null;
        private Supplier<Float> shadowOffsetX = () -> 1f;
        private Supplier<Float> shadowOffsetY = () -> 1f;

        private Builder() {}

        /**
         * Sets constant text, replacing the text set so far.
         *
         * @param text the text; must not be null
         * @return this builder
         * @throws NullPointerException if {@code text} is null
         */
        public Builder text(String text) {
            Objects.requireNonNull(text, "text");
            return text(_ -> text);
        }

        /**
         * Sets dynamic text, replacing the text set so far. The supplier is evaluated each time the text is drawn; a
         * {@code null} result is drawn as an empty string.
         *
         * @param text supplier of the text; must not be null
         * @return this builder
         * @throws NullPointerException if {@code text} is null
         */
        public Builder text(Supplier<String> text) {
            Objects.requireNonNull(text, "text");
            return text(_ -> text.get());
        }

        /**
         * Sets text computed with the screen's {@link BundleKeyResolver}, replacing the text set so far. The function
         * is evaluated each time the text is drawn; a {@code null} result is drawn as an empty string.
         *
         * @param text function computing the text from the resolver; must not be null
         * @return this builder
         * @throws NullPointerException if {@code text} is null
         */
        public Builder text(Function<BundleKeyResolver, String> text) {
            Objects.requireNonNull(text, "text");
            this.text = resolver -> Objects.requireNonNullElse(text.apply(resolver), "");
            return this;
        }

        /**
         * Sets localized text, replacing the text set so far. The key is resolved with the screen's
         * {@link BundleKeyResolver} each time the text is drawn.
         *
         * @param key localization key; must not be null
         * @return this builder
         * @throws NullPointerException if {@code key} is null
         */
        public Builder localizedText(String key) {
            Objects.requireNonNull(key, "key");
            return text(resolver -> resolver.resolveResourceKey(key));
        }

        /**
         * Sets localized text with a dynamic key, replacing the text set so far. The supplier is evaluated and its key
         * resolved with the screen's {@link BundleKeyResolver} each time the text is drawn.
         *
         * @param key supplier of the localization key; must not be null
         * @return this builder
         * @throws NullPointerException if {@code key} is null
         */
        public Builder localizedText(Supplier<String> key) {
            Objects.requireNonNull(key, "key");
            return text(resolver -> resolver.resolveResourceKey(key.get()));
        }

        /**
         * Appends constant text to the end of the text set so far, or sets it when no text was set yet.
         *
         * @param text the text to append; must not be null
         * @return this builder
         * @throws NullPointerException if {@code text} is null
         */
        public Builder append(String text) {
            Objects.requireNonNull(text, "text");
            return append(_ -> text);
        }

        /**
         * Appends dynamic text to the end of the text set so far, or sets it when no text was set yet. The supplier is
         * evaluated each time the text is drawn; a {@code null} result adds nothing.
         *
         * @param text supplier of the text to append; must not be null
         * @return this builder
         * @throws NullPointerException if {@code text} is null
         */
        public Builder append(Supplier<String> text) {
            Objects.requireNonNull(text, "text");
            return append(_ -> text.get());
        }

        /**
         * Appends text computed with the screen's {@link BundleKeyResolver} to the end of the text set so far, or
         * sets it when no text was set yet. The function is evaluated each time the text is drawn; a {@code null}
         * result adds nothing.
         *
         * @param text function computing the text to append from the resolver; must not be null
         * @return this builder
         * @throws NullPointerException if {@code text} is null
         */
        public Builder append(Function<BundleKeyResolver, String> text) {
            Objects.requireNonNull(text, "text");
            if (this.text == null) {
                return text(text);
            }
            Function<BundleKeyResolver, String> previous = this.text;
            this.text = resolver -> previous.apply(resolver) + Objects.requireNonNullElse(text.apply(resolver), "");
            return this;
        }

        /**
         * Appends localized text to the end of the text set so far, or sets it when no text was set yet. The key is
         * resolved with the screen's {@link BundleKeyResolver} each time the text is drawn.
         *
         * @param key localization key; must not be null
         * @return this builder
         * @throws NullPointerException if {@code key} is null
         */
        public Builder appendLocalized(String key) {
            Objects.requireNonNull(key, "key");
            return append(resolver -> resolver.resolveResourceKey(key));
        }

        /**
         * Appends localized text with a dynamic key to the end of the text set so far, or sets it when no text was
         * set yet. The supplier is evaluated and its key resolved with the screen's {@link BundleKeyResolver} each
         * time the text is drawn.
         *
         * @param key supplier of the localization key; must not be null
         * @return this builder
         * @throws NullPointerException if {@code key} is null
         */
        public Builder appendLocalized(Supplier<String> key) {
            Objects.requireNonNull(key, "key");
            return append(resolver -> resolver.resolveResourceKey(key.get()));
        }

        /**
         * Sets a constant width of the text area. With a width of 0 or less, the backend chooses the width and the
         * alignment is not applied.
         *
         * @param width the width in pixels
         * @return this builder
         */
        public Builder width(int width) {
            return width(_ -> width);
        }

        /**
         * Sets the width of the text area as a function of the screen width, evaluated each time the text is drawn.
         * With a width of 0 or less, the backend chooses the width and the alignment is not applied.
         *
         * @param width function from the screen width to the width in pixels; must not be null
         * @return this builder
         * @throws NullPointerException if {@code width} is null
         */
        public Builder width(IntUnaryOperator width) {
            this.width = Objects.requireNonNull(width, "width");
            return this;
        }

        /**
         * Sets the horizontal alignment of the text within its width. The default is {@link Align#LEFT}.
         *
         * @param align the alignment; must not be null
         * @return this builder
         * @throws NullPointerException if {@code align} is null
         */
        public Builder align(Align align) {
            this.align = Objects.requireNonNull(align, "align");
            return this;
        }

        /**
         * Sets how the text is fit into the width of its text area. The default is {@link WrapMode#NO_WRAP}.
         *
         * @param wrapMode the wrap mode; must not be null
         * @return this builder
         * @throws NullPointerException if {@code wrapMode} is null
         */
        public Builder wrapMode(WrapMode wrapMode) {
            this.wrapMode = Objects.requireNonNull(wrapMode, "wrapMode");
            return this;
        }

        /**
         * Sets the font used to draw the text.
         *
         * @param font the font, or {@code null} to keep the toolkit default
         * @return this builder
         */
        public Builder font(Font font) {
            this.font = font;
            return this;
        }

        /**
         * Sets a constant text color.
         *
         * @param color the text color, or {@code null} to keep the toolkit default
         * @return this builder
         */
        public Builder color(Color color) {
            return color(() -> color);
        }

        /**
         * Sets a dynamic text color, evaluated each time the text is drawn. A {@code null} result keeps the toolkit
         * default.
         *
         * @param color supplier of the text color; must not be null
         * @return this builder
         * @throws NullPointerException if {@code color} is null
         */
        public Builder color(Supplier<Color> color) {
            this.color = Objects.requireNonNull(color, "color");
            return this;
        }

        /**
         * Sets whether the text is underlined. Defaults to {@code false}. An underlined text has a line below each of
         * its lines, in the text color and as wide as the text of that line. Underlining does not change the size of
         * the text.
         *
         * @param underline {@code true} to underline the text
         * @return this builder
         */
        public Builder underline(boolean underline) {
            return underline(() -> underline);
        }

        /**
         * Sets whether the text is underlined, as described for {@link #underline(boolean)}, from a supplier,
         * evaluated each time the text is drawn.
         *
         * @param underline supplies whether the text is underlined; must not be null and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code underline} is {@code null}
         */
        public Builder underline(Supplier<Boolean> underline) {
            this.underline = Objects.requireNonNull(underline, "underline");
            return this;
        }

        /**
         * Sets a constant outline color, which gives the text an outline as described in the
         * {@linkplain Text class description}. By default a text has no outline.
         * <p>
         * An outline is made of overlapping copies of the text, which add up: a translucent outline, and the shadow of
         * an outlined text, look more opaque than their color says, an outlined text fades later than what surrounds
         * it, and the outline shows through translucent letters. Opaque effect colors are recommended.
         *
         * @param outlineColor the outline color, or {@code null} for no outline
         * @return this builder
         */
        public Builder outlineColor(Color outlineColor) {
            return outlineColor(() -> outlineColor);
        }

        /**
         * Sets a dynamic outline color, as described for {@link #outlineColor(Color)}, evaluated each time the text is
         * drawn. A {@code null} result draws no outline.
         *
         * @param outlineColor supplies the outline color; must not be null
         * @return this builder
         * @throws NullPointerException if {@code outlineColor} is {@code null}
         */
        public Builder outlineColor(Supplier<Color> outlineColor) {
            this.outlineColor = Objects.requireNonNull(outlineColor, "outlineColor");
            return this;
        }

        /**
         * Sets a constant outline thickness, which has no effect without an outline color. Defaults to 1.
         *
         * @param outlineThickness the thickness, in logical pixels; must be finite and greater than 0
         * @return this builder
         * @throws IllegalArgumentException if {@code outlineThickness} is not finite or not greater than 0
         */
        public Builder outlineThickness(float outlineThickness) {
            requireOutlineThickness(outlineThickness);
            return outlineThickness(() -> outlineThickness);
        }

        /**
         * Sets a dynamic outline thickness, evaluated each time the text is drawn.
         *
         * @param outlineThickness supplies the thickness, in logical pixels; must not be null and must not return
         *                         {@code null} or a value that is not finite or not greater than 0
         * @return this builder
         * @throws NullPointerException if {@code outlineThickness} is {@code null}
         * @see #outlineThickness(float)
         */
        public Builder outlineThickness(Supplier<Float> outlineThickness) {
            this.outlineThickness = Objects.requireNonNull(outlineThickness, "outlineThickness");
            return this;
        }

        /**
         * Sets a constant shadow color, which gives the text a shadow as described in the
         * {@linkplain Text class description}. By default a text has no shadow. A translucent shadow of an outlined
         * text looks more opaque than its color says, as described for {@link #outlineColor(Color)}.
         *
         * @param shadowColor the shadow color, or {@code null} for no shadow
         * @return this builder
         */
        public Builder shadowColor(Color shadowColor) {
            return shadowColor(() -> shadowColor);
        }

        /**
         * Sets a dynamic shadow color, as described for {@link #shadowColor(Color)}, evaluated each time the text is
         * drawn. A {@code null} result draws no shadow.
         *
         * @param shadowColor supplies the shadow color; must not be null
         * @return this builder
         * @throws NullPointerException if {@code shadowColor} is {@code null}
         */
        public Builder shadowColor(Supplier<Color> shadowColor) {
            this.shadowColor = Objects.requireNonNull(shadowColor, "shadowColor");
            return this;
        }

        /**
         * Sets a constant offset of the shadow from the text, which has no effect without a shadow color. Positive
         * values move the shadow right and down, negative values left and up. Defaults to 1, 1. Both values are
         * checked before either is stored.
         *
         * @param x the horizontal offset, in logical pixels; must be finite
         * @param y the vertical offset, in logical pixels; must be finite
         * @return this builder
         * @throws IllegalArgumentException if {@code x} or {@code y} is not finite; {@code x} is checked first
         */
        public Builder shadowOffset(float x, float y) {
            requireShadowOffset(x, "Horizontal");
            requireShadowOffset(y, "Vertical");
            return shadowOffset(() -> x, () -> y);
        }

        /**
         * Sets a dynamic offset of the shadow from the text, as described for {@link #shadowOffset(float, float)},
         * from suppliers evaluated each time the text is drawn.
         *
         * @param x supplies the horizontal offset, in logical pixels; must not be null and must not return
         *          {@code null} or a value that is not finite
         * @param y supplies the vertical offset, in logical pixels; must not be null and must not return {@code null}
         *          or a value that is not finite
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}; {@code x} is checked first
         */
        public Builder shadowOffset(Supplier<Float> x, Supplier<Float> y) {
            Objects.requireNonNull(x, "x");
            Objects.requireNonNull(y, "y");
            this.shadowOffsetX = x;
            this.shadowOffsetY = y;
            return this;
        }

        /**
         * Builds the text component.
         *
         * @return a new {@link Text}
         * @throws NullPointerException if {@code width} was never set
         */
        public Text build() {
            return new Text(text, Objects.requireNonNull(width, "width"), align, wrapMode, font, color, underline,
                    outlineColor, outlineThickness, shadowColor, shadowOffsetX, shadowOffsetY);
        }
    }
}
