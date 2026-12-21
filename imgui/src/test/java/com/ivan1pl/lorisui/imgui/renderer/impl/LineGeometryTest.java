package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Arrow;
import com.ivan1pl.lorisui.api.component.ArrowStyle;
import com.ivan1pl.lorisui.api.component.Line;
import com.ivan1pl.lorisui.api.component.LineStyle;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;

class LineGeometryTest {
    private static final float TOLERANCE = 1e-3f;

    @Test
    void shouldDrawNothingWhenThereIsNoDistanceToCover() {
        for (Line line : List.of(
                Line.lineBuilder().anchor(5, 5).build(),
                Line.lineBuilder().anchor(5, 5).addSegment(5, 5).build(),
                Arrow.arrowBuilder().anchor(5, 5).addSegment(5, 5).build())) {
            LineGeometry geometry = geometry(line);

            Assertions.assertTrue(geometry.getStrokes().isEmpty());
            Assertions.assertNull(geometry.getHead());
            Assertions.assertEquals(0, geometry.getWidth());
            Assertions.assertEquals(0, geometry.getHeight());
        }
    }

    @Test
    void shouldComputePointsFromScreenSize() {
        LineGeometry geometry = LineGeometry.of(Line.lineBuilder()
                .anchor((w, _) -> w / 4, (_, h) -> h / 4)
                .addSegment((w, _) -> w / 2, (_, h) -> h / 2)
                .thickness(2f)
                .build(), 800, 600, true);

        assertStrokes(geometry, new float[] {200, 150, 400, 300});
    }

    @Test
    void shouldMoveOddThicknessHalfAPixelAcrossTheLineOnly() {
        assertStrokes(geometry(line(1f, 10, 20, 30, 20)), new float[] {10, 20.5f, 30, 20.5f});
        assertStrokes(geometry(line(3f, 10, 20, 10, 40)), new float[] {10.5f, 20, 10.5f, 40});
        assertStrokes(geometry(line(2f, 10, 20, 30, 20)), new float[] {10, 20, 30, 20});
        assertStrokes(geometry(line(1f, 10, 20, 30, 20, 30, 40)),
                new float[] {10, 20.5f, 30.5f, 20.5f, 30.5f, 40});
    }

    @Test
    void shouldDrawLineThinnerThanAPixelAsOnePixel() {
        Assertions.assertEquals(1f, geometry(line(0.25f, 0, 0, 10, 0)).getThickness(), TOLERANCE);
    }

    @Test
    void shouldSplitLineIntoDashesWhenDashed() {
        Line line = Line.lineBuilder().anchor(0, 10).addSegment(30, 10).thickness(2f).lineStyle(LineStyle.DASHED)
                .build();

        assertStrokes(geometry(line), new float[] {0, 10, 8, 10}, new float[] {12, 10, 20, 10},
                new float[] {24, 10, 30, 10});
    }

    @Test
    void shouldContinueDashesAroundCorners() {
        Line line = Line.lineBuilder().anchor(0, 10).addSegment(16, 10).addSegment(16, 30).thickness(2f)
                .lineStyle(LineStyle.DASHED).build();

        assertStrokes(geometry(line), new float[] {0, 10, 8, 10}, new float[] {12, 10, 16, 10, 16, 14},
                new float[] {16, 18, 16, 26});
    }

    @Test
    void shouldNotAddEmptyDashWhenDashEndsAtCorner() {
        Line line = Line.lineBuilder().anchor(0, 10).addSegment(8, 10).addSegment(8, 30).thickness(2f)
                .lineStyle(LineStyle.DASHED).build();

        assertStrokes(geometry(line), new float[] {0, 10, 8, 10}, new float[] {8, 14, 8, 22},
                new float[] {8, 26, 8, 30});
    }

    @Test
    void shouldDrawSquareDotsWhenDotted() {
        Line line = Line.lineBuilder().anchor(0, 10).addSegment(14, 10).thickness(2f).lineStyle(LineStyle.DOTTED)
                .build();

        assertStrokes(geometry(line), new float[] {0, 10, 2, 10}, new float[] {6, 10, 8, 10},
                new float[] {12, 10, 14, 10});
    }

    @Test
    void shouldDrawSolidWhenDashesWouldBeTooMany() {
        Line line = Line.lineBuilder().addSegment(Integer.MAX_VALUE, 0).lineStyle(LineStyle.DOTTED).build();

        Assertions.assertEquals(1, geometry(line).getStrokes().size());
    }

    @Test
    void shouldCutSharpCornersOnly() {
        LineGeometry right = geometry(line(2f, 0, 10, 20, 10, 20, 30));
        LineGeometry sharp = geometry(line(2f, 0, 10, 50, 10, 0, 20));
        LineGeometry reversed = geometry(line(2f, 0, 10, 50, 10, 0, 10));

        Assertions.assertEquals(6, right.getStrokes().getFirst().length);
        Assertions.assertEquals(8, sharp.getStrokes().getFirst().length);
        Assertions.assertEquals(8, reversed.getStrokes().getFirst().length);
        // Without the cut the spike would reach about 60
        Assertions.assertTrue(sharp.getWidth() <= 52, "Width: " + sharp.getWidth());
        Assertions.assertEquals(51, reversed.getWidth());
    }

    @Test
    void shouldReportSpaceUpToTheOuterEdges() {
        LineGeometry line = geometry(line(4f, 10, 10, 50, 10, 50, 30));
        LineGeometry thin = geometry(line(1f, 0, 10, 20, 10));
        LineGeometry arrow = geometry(arrow(ArrowStyle.HOLLOW, 10f, 2f));

        Assertions.assertAll(
                () -> Assertions.assertEquals(52, line.getWidth()),
                () -> Assertions.assertEquals(30, line.getHeight()),
                () -> Assertions.assertEquals(20, thin.getWidth()),
                () -> Assertions.assertEquals(11, thin.getHeight()),
                () -> Assertions.assertEquals(100, arrow.getWidth()),
                () -> Assertions.assertEquals(60, arrow.getHeight()));
    }

    @Test
    void shouldEndLineAtFilledHeadAndOverlapItOnlyWhenOpaque() {
        Arrow arrow = arrow(ArrowStyle.FILLED, 6f, 2f);
        LineGeometry opaque = LineGeometry.of(arrow, 0, 0, true);
        LineGeometry translucent = LineGeometry.of(arrow, 0, 0, false);

        assertStrokes(opaque, new float[] {0, 50, 95, 50});
        assertStrokes(translucent, new float[] {0, 50, 94, 50});
        Assertions.assertArrayEquals(new float[] {100, 50.5f, 94, 56.5f, 94, 43.5f, 100, 49.5f}, opaque.getHead(),
                TOLERANCE);
    }

    @Test
    void shouldUseDefaultHeadSizeOfArrowStyle() {
        Arrow filled = Arrow.arrowBuilder().anchor(0, 50).addSegment(100, 50).thickness(2f).build();
        Arrow hollow = Arrow.arrowBuilder().anchor(0, 50).addSegment(100, 50).thickness(2f)
                .arrowStyle(ArrowStyle.HOLLOW).build();

        assertStrokes(LineGeometry.of(filled, 0, 0, false), new float[] {0, 50, 94, 50});
        assertStrokes(LineGeometry.of(hollow, 0, 0, false), new float[] {0, 50, 90, 50});
    }

    @Test
    void shouldPointHeadAlongLastSegmentInFillWindingOrder() {
        int[][] ends = {{100, 50}, {0, 50}, {50, 100}, {50, 0}, {90, 90}, {10, 20}};
        List<Executable> checks = new ArrayList<>();
        for (ArrowStyle style : ArrowStyle.values()) {
            for (int[] end : ends) {
                Arrow arrow = Arrow.arrowBuilder().anchor(50, 50).addSegment(end[0], end[1]).thickness(2f)
                        .arrowStyle(style).headSize(12f).build();
                float[] head = geometry(arrow).getHead();
                String name = style + " to " + end[0] + ", " + end[1];
                checks.add(() -> Assertions.assertTrue(signedArea(head) > 0, name));
                checks.add(() -> Assertions.assertTrue(
                        Math.hypot(head[0] - end[0], head[1] - end[1]) < 2f, name));
            }
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldHideLastSegmentWhenShorterThanHead() {
        Arrow bent = Arrow.arrowBuilder().anchor(10, 0).addSegment(10, 50).addSegment(14, 50).thickness(2f)
                .headSize(10f).build();
        Arrow straight = Arrow.arrowBuilder().anchor(10, 50).addSegment(14, 50).thickness(2f).headSize(10f).build();

        assertStrokes(geometry(bent), new float[] {10, 0, 10, 50});
        Assertions.assertTrue(geometry(straight).getStrokes().isEmpty());
        Assertions.assertNotNull(geometry(straight).getHead());
    }

    @Test
    void shouldFillHeadTooShortForItsStrokes() {
        Assertions.assertAll(
                () -> Assertions.assertEquals(ArrowStyle.FILLED,
                        geometry(arrow(ArrowStyle.HOLLOW, 9f, 4f)).getHeadStyle()),
                () -> Assertions.assertEquals(ArrowStyle.HOLLOW,
                        geometry(arrow(ArrowStyle.HOLLOW, 10f, 4f)).getHeadStyle()),
                () -> Assertions.assertEquals(ArrowStyle.FILLED,
                        geometry(arrow(ArrowStyle.OPEN, 4f, 4f)).getHeadStyle()),
                () -> Assertions.assertEquals(ArrowStyle.OPEN,
                        geometry(arrow(ArrowStyle.OPEN, 5f, 4f)).getHeadStyle()));
    }

    private static LineGeometry geometry(Line line) {
        return LineGeometry.of(line, 800, 600, true);
    }

    private static Line line(float thickness, int... points) {
        Line.Builder builder = Line.lineBuilder().thickness(thickness).anchor(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) {
            builder.addSegment(points[i], points[i + 1]);
        }
        return builder.build();
    }

    private static Arrow arrow(ArrowStyle style, float headSize, float thickness) {
        return Arrow.arrowBuilder().anchor(0, 50).addSegment(100, 50).arrowStyle(style).headSize(headSize)
                .thickness(thickness).build();
    }

    private static float signedArea(float[] polygon) {
        float area = 0f;
        for (int i = 0; i < polygon.length; i += 2) {
            int next = (i + 2) % polygon.length;
            area += polygon[i] * polygon[next + 1] - polygon[next] * polygon[i + 1];
        }
        return area / 2f;
    }

    private static void assertStrokes(LineGeometry geometry, float[]... expected) {
        Assertions.assertEquals(expected.length, geometry.getStrokes().size());
        for (int i = 0; i < expected.length; ++i) {
            Assertions.assertArrayEquals(expected[i], geometry.getStrokes().get(i), TOLERANCE);
        }
    }
}
