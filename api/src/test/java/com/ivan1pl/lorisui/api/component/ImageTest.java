package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

class ImageTest {
    @Test
    void shouldRejectMissingImageAtSetterAndAtBuild() {
        ImageMode mode = ImageMode.fit();
        Image.Builder builder = Image.builder().size(10, 10);

        Assertions.assertAll(
                () -> assertNullPointer("image", () -> builder.image((String) null, mode)),
                () -> assertNullPointer("imageMode", () -> builder.image("image.png", null)),
                () -> assertNullPointer("image", () -> builder.image((Supplier<String>) null, () -> mode)),
                () -> assertNullPointer("imageMode", () -> builder.image(() -> "image.png", null)),
                () -> assertNullPointer("image", () -> Image.builder().size(10, 10).build()));
    }

    @Test
    void shouldHaveNoMaskByDefaultAndAcceptNullMaskColors() {
        Image unmasked = Image.builder().image("image.png", ImageMode.fit()).build();
        Image masked = Image.builder().image("image.png", ImageMode.fit()).mask(Color.RED, null, Color.BLUE).build();

        Assertions.assertNull(unmasked.getRedColor());
        Assertions.assertNull(unmasked.getGreenColor());
        Assertions.assertNull(unmasked.getBlueColor());
        Assertions.assertSame(Color.RED, masked.getRedColor());
        Assertions.assertNull(masked.getGreenColor());
        Assertions.assertSame(Color.BLUE, masked.getBlueColor());
    }

    @Test
    void shouldEvaluateSuppliedMaskColorsOnEachCall() {
        AtomicReference<Color> green = new AtomicReference<>(Color.RED);
        Image image = Image.builder().image("image.png", ImageMode.fit()).mask(() -> null, green::get, () -> null)
                .build();

        Assertions.assertSame(Color.RED, image.getGreenColor());
        green.set(Color.WHITE);

        Assertions.assertSame(Color.WHITE, image.getGreenColor());
    }

    @Test
    void shouldRejectNullMaskColorSuppliers() {
        Image.Builder builder = Image.builder();
        Supplier<Color> color = () -> Color.RED;

        Assertions.assertAll(
                () -> assertNullPointer("redColor", () -> builder.mask(null, color, color)),
                () -> assertNullPointer("greenColor", () -> builder.mask(color, null, color)),
                () -> assertNullPointer("blueColor", () -> builder.mask(color, color, null)));
    }

    private static void assertNullPointer(String expectedMessage, Executable executable) {
        Assertions.assertEquals(expectedMessage,
                Assertions.assertThrows(NullPointerException.class, executable).getMessage());
    }
}
