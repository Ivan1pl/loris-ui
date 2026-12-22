package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * A component that draws an image into an area of a fixed size, mapped onto that area as described by its
 * {@link ImageMode} and optionally recolored by mask colors.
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

    private Image(int width, int height, Supplier<String> image, Supplier<ImageMode> imageMode,
                  Supplier<Color> redColor, Supplier<Color> greenColor, Supplier<Color> blueColor) {
        this.width = width;
        this.height = height;
        this.image = image;
        this.imageMode = imageMode;
        this.redColor = redColor;
        this.greenColor = greenColor;
        this.blueColor = blueColor;
    }

    /**
     * Returns the width of the image area.
     *
     * @return the width in pixels
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the height of the image area.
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
     * The size defaults to 0 by 0 pixels, and by default the image is drawn in its own colors, without a mask.
     */
    public static class Builder {
        private int width;
        private int height;
        private Supplier<String> image;
        private Supplier<ImageMode> imageMode;
        private Supplier<Color> redColor = () -> null;
        private Supplier<Color> greenColor = () -> null;
        private Supplier<Color> blueColor = () -> null;

        private Builder() {}

        /**
         * Sets the size of the image area.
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
         * Builds the image component.
         *
         * @return a new {@link Image}
         * @throws NullPointerException if {@code image(...)} was never called
         */
        public Image build() {
            return new Image(width, height, Objects.requireNonNull(image, "image"),
                    Objects.requireNonNull(imageMode, "imageMode"), redColor, greenColor, blueColor);
        }
    }
}
