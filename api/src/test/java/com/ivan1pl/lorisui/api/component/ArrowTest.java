package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

class ArrowTest {
    @Test
    void shouldReturnDefaultsWhenNothingIsSet() {
        Arrow arrow = Arrow.arrowBuilder().build();

        Assertions.assertEquals(ArrowStyle.FILLED, arrow.getArrowStyle());
        Assertions.assertNull(arrow.getHeadSize());
    }

    @Test
    void shouldKeepLinePropertiesSetBetweenItsOwn() {
        Arrow arrow = Arrow.arrowBuilder()
                .anchor(1, 2)
                .arrowStyle(ArrowStyle.HOLLOW)
                .addSegment(3, 4)
                .lineStyle(LineStyle.DASHED)
                .headSize(12f)
                .thickness(2f)
                .color(Color.RED)
                .build();

        Assertions.assertAll(
                () -> Assertions.assertEquals(2, arrow.getPointCount()),
                () -> Assertions.assertEquals(1, arrow.getPointX(0, 0, 0)),
                () -> Assertions.assertEquals(4, arrow.getPointY(1, 0, 0)),
                () -> Assertions.assertEquals(LineStyle.DASHED, arrow.getLineStyle()),
                () -> Assertions.assertEquals(2f, arrow.getThickness(), 1e-6f),
                () -> Assertions.assertSame(Color.RED, arrow.getColor()),
                () -> Assertions.assertEquals(ArrowStyle.HOLLOW, arrow.getArrowStyle()),
                () -> Assertions.assertEquals(12f, arrow.getHeadSize(), 1e-6f));
    }

    @Test
    void shouldEvaluateSuppliedPropertiesOnEachCall() {
        AtomicReference<ArrowStyle> arrowStyle = new AtomicReference<>(ArrowStyle.OPEN);
        AtomicReference<Float> headSize = new AtomicReference<>(8f);
        Arrow arrow = Arrow.arrowBuilder().arrowStyle(arrowStyle::get).headSize(headSize::get).build();

        arrowStyle.set(ArrowStyle.HOLLOW);
        headSize.set(null);

        Assertions.assertEquals(ArrowStyle.HOLLOW, arrow.getArrowStyle());
        Assertions.assertNull(arrow.getHeadSize());
    }

    @Test
    void shouldRejectHeadSizeWhenNotFiniteOrNotPositive() {
        List<Executable> checks = new ArrayList<>();
        for (float headSize : new float[] {0f, -1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            checks.add(() -> Assertions.assertEquals("Head size must be finite and greater than 0: " + headSize,
                    Assertions.assertThrows(IllegalArgumentException.class,
                            () -> Arrow.arrowBuilder().headSize(headSize)).getMessage()));
            Arrow supplied = Arrow.arrowBuilder().headSize(() -> headSize).build();
            checks.add(() -> Assertions.assertThrows(IllegalArgumentException.class, supplied::getHeadSize));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldRejectNullArguments() {
        Arrow.Builder builder = Arrow.arrowBuilder();

        Assertions.assertAll(
                () -> assertNullPointer("arrowStyle", () -> builder.arrowStyle((ArrowStyle) null)),
                () -> assertNullPointer("arrowStyle", () -> builder.arrowStyle((Supplier<ArrowStyle>) null)),
                () -> assertNullPointer("headSize", () -> builder.headSize(null)));
    }

    private static void assertNullPointer(String message, Executable executable) {
        Assertions.assertEquals(message,
                Assertions.assertThrows(NullPointerException.class, executable).getMessage());
    }
}
