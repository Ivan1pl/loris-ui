package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;

import java.util.Objects;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A component that draws an image as a picture of a fixed size, mapped onto it as described by its
 * {@link ImageMode} and optionally recolored by mask colors, tinted and rotated.
 * <p>
 * The component occupies an area of its offset plus the size of the picture, with the picture in the bottom-right
 * part (see {@link Builder#offset(int, int)}). A rotated picture may be drawn outside that area, as described for
 * {@link Builder#rotation(float)}.
 * <p>
 * The image is given by a resource path: a class-path resource name, where a leading {@code /} is optional. On the
 * module path the resource must be outside any Java package of a named module, or in a package that the application
 * module opens unconditionally ({@code opens pkg;}). A qualified {@code opens pkg to ...} is not enough. If the image
 * cannot be loaded, the screen's render call fails with an exception each time the component is drawn.
 * <p>
 * Create instances with {@link #builder()}.
 */
public class Image implements Component {
    private final int width;
    private final int height;
    private final Supplier<String> image;
    private final Supplier<ImageMode> imageMode;
    private final Supplier<Color> redColor;
    private final Supplier<Color> greenColor;
    private final Supplier<Color> blueColor;
    private final Supplier<Float> rotation;
    private final Supplier<Color> tint;
    private final IntSupplier offsetX;
    private final IntSupplier offsetY;

    private Image(int width, int height, Supplier<String> image, Supplier<ImageMode> imageMode,
                  Supplier<Color> redColor, Supplier<Color> greenColor, Supplier<Color> blueColor,
                  Supplier<Float> rotation, Supplier<Color> tint, IntSupplier offsetX, IntSupplier offsetY) {
        this.width = width;
        this.height = height;
        this.image = image;
        this.imageMode = imageMode;
        this.redColor = redColor;
        this.greenColor = greenColor;
        this.blueColor = blueColor;
        this.rotation = rotation;
        this.tint = tint;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    /**
     * Returns the width of the picture, without the offset (see {@link Builder#offset(int, int)}).
     *
     * @return the width in pixels
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the height of the picture, without the offset (see {@link Builder#offset(int, int)}).
     *
     * @return the height in pixels
     */
    public int getHeight() {
        return height;
    }

    /**
     * Returns the image's resource path, evaluated on each call.
     *
     * @return the class-path resource name of the image
     */
    public String getImage() {
        return image.get();
    }

    /**
     * Returns how the image is mapped onto its area, evaluated on each call.
     *
     * @return the image mode
     */
    public ImageMode getImageMode() {
        return imageMode.get();
    }

    /**
     * Returns the mask color weighted by the red channel, evaluated on each call.
     *
     * @return the red mask color, or {@code null} when pixels keep their own color for this channel
     */
    public Color getRedColor() {
        return redColor.get();
    }

    /**
     * Returns the mask color weighted by the green channel, evaluated on each call.
     *
     * @return the green mask color, or {@code null} when pixels keep their own color for this channel
     */
    public Color getGreenColor() {
        return greenColor.get();
    }

    /**
     * Returns the mask color weighted by the blue channel, evaluated on each call.
     *
     * @return the blue mask color, or {@code null} when pixels keep their own color for this channel
     */
    public Color getBlueColor() {
        return blueColor.get();
    }

    /**
     * Returns the rotation of the picture, evaluated on each call.
     *
     * @return the angle in degrees, positive clockwise; always finite
     * @throws IllegalArgumentException if the supplied angle is not finite
     */
    public float getRotation() {
        float degrees = rotation.get();
        requireRotation(degrees);
        return degrees;
    }

    /**
     * Returns the color the picture is tinted with, evaluated on each call.
     *
     * @return the tint color, or {@code null} for no tint
     */
    public Color getTint() {
        return tint.get();
    }

    /**
     * Returns the distance by which the picture is moved right, evaluated on each call.
     *
     * @return the horizontal offset in pixels; never negative
     * @throws IllegalArgumentException if the supplied offset is negative
     */
    public int getOffsetX() {
        int x = offsetX.getAsInt();
        requireNonNegative(x, "Horizontal");
        return x;
    }

    /**
     * Returns the distance by which the picture is moved down, evaluated on each call.
     *
     * @return the vertical offset in pixels; never negative
     * @throws IllegalArgumentException if the supplied offset is negative
     */
    public int getOffsetY() {
        int y = offsetY.getAsInt();
        requireNonNegative(y, "Vertical");
        return y;
    }

    private static void requireRotation(float degrees) {
        if (!Float.isFinite(degrees)) {
            throw new IllegalArgumentException("Rotation must be finite: " + degrees);
        }
    }

    private static void requireNonNegative(int offset, String axis) {
        if (offset < 0) {
            throw new IllegalArgumentException(axis + " offset must not be negative: " + offset);
        }
    }

    /**
     * Creates a builder for an image component.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for {@link Image}, obtained from {@link Image#builder()}.
     * <p>
     * {@code image(...)} is required: {@link #build()} throws {@link NullPointerException} if it was never called.
     * The size defaults to 0 by 0 pixels, and by default the image is drawn in its own colors, without a mask or a
     * tint, not rotated and with an offset of 0, 0.
     */
    public static class Builder {
        private int width;
        private int height;
        private Supplier<String> image;
        private Supplier<ImageMode> imageMode;
        private Supplier<Color> redColor = () -> null;
        private Supplier<Color> greenColor = () -> null;
        private Supplier<Color> blueColor = () -> null;
        private Supplier<Float> rotation = () -> 0f;
        private Supplier<Color> tint = () -> null;
        private IntSupplier offsetX = () -> 0;
        private IntSupplier offsetY = () -> 0;

        private Builder() {}

        /**
         * Sets the size of the picture.
         *
         * @param width  the width in pixels
         * @param height the height in pixels
         * @return this builder
         */
        public Builder size(int width, int height) {
            this.width = width;
            this.height = height;
            return this;
        }

        /**
         * Sets a fixed image and image mode.
         *
         * @param image     resource path of the image: a class-path resource name, where a leading {@code /} is
         *                  optional (see {@link Image} for module-path requirements); must not be null
         * @param imageMode how the image is mapped onto its area; must not be null
         * @return this builder
         * @throws NullPointerException if {@code image} or {@code imageMode} is {@code null}
         */
        public Builder image(String image, ImageMode imageMode) {
            Objects.requireNonNull(image, "image");
            Objects.requireNonNull(imageMode, "imageMode");
            return image(() -> image, () -> imageMode);
        }

        /**
         * Sets a dynamic image and image mode, evaluated each time the image is drawn.
         *
         * @param image     supplies the resource path of the image (see {@link Image} for the path format); must not
         *                  be null
         * @param imageMode supplies how the image is mapped onto its area; must not be null
         * @return this builder
         * @throws NullPointerException if {@code image} or {@code imageMode} is {@code null}
         */
        public Builder image(Supplier<String> image, Supplier<ImageMode> imageMode) {
            this.image = Objects.requireNonNull(image, "image");
            this.imageMode = Objects.requireNonNull(imageMode, "imageMode");
            return this;
        }

        /**
         * Sets fixed mask colors that recolor the image: each pixel becomes a blend of the three mask colors weighted
         * by the pixel's red, green and blue intensities, as computed by {@link Color#mask}.
         * <p>
         * A mask replaces color channels and is slow to change; to darken, color or fade the picture in a way that is
         * cheap to change, use {@link #tint(Color)}.
         *
         * @param redColor   color weighted by the red channel, or {@code null} to keep the pixel's own color
         * @param greenColor color weighted by the green channel, or {@code null} to keep the pixel's own color
         * @param blueColor  color weighted by the blue channel, or {@code null} to keep the pixel's own color
         * @return this builder
         */
        public Builder mask(Color redColor, Color greenColor, Color blueColor) {
            return mask(() -> redColor, () -> greenColor, () -> blueColor);
        }

        /**
         * Sets dynamic mask colors, evaluated each time the image is drawn and applied as described for
         * {@link #mask(Color, Color, Color)}.
         * <p>
         * The image is prepared again for each new combination of colors, so avoid changing the colors of a large image
         * in every frame.
         *
         * @param redColor   supplies the color weighted by the red channel, or {@code null} to keep the pixel's own
         *                   color; must not be null
         * @param greenColor supplies the color weighted by the green channel, or {@code null} to keep the pixel's own
         *                   color; must not be null
         * @param blueColor  supplies the color weighted by the blue channel, or {@code null} to keep the pixel's own
         *                   color; must not be null
         * @return this builder
         * @throws NullPointerException if any argument is {@code null}
         */
        public Builder mask(Supplier<Color> redColor, Supplier<Color> greenColor, Supplier<Color> blueColor) {
            this.redColor = Objects.requireNonNull(redColor, "redColor");
            this.greenColor = Objects.requireNonNull(greenColor, "greenColor");
            this.blueColor = Objects.requireNonNull(blueColor, "blueColor");
            return this;
        }

        /**
         * Sets a fixed rotation of the picture around its center. Defaults to 0. Any finite angle is allowed, and
         * angles that differ by whole turns look the same.
         * <p>
         * The rotation does not change the layout, the area that takes the mouse or the order in which components are
         * drawn: the corners of a rotated picture may be drawn over neighboring components, and components drawn later
         * can cover them. The edges of a rotated picture are not smoothed.
         * <p>
         * Corners are cut off at the edge of the content area of the enclosing panel, which lies inside the panel's
         * padding. {@link #offset(int, int)} makes room for them on the left and top. A corner may disappear once the
         * whole area that the image occupies is out of view.
         *
         * @param degrees the angle in degrees, positive clockwise; must be finite
         * @return this builder
         * @throws IllegalArgumentException if {@code degrees} is not finite
         */
        public Builder rotation(float degrees) {
            requireRotation(degrees);
            return rotation(() -> degrees);
        }

        /**
         * Sets a dynamic rotation of the picture, as described for {@link #rotation(float)}, evaluated each time the
         * image is drawn.
         *
         * @param rotation supplies the angle in degrees, positive clockwise; must not be null and must not return
         *                 {@code null} or a value that is not finite
         * @return this builder
         * @throws NullPointerException if {@code rotation} is {@code null}
         */
        public Builder rotation(Supplier<Float> rotation) {
            this.rotation = Objects.requireNonNull(rotation, "rotation");
            return this;
        }

        /**
         * Sets a fixed tint: the colors of the picture are multiplied by the tint color, and the alpha of the tint
         * fades the picture. Opaque white changes nothing. Defaults to no tint.
         * <p>
         * A tint is applied after a {@link #mask(Color, Color, Color) mask} and, unlike a mask, is cheap to change on
         * every draw.
         *
         * @param tint the tint color, or {@code null} for no tint
         * @return this builder
         */
        public Builder tint(Color tint) {
            return tint(() -> tint);
        }

        /**
         * Sets a dynamic tint, as described for {@link #tint(Color)}, evaluated each time the image is drawn.
         *
         * @param tint supplies the tint color, or {@code null} for no tint; must not be null
         * @return this builder
         * @throws NullPointerException if {@code tint} is {@code null}
         */
        public Builder tint(Supplier<Color> tint) {
            this.tint = Objects.requireNonNull(tint, "tint");
            return this;
        }

        /**
         * Sets a fixed offset: the picture is drawn {@code x} pixels further right and {@code y} pixels further down,
         * and the image takes up offset plus picture size in the layout. Defaults to 0, 0. Both values are checked
         * before either is stored.
         * <p>
         * The offset works with and without rotation. The free space it leaves belongs to the image and takes the mouse
         * like the picture does.
         *
         * @param x the horizontal offset in pixels; must not be negative
         * @param y the vertical offset in pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if {@code x} or {@code y} is negative; {@code x} is checked first
         */
        public Builder offset(int x, int y) {
            requireNonNegative(x, "Horizontal");
            requireNonNegative(y, "Vertical");
            return offset(() -> x, () -> y);
        }

        /**
         * Sets a dynamic offset, as described for {@link #offset(int, int)}, from suppliers evaluated each time the
         * image is drawn.
         *
         * @param x supplies the horizontal offset in pixels; must not be null and must not return a negative value
         * @param y supplies the vertical offset in pixels; must not be null and must not return a negative value
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}; {@code x} is checked first
         */
        public Builder offset(IntSupplier x, IntSupplier y) {
            Objects.requireNonNull(x, "x");
            Objects.requireNonNull(y, "y");
            this.offsetX = x;
            this.offsetY = y;
            return this;
        }

        /**
         * Builds the image component.
         *
         * @return a new {@link Image}
         * @throws NullPointerException if {@code image(...)} was never called
         */
        public Image build() {
            return new Image(width, height, Objects.requireNonNull(image, "image"),
                    Objects.requireNonNull(imageMode, "imageMode"), redColor, greenColor, blueColor, rotation, tint,
                    offsetX, offsetY);
        }
    }
}
