package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.stream.Stream;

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

    @Test
    void shouldHaveNoRotationTintOrOffsetByDefault() {
        Image image = builder().build();

        Assertions.assertEquals(0f, image.getRotation(), 1e-6f);
        Assertions.assertNull(image.getTint());
        Assertions.assertEquals(0, image.getOffsetX());
        Assertions.assertEquals(0, image.getOffsetY());
    }

    @Test
    void shouldReturnFixedAndSuppliedRotationAndTintEvaluatedOnEachCall() {
        AtomicReference<Float> rotation = new AtomicReference<>(90f);
        AtomicReference<Color> tint = new AtomicReference<>(Color.RED);
        Image fixed = builder().rotation(-450f).tint(Color.BLUE).build();
        Image supplied = builder().rotation(rotation::get).tint(tint::get).build();

        Assertions.assertEquals(-450f, fixed.getRotation(), 1e-6f);
        Assertions.assertSame(Color.BLUE, fixed.getTint());
        Assertions.assertEquals(90f, supplied.getRotation(), 1e-6f);
        Assertions.assertSame(Color.RED, supplied.getTint());

        rotation.set(725f);
        tint.set(Color.WHITE);

        Assertions.assertEquals(725f, supplied.getRotation(), 1e-6f);
        Assertions.assertSame(Color.WHITE, supplied.getTint());
    }

    @Test
    void shouldReturnFixedAndSuppliedOffsetWithoutChangingTheSize() {
        AtomicInteger x = new AtomicInteger(3);
        AtomicInteger y = new AtomicInteger(4);
        Image fixed = builder().size(100, 80).offset(50, 65).build();
        Image supplied = builder().size(100, 80).offset(x::get, y::get).build();

        Assertions.assertEquals(50, fixed.getOffsetX());
        Assertions.assertEquals(65, fixed.getOffsetY());
        Assertions.assertEquals(100, fixed.getWidth());
        Assertions.assertEquals(80, fixed.getHeight());
        Assertions.assertEquals(3, supplied.getOffsetX());
        Assertions.assertEquals(4, supplied.getOffsetY());

        x.set(7);
        y.set(0);

        Assertions.assertEquals(7, supplied.getOffsetX());
        Assertions.assertEquals(0, supplied.getOffsetY());
        Assertions.assertEquals(100, supplied.getWidth());
        Assertions.assertEquals(80, supplied.getHeight());
    }

    @Test
    void shouldRejectRotationThatIsNotFiniteAtSetterAndAtGetter() {
        Assertions.assertAll(Stream.of(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)
                .<Executable>map(value -> () -> {
                    String message = "Rotation must be finite: " + value;
                    Image supplied = builder().rotation(() -> value).build();

                    assertIllegalArgument(message, () -> builder().rotation(value));
                    assertIllegalArgument(message, supplied::getRotation);
                }));
    }

    @Test
    void shouldRejectNegativeOffsetsAtSetterAndAtGetters() {
        Image supplied = builder().offset(() -> -1, () -> -2).build();

        Assertions.assertAll(
                () -> assertIllegalArgument("Horizontal offset must not be negative: -1",
                        () -> builder().offset(-1, 0)),
                () -> assertIllegalArgument("Vertical offset must not be negative: -2",
                        () -> builder().offset(0, -2)),
                () -> assertIllegalArgument("Horizontal offset must not be negative: -1", supplied::getOffsetX),
                () -> assertIllegalArgument("Vertical offset must not be negative: -2", supplied::getOffsetY));
    }

    @Test
    void shouldAcceptNullTintFixedAndSupplied() {
        Image fixed = builder().tint(Color.RED).tint((Color) null).build();
        Image supplied = builder().tint(() -> null).build();

        Assertions.assertNull(fixed.getTint());
        Assertions.assertNull(supplied.getTint());
    }

    @Test
    void shouldRejectNullRotationTintAndOffsetSuppliers() {
        Image.Builder builder = builder();
        IntSupplier offset = () -> 1;

        Assertions.assertAll(
                () -> assertNullPointer("rotation", () -> builder.rotation((Supplier<Float>) null)),
                () -> assertNullPointer("tint", () -> builder.tint((Supplier<Color>) null)),
                () -> assertNullPointer("x", () -> builder.offset(null, offset)),
                () -> assertNullPointer("y", () -> builder.offset(offset, null)));
    }

    @Test
    void shouldCheckHorizontalOffsetFirstAndKeepTheEarlierOffsetWhenRejecting() {
        Image.Builder builder = builder().offset(5, 6);

        assertIllegalArgument("Horizontal offset must not be negative: -1", () -> builder.offset(-1, -2));
        assertIllegalArgument("Vertical offset must not be negative: -2", () -> builder.offset(7, -2));

        Image image = builder.build();
        Assertions.assertEquals(5, image.getOffsetX());
        Assertions.assertEquals(6, image.getOffsetY());
    }

    @Test
    void shouldCheckHorizontalOffsetSupplierFirst() {
        assertNullPointer("x", () -> builder().offset(null, null));
    }

    private static Image.Builder builder() {
        return Image.builder().image("image.png", ImageMode.fit());
    }

    private static void assertIllegalArgument(String expectedMessage, Executable executable) {
        Assertions.assertEquals(expectedMessage,
                Assertions.assertThrows(IllegalArgumentException.class, executable).getMessage());
    }

    private static void assertNullPointer(String expectedMessage, Executable executable) {
        Assertions.assertEquals(expectedMessage,
                Assertions.assertThrows(NullPointerException.class, executable).getMessage());
    }
}
