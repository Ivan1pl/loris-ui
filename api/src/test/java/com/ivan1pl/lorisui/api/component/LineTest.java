package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntBinaryOperator;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

class LineTest {
    @Test
    void shouldReturnDefaultsWhenNothingIsSet() {
        Line line = Line.lineBuilder().build();

        Assertions.assertAll(
                () -> Assertions.assertEquals(1, line.getPointCount()),
                () -> Assertions.assertEquals(0, line.getPointX(0, 800, 600)),
                () -> Assertions.assertEquals(0, line.getPointY(0, 800, 600)),
                () -> Assertions.assertEquals(LineStyle.SOLID, line.getLineStyle()),
                () -> Assertions.assertEquals(1f, line.getThickness(), 1e-6f),
                () -> Assertions.assertNull(line.getColor()));
    }

    @Test
    void shouldReturnAnchorThenSegmentsInOrderFromEveryOverload() {
        AtomicInteger moving = new AtomicInteger(5);
        Line line = Line.lineBuilder()
                .addSegment(3, 4)
                .addSegment(moving::get, () -> moving.get() + 1)
                .addSegment((w, _) -> w / 2, (_, h) -> h / 2)
                .anchor(1, 2)
                .build();

        moving.set(7);

        Assertions.assertAll(
                () -> Assertions.assertEquals(4, line.getPointCount()),
                () -> assertPoint(1, 2, line, 0),
                () -> assertPoint(3, 4, line, 1),
                () -> assertPoint(7, 8, line, 2),
                () -> assertPoint(400, 300, line, 3),
                () -> Assertions.assertThrows(IndexOutOfBoundsException.class, () -> line.getPointX(4, 800, 600)));
    }

    @Test
    void shouldReturnDynamicAnchor() {
        Line supplied = Line.lineBuilder().anchor(() -> 10, () -> 20).build();
        Line computed = Line.lineBuilder().anchor((w, _) -> w - 1, (_, h) -> h - 2).build();

        assertPoint(10, 20, supplied, 0);
        assertPoint(799, 598, computed, 0);
    }

    @Test
    void shouldEvaluateSuppliedPropertiesOnEachCall() {
        AtomicReference<LineStyle> lineStyle = new AtomicReference<>(LineStyle.SOLID);
        AtomicReference<Float> thickness = new AtomicReference<>(1f);
        AtomicReference<Color> color = new AtomicReference<>(Color.RED);
        Line line = Line.lineBuilder().lineStyle(lineStyle::get).thickness(thickness::get).color(color::get).build();

        lineStyle.set(LineStyle.DOTTED);
        thickness.set(2.5f);
        color.set(null);

        Assertions.assertAll(
                () -> Assertions.assertEquals(LineStyle.DOTTED, line.getLineStyle()),
                () -> Assertions.assertEquals(2.5f, line.getThickness(), 1e-6f),
                () -> Assertions.assertNull(line.getColor()));
    }

    @Test
    void shouldNotChangeBuiltLineWhenBuilderIsReused() {
        Line.Builder builder = Line.lineBuilder().addSegment(1, 1);
        Line line = builder.build();

        builder.addSegment(2, 2);

        Assertions.assertEquals(2, line.getPointCount());
    }

    @Test
    void shouldRejectThicknessWhenNotFiniteOrNotPositive() {
        List<Executable> checks = new ArrayList<>();
        for (float thickness : new float[] {0f, -1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            checks.add(() -> Assertions.assertEquals("Thickness must be finite and greater than 0: " + thickness,
                    Assertions.assertThrows(IllegalArgumentException.class,
                            () -> Line.lineBuilder().thickness(thickness)).getMessage()));
            Line supplied = Line.lineBuilder().thickness(() -> thickness).build();
            checks.add(() -> Assertions.assertThrows(IllegalArgumentException.class, supplied::getThickness));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldRejectNullArguments() {
        Line.Builder builder = Line.lineBuilder();
        IntSupplier supplier = () -> 0;
        IntBinaryOperator operator = (_, _) -> 0;

        Assertions.assertAll(
                () -> assertNullPointer("x", () -> builder.anchor(null, supplier)),
                () -> assertNullPointer("y", () -> builder.anchor(supplier, null)),
                () -> assertNullPointer("x", () -> builder.anchor(null, operator)),
                () -> assertNullPointer("y", () -> builder.anchor(operator, null)),
                () -> assertNullPointer("x", () -> builder.addSegment(null, supplier)),
                () -> assertNullPointer("y", () -> builder.addSegment(supplier, null)),
                () -> assertNullPointer("x", () -> builder.addSegment(null, operator)),
                () -> assertNullPointer("y", () -> builder.addSegment(operator, null)),
                () -> assertNullPointer("lineStyle", () -> builder.lineStyle((LineStyle) null)),
                () -> assertNullPointer("lineStyle", () -> builder.lineStyle((Supplier<LineStyle>) null)),
                () -> assertNullPointer("thickness", () -> builder.thickness(null)),
                () -> assertNullPointer("color", () -> builder.color((Supplier<Color>) null)));
    }

    private static void assertPoint(int x, int y, Line line, int index) {
        Assertions.assertEquals(x, line.getPointX(index, 800, 600));
        Assertions.assertEquals(y, line.getPointY(index, 800, 600));
    }

    private static void assertNullPointer(String message, Executable executable) {
        Assertions.assertEquals(message,
                Assertions.assertThrows(NullPointerException.class, executable).getMessage());
    }
}
