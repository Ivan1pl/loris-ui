package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

class BackgroundTest {
    @Test
    void shouldRejectNullImagePathModeOrColor() {
        ImageMode mode = ImageMode.fit();

        Assertions.assertAll(
                () -> Assertions.assertEquals("image", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.image(null, mode)).getMessage()),
                () -> Assertions.assertEquals("imageMode", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.image("bg.png", null)).getMessage()),
                () -> Assertions.assertEquals("image", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.maskedImage(null, mode, (Color) null, null, null)).getMessage()),
                () -> Assertions.assertEquals("imageMode", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.maskedImage("bg.png", null, (Color) null, null, null)).getMessage()),
                () -> Assertions.assertEquals("color", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.color(null)).getMessage()));
    }

    @Test
    void shouldAcceptNullMaskColorsWhenMaskedImageCreated() {
        ImageMode mode = ImageMode.fit();

        Background.MaskedImage masked = Assertions.assertInstanceOf(Background.MaskedImage.class,
                Background.maskedImage("bg.png", mode, (Color) null, null, null));

        Assertions.assertAll(
                () -> Assertions.assertEquals("bg.png", masked.getImage()),
                () -> Assertions.assertSame(mode, masked.getImageMode()),
                () -> Assertions.assertNull(masked.getRedColor()),
                () -> Assertions.assertNull(masked.getGreenColor()),
                () -> Assertions.assertNull(masked.getBlueColor()));
    }

    @Test
    void shouldEvaluateSuppliedMaskColorsOnEachCall() {
        AtomicReference<Color> red = new AtomicReference<>(Color.RED);
        Background.MaskedImage masked = Assertions.assertInstanceOf(Background.MaskedImage.class,
                Background.maskedImage("bg.png", ImageMode.fit(), red::get, () -> Color.GREEN, () -> null));

        Assertions.assertSame(Color.RED, masked.getRedColor());
        red.set(Color.WHITE);

        Assertions.assertSame(Color.WHITE, masked.getRedColor());
        Assertions.assertSame(Color.GREEN, masked.getGreenColor());
        Assertions.assertNull(masked.getBlueColor());
    }

    @Test
    void shouldRejectNullMaskColorSuppliers() {
        ImageMode mode = ImageMode.fit();
        Supplier<Color> color = () -> Color.RED;

        Assertions.assertAll(
                () -> Assertions.assertEquals("redColor", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.maskedImage("bg.png", mode, null, color, color)).getMessage()),
                () -> Assertions.assertEquals("greenColor", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.maskedImage("bg.png", mode, color, null, color)).getMessage()),
                () -> Assertions.assertEquals("blueColor", Assertions.assertThrows(NullPointerException.class,
                        () -> Background.maskedImage("bg.png", mode, color, color, null)).getMessage()));
    }
}
