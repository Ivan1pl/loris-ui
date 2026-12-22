package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

class TextTest {
    private static final BundleKeyResolver RESOLVER = (key, _) -> "<" + key + ">";

    @Test
    void shouldComposeTextAppendAndLocalizedPieces() {
        Text text = Text.builder()
                .text("Hello")
                .append(", ")
                .appendLocalized("name")
                .append(() -> "!")
                .width(100)
                .build();

        Assertions.assertEquals("Hello, <name>!", text.getText(RESOLVER));
    }

    @Test
    void shouldTreatNullPiecesAndUnsetTextAsEmpty() {
        Text withNullPiece = Text.builder()
                .text("a")
                .append(() -> null)
                .append(_ -> null)
                .append("b")
                .width(100)
                .build();
        Text unset = Text.builder()
                .width(100)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertEquals("ab", withNullPiece.getText(RESOLVER)),
                () -> Assertions.assertEquals("", unset.getText(RESOLVER)),
                () -> Assertions.assertNull(unset.getColor()));
    }

    @Test
    void shouldRejectNullConstantTextAtSetter() {
        Text.Builder builder = Text.builder();

        Assertions.assertAll(
                () -> assertNullPointer("text", () -> builder.text((String) null)),
                () -> assertNullPointer("text", () -> builder.append((String) null)),
                () -> assertNullPointer("text", () -> builder.text((Supplier<String>) null)),
                () -> assertNullPointer("key", () -> builder.localizedText((String) null)),
                () -> assertNullPointer("key", () -> builder.appendLocalized((String) null)),
                () -> assertNullPointer("align", () -> builder.align(null)),
                () -> assertNullPointer("wrapMode", () -> builder.wrapMode(null)),
                () -> assertNullPointer("underline", () -> builder.underline((Supplier<Boolean>) null)));
    }

    @Test
    void shouldNotWrapUnlessWrapModeIsSet() {
        Text unset = Text.builder()
                .width(100)
                .build();
        Text wrapped = Text.builder()
                .width(100)
                .wrapMode(Text.WrapMode.WORD_WRAP)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertEquals(Text.WrapMode.NO_WRAP, unset.getWrapMode()),
                () -> Assertions.assertEquals(Text.WrapMode.WORD_WRAP, wrapped.getWrapMode()));
    }

    @Test
    void shouldNotUnderlineUnlessUnderlineIsSet() {
        Text unset = Text.builder()
                .width(100)
                .build();
        Text underlined = Text.builder()
                .width(100)
                .underline(true)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertFalse(unset.isUnderline()),
                () -> Assertions.assertTrue(underlined.isUnderline()));
    }

    @Test
    void shouldEvaluateUnderlineSupplierOnEachCall() {
        boolean[] underline = { false };
        Text text = Text.builder()
                .width(100)
                .underline(() -> underline[0])
                .build();

        boolean before = text.isUnderline();
        underline[0] = true;

        Assertions.assertAll(
                () -> Assertions.assertFalse(before),
                () -> Assertions.assertTrue(text.isUnderline()));
    }

    @Test
    void shouldHaveNoOutlineOrShadowUnlessAColorIsSet() {
        Text text = Text.builder()
                .width(100)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertNull(text.getOutlineColor()),
                () -> Assertions.assertEquals(1f, text.getOutlineThickness(), 1e-6f),
                () -> Assertions.assertNull(text.getShadowColor()),
                () -> Assertions.assertEquals(1f, text.getShadowOffsetX(), 1e-6f),
                () -> Assertions.assertEquals(1f, text.getShadowOffsetY(), 1e-6f));
    }

    @Test
    void shouldReturnConstantAndSuppliedEffectValues() {
        Color red = Color.RED;
        Color blue = Color.BLUE;
        AtomicReference<Color> color = new AtomicReference<>();
        AtomicReference<Float> size = new AtomicReference<>(2f);
        Text constant = Text.builder()
                .width(100)
                .outlineColor(red)
                .outlineThickness(2.5f)
                .shadowColor(blue)
                .shadowOffset(-3f, 0f)
                .build();
        Text nullColors = Text.builder()
                .width(100)
                .outlineColor((Color) null)
                .shadowColor((Color) null)
                .build();
        Text supplied = Text.builder()
                .width(100)
                .outlineColor(color::get)
                .outlineThickness(size::get)
                .shadowColor(color::get)
                .shadowOffset(size::get, () -> size.get() + 1f)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertSame(red, constant.getOutlineColor()),
                () -> Assertions.assertEquals(2.5f, constant.getOutlineThickness(), 1e-6f),
                () -> Assertions.assertSame(blue, constant.getShadowColor()),
                () -> Assertions.assertEquals(-3f, constant.getShadowOffsetX(), 1e-6f),
                () -> Assertions.assertEquals(0f, constant.getShadowOffsetY(), 1e-6f),
                () -> Assertions.assertNull(nullColors.getOutlineColor()),
                () -> Assertions.assertNull(nullColors.getShadowColor()),
                () -> Assertions.assertNull(supplied.getOutlineColor()),
                () -> Assertions.assertNull(supplied.getShadowColor()));

        color.set(red);
        size.set(4f);

        Assertions.assertAll(
                () -> Assertions.assertSame(red, supplied.getOutlineColor()),
                () -> Assertions.assertSame(red, supplied.getShadowColor()),
                () -> Assertions.assertEquals(4f, supplied.getOutlineThickness(), 1e-6f),
                () -> Assertions.assertEquals(4f, supplied.getShadowOffsetX(), 1e-6f),
                () -> Assertions.assertEquals(5f, supplied.getShadowOffsetY(), 1e-6f));
    }

    @Test
    void shouldRejectOutlineThicknessWhenNotFiniteOrNotPositive() {
        List<Executable> checks = new ArrayList<>();
        for (float thickness : new float[] {0f, -1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            String message = "Outline thickness must be finite and greater than 0: " + thickness;
            Text supplied = Text.builder().width(100).outlineThickness(() -> thickness).build();
            checks.add(() -> assertIllegalArgument(message, () -> Text.builder().outlineThickness(thickness)));
            checks.add(() -> assertIllegalArgument(message, supplied::getOutlineThickness));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldRejectShadowOffsetWhenNotFiniteOnEitherAxis() {
        List<Executable> checks = new ArrayList<>();
        for (float offset : new float[] {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            String horizontal = "Horizontal shadow offset must be finite: " + offset;
            String vertical = "Vertical shadow offset must be finite: " + offset;
            Text supplied = Text.builder().width(100).shadowOffset(() -> offset, () -> offset).build();
            checks.add(() -> assertIllegalArgument(horizontal, () -> Text.builder().shadowOffset(offset, 1f)));
            checks.add(() -> assertIllegalArgument(vertical, () -> Text.builder().shadowOffset(1f, offset)));
            checks.add(() -> assertIllegalArgument(horizontal, () -> Text.builder().shadowOffset(offset, offset)));
            checks.add(() -> assertIllegalArgument(horizontal, supplied::getShadowOffsetX));
            checks.add(() -> assertIllegalArgument(vertical, supplied::getShadowOffsetY));
        }
        Text negative = Text.builder().width(100).shadowOffset(-2f, -2f).build();
        checks.add(() -> Assertions.assertEquals(-2f, negative.getShadowOffsetX(), 1e-6f));
        checks.add(() -> Assertions.assertEquals(-2f, negative.getShadowOffsetY(), 1e-6f));
        Assertions.assertAll(checks);
    }

    @Test
    void shouldRejectNullEffectSuppliersCheckingXBeforeY() {
        Text.Builder builder = Text.builder().width(100).shadowOffset(2f, 3f);
        Supplier<Float> offset = () -> 5f;

        Assertions.assertAll(
                () -> assertNullPointer("outlineColor", () -> builder.outlineColor((Supplier<Color>) null)),
                () -> assertNullPointer("outlineThickness",
                        () -> builder.outlineThickness((Supplier<Float>) null)),
                () -> assertNullPointer("shadowColor", () -> builder.shadowColor((Supplier<Color>) null)),
                () -> assertNullPointer("x", () -> builder.shadowOffset(null, null)),
                () -> assertNullPointer("x", () -> builder.shadowOffset(null, offset)),
                () -> assertNullPointer("y", () -> builder.shadowOffset(offset, null)));
        Text text = builder.build();
        Assertions.assertAll(
                () -> Assertions.assertEquals(2f, text.getShadowOffsetX(), 1e-6f),
                () -> Assertions.assertEquals(3f, text.getShadowOffsetY(), 1e-6f));
    }

    @Test
    void shouldRequireWidthWhenBuilt() {
        Text.Builder builder = Text.builder().text("no width");

        assertNullPointer("width", builder::build);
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
