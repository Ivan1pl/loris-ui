package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.core.IntBiFunction;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntBinaryOperator;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

class PanelTest {
    @Test
    void shouldRejectNullIdWhenAnyPanelFactoryCalled() {
        Assertions.assertAll(
                () -> assertNullPointer("id", () -> Panel.panelBuilder((String) null)),
                () -> assertNullPointer("id", () -> Panel.panelBuilder((Supplier<String>) null)),
                () -> assertNullPointer("id", () -> Button.buttonBuilder((String) null)),
                () -> assertNullPointer("id", () -> Button.buttonBuilder((Supplier<String>) null)),
                () -> assertNullPointer("id", () -> Popup.popupBuilder((String) null)),
                () -> assertNullPointer("id", () -> Popup.popupBuilder((Supplier<String>) null)),
                () -> assertNullPointer("id", () -> ModalPopup.popupBuilder(null)));
    }

    @Test
    void shouldRejectBuildWhenSizeNeverSet() {
        Assertions.assertAll(
                () -> assertNullPointer("width", () -> Panel.panelBuilder("panel").build()),
                () -> assertNullPointer("width", () -> Button.buttonBuilder("button").build()),
                () -> assertNullPointer("width", () -> Popup.popupBuilder("popup").build()),
                () -> assertNullPointer("width", () -> ModalPopup.popupBuilder("modal").build()));
    }

    @Test
    void shouldApplyDefaultsWhenOptionalPropertiesUnset() {
        Panel panel = Panel.panelBuilder("panel").size(10, 10).build();

        Assertions.assertAll(
                () -> Assertions.assertEquals("panel", panel.getId()),
                () -> Assertions.assertTrue(panel.isOpen()),
                () -> Assertions.assertEquals(Layout.VERTICAL, panel.getLayout()),
                () -> Assertions.assertEquals(ScrollDirection.VERTICAL, panel.getScrollDirection()),
                () -> Assertions.assertTrue(panel.isGrabsMouseWheel()),
                () -> Assertions.assertEquals(1f, panel.getScrollSpeed(), 1e-6f),
                () -> Assertions.assertFalse(panel.isIgnoreMouseInput()),
                () -> Assertions.assertNull(panel.getBackground()),
                () -> Assertions.assertNull(panel.getTooltip()),
                () -> Assertions.assertEquals(0, panel.getX(800, 600)),
                () -> Assertions.assertEquals(0, panel.getY(800, 600)),
                () -> Assertions.assertEquals(0, panel.getPaddingTop()),
                () -> Assertions.assertEquals(0, panel.getPaddingBottom()),
                () -> Assertions.assertEquals(0, panel.getPaddingLeft()),
                () -> Assertions.assertEquals(0, panel.getPaddingRight()));
    }

    @Test
    void shouldKeepLayoutWhenSet() {
        List<Executable> checks = new ArrayList<>();
        for (Layout layout : Layout.values()) {
            for (Panel panel : buildEachType(builder -> builder.layout(layout))) {
                checks.add(() -> Assertions.assertEquals(layout, panel.getLayout(), panel.getId()));
            }
        }

        Assertions.assertAll(checks);
    }

    @Test
    void shouldKeepIgnoreMouseInputForEachPanelTypeWhenSet() {
        List<Executable> checks = new ArrayList<>();
        for (boolean ignoreMouseInput : new boolean[] {true, false}) {
            for (Panel panel : buildEachType(builder -> builder.ignoreMouseInput(ignoreMouseInput))) {
                checks.add(() -> Assertions.assertEquals(ignoreMouseInput, panel.isIgnoreMouseInput(), panel.getId()));
            }
        }

        Assertions.assertAll(checks);
    }

    @Test
    void shouldSetEverySideWhenPaddingSet() {
        assertPadding(buildEachType(builder -> builder.padding(7)), 7, 7, 7, 7);
    }

    @Test
    void shouldKeepEachSideWhenSidesSetSeparately() {
        List<Panel> panels = buildEachType(builder -> builder
                .paddingTop(1)
                .paddingBottom(2)
                .paddingLeft(3)
                .paddingRight(4));

        assertPadding(panels, 1, 2, 3, 4);
    }

    @Test
    void shouldSetSidesClockwiseFromTopWhenPaddingSetPerSide() {
        assertPadding(buildEachType(builder -> builder.padding(1, 2, 3, 4)), 1, 3, 4, 2);
    }

    @Test
    void shouldReplaceEverySideWhenPaddingSetPerSideAfterOtherSetters() {
        List<Panel> afterAll = buildEachType(builder -> builder
                .padding(5)
                .padding(1, 2, 3, 4));
        List<Panel> afterSides = buildEachType(builder -> builder
                .paddingTop(9)
                .paddingBottom(9)
                .paddingLeft(9)
                .paddingRight(9)
                .padding(0, 1, 2, 3));
        List<Panel> overriddenBySide = buildEachType(builder -> builder
                .padding(1, 2, 3, 4)
                .paddingLeft(7));

        Assertions.assertAll(
                () -> assertPadding(afterAll, 1, 3, 4, 2),
                () -> assertPadding(afterSides, 0, 2, 3, 1),
                () -> assertPadding(overriddenBySide, 1, 3, 7, 2));
    }

    @Test
    void shouldRejectNegativePerSidePaddingWithoutChangingAnySide() {
        Panel.Builder builder = Panel.panelBuilder("panel")
                .size(10, 10)
                .padding(1, 2, 3, 4);

        Assertions.assertAll(
                () -> assertIllegalArgument("Top padding must not be negative: -1",
                        () -> builder.padding(-1, 5, 5, 5)),
                () -> assertIllegalArgument("Right padding must not be negative: -2",
                        () -> builder.padding(5, -2, 5, 5)),
                () -> assertIllegalArgument("Bottom padding must not be negative: -3",
                        () -> builder.padding(5, 5, -3, 5)),
                () -> assertIllegalArgument("Left padding must not be negative: -4",
                        () -> builder.padding(5, 5, 5, -4)));
        assertPadding(List.of(builder.build()), 1, 3, 4, 2);
    }

    @Test
    void shouldReportFirstNegativeSideClockwiseFromTopWhenSeveralAreNegative() {
        Panel.Builder builder = Panel.panelBuilder("panel").size(10, 10);

        Assertions.assertAll(
                () -> assertIllegalArgument("Top padding must not be negative: -1",
                        () -> builder.padding(-1, -2, -3, -4)),
                () -> assertIllegalArgument("Right padding must not be negative: -2",
                        () -> builder.padding(0, -2, -3, -4)),
                () -> assertIllegalArgument("Bottom padding must not be negative: -3",
                        () -> builder.padding(0, 0, -3, -4)));
    }

    @Test
    void shouldApplyPaddingSettersInCallOrderWhenCombined() {
        List<Panel> sideAfterAll = buildEachType(builder -> builder
                .padding(5)
                .paddingLeft(2));
        List<Panel> allAfterSides = buildEachType(builder -> builder
                .paddingTop(1)
                .paddingBottom(2)
                .paddingLeft(3)
                .paddingRight(4)
                .padding(6));

        Assertions.assertAll(
                () -> assertPadding(sideAfterAll, 5, 5, 2, 5),
                () -> assertPadding(allAfterSides, 6, 6, 6, 6));
    }

    @Test
    void shouldRejectNegativePaddingWhenSet() {
        Panel.Builder builder = Panel.panelBuilder("panel")
                .size(10, 10)
                .paddingTop(1)
                .paddingBottom(2)
                .paddingLeft(3)
                .paddingRight(4);

        Assertions.assertAll(
                () -> assertIllegalArgument("Padding must not be negative: -1", () -> builder.padding(-1)),
                () -> assertIllegalArgument("Top padding must not be negative: -1", () -> builder.paddingTop(-1)),
                () -> assertIllegalArgument("Bottom padding must not be negative: -1",
                        () -> builder.paddingBottom(-1)),
                () -> assertIllegalArgument("Left padding must not be negative: -1", () -> builder.paddingLeft(-1)),
                () -> assertIllegalArgument("Right padding must not be negative: -1",
                        () -> builder.paddingRight(-1)),
                () -> assertIllegalArgument("Padding must not be negative: -1",
                        () -> Button.buttonBuilder("button").padding(-1)),
                () -> assertIllegalArgument("Padding must not be negative: -1",
                        () -> Popup.popupBuilder("popup").padding(-1)),
                () -> assertIllegalArgument("Padding must not be negative: -1",
                        () -> ModalPopup.popupBuilder("modal").padding(-1)));
        assertPadding(List.of(builder.build()), 1, 2, 3, 4);
    }

    @Test
    void shouldAcceptZeroPaddingWhenSet() {
        List<Panel> sidesZeroed = buildEachType(builder -> builder
                .padding(5)
                .paddingTop(0)
                .paddingBottom(0)
                .paddingLeft(0)
                .paddingRight(0));
        List<Panel> allZeroed = buildEachType(builder -> builder
                .padding(5)
                .padding(0));

        Assertions.assertAll(
                () -> assertPadding(sidesZeroed, 0, 0, 0, 0),
                () -> assertPadding(allZeroed, 0, 0, 0, 0));
    }

    @Test
    void shouldHaveNoBackgroundWhenBackgroundColorIsNull() {
        AtomicReference<Color> color = new AtomicReference<>();
        Panel constantNull = Panel.panelBuilder("constant")
                .size(10, 10)
                .backgroundColor((Color) null)
                .build();
        Panel dynamic = Panel.panelBuilder("dynamic")
                .size(10, 10)
                .backgroundColor(color::get)
                .build();

        Assertions.assertNull(constantNull.getBackground());
        Assertions.assertNull(dynamic.getBackground());
        color.set(Color.BLUE);
        if (!(dynamic.getBackground() instanceof Background.Color background)) {
            Assertions.fail("backgroundColor() did not produce a Background.Color once the colour was set");
            return;
        }
        Assertions.assertSame(Color.BLUE, background.getColor());
    }

    @Test
    void shouldRejectNullRequiredArgumentsAtSetter() {
        Panel.Builder builder = Panel.panelBuilder("panel");
        IntSupplier zero = () -> 0;
        IntBinaryOperator origin = (_, _) -> 0;
        ImageMode mode = ImageMode.fit();

        Assertions.assertAll(
                () -> assertNullPointer("x", () -> builder.position(null, zero)),
                () -> assertNullPointer("y", () -> builder.position(zero, null)),
                () -> assertNullPointer("x", () -> builder.position(null, origin)),
                () -> assertNullPointer("y", () -> builder.position(origin, null)),
                () -> assertNullPointer("width", () -> builder.size(null, zero)),
                () -> assertNullPointer("height", () -> builder.size(zero, null)),
                () -> assertNullPointer("width", () -> builder.size(null, origin)),
                () -> assertNullPointer("height", () -> builder.size(origin, null)),
                () -> assertNullPointer("component", () -> builder.addContent((Component) null)),
                () -> assertNullPointer("component", () -> builder.addContent((Supplier<Component>) null)),
                () -> assertNullPointer("component", () -> builder.addContent((IntBiFunction<Component>) null)),
                () -> assertNullPointer("image", () -> builder.backgroundImage(null, mode)),
                () -> assertNullPointer("imageMode", () -> builder.backgroundImage("bg.png", null)),
                () -> assertNullPointer("open", () -> builder.open(null)),
                () -> assertNullPointer("layout", () -> builder.layout(null)),
                () -> assertNullPointer("style", () -> builder.addStyle(null)),
                () -> assertNullPointer("hoverAction", () -> builder.hoverAction(null)));
    }

    @Test
    void shouldRunHoverActionWithGivenStateForEachPanelType() {
        List<Boolean> states = new ArrayList<>();
        List<Panel> panels = buildEachType(builder -> builder.hoverAction(states::add));

        for (Panel panel : panels) {
            panel.hover(true);
            panel.hover(false);
        }

        Assertions.assertEquals(List.of(true, false, true, false, true, false, true, false), states);
    }

    @Test
    void shouldDoNothingWhenHoveredWithoutHoverAction() {
        Panel panel = Panel.panelBuilder("panel").size(10, 10).build();

        Assertions.assertDoesNotThrow(() -> {
            panel.hover(true);
            panel.hover(false);
        });
    }

    @Test
    void shouldKeepScrollDirectionWhenSetOnAnyPanelType() {
        List<Executable> checks = new ArrayList<>();
        for (ScrollDirection scrollDirection : ScrollDirection.values()) {
            for (Panel panel : buildEachType(builder -> builder.scrollDirection(scrollDirection))) {
                checks.add(() -> Assertions.assertEquals(scrollDirection, panel.getScrollDirection(),
                        panel.getId()));
            }
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldRejectNullScrollDirection() {
        assertNullPointer("scrollDirection", () -> Panel.panelBuilder("panel").scrollDirection(null));
    }

    @Test
    void shouldKeepMouseWheelSettingWhenSetOnAnyPanelType() {
        List<Executable> checks = new ArrayList<>();
        for (Panel panel : buildEachType(builder -> builder.grabsMouseWheel(false))) {
            checks.add(() -> Assertions.assertFalse(panel.isGrabsMouseWheel(), panel.getId()));
        }
        for (Panel panel : buildEachType(builder -> builder.grabsMouseWheel(false).grabsMouseWheel(true))) {
            checks.add(() -> Assertions.assertTrue(panel.isGrabsMouseWheel(), panel.getId()));
        }
        Assertions.assertAll(checks);
    }

    @Test
    @SuppressWarnings("removal")
    void shouldSetMouseWheelSettingWhenDeprecatedScrollableUsed() {
        Panel disabled = Panel.panelBuilder("disabled").size(10, 10).scrollable(false).build();
        Panel enabled = Panel.panelBuilder("enabled").size(10, 10).grabsMouseWheel(false).scrollable(true).build();

        Assertions.assertAll(
                () -> Assertions.assertFalse(disabled.isGrabsMouseWheel()),
                () -> Assertions.assertFalse(disabled.isScrollable()),
                () -> Assertions.assertTrue(enabled.isGrabsMouseWheel()),
                () -> Assertions.assertTrue(enabled.isScrollable()));
    }

    @Test
    void shouldKeepScrollSpeedWhenSetOnAnyPanelType() {
        List<Executable> checks = new ArrayList<>();
        for (Panel panel : buildEachType(builder -> builder.scrollSpeed(2.5f))) {
            checks.add(() -> Assertions.assertEquals(2.5f, panel.getScrollSpeed(), 1e-6f, panel.getId()));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldRejectScrollSpeedWhenNotFiniteOrNotPositive() {
        List<Executable> checks = new ArrayList<>();
        for (float scrollSpeed : new float[] {0f, -1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            checks.add(() -> {
                IllegalArgumentException exception = Assertions.assertThrows(IllegalArgumentException.class,
                        () -> Panel.panelBuilder("panel").scrollSpeed(scrollSpeed));
                Assertions.assertEquals("Scroll speed must be finite and greater than 0: " + scrollSpeed,
                        exception.getMessage());
            });
            Panel supplied = Panel.panelBuilder("panel").size(10, 10).scrollSpeed(() -> scrollSpeed).build();
            checks.add(() -> Assertions.assertThrows(IllegalArgumentException.class, supplied::getScrollSpeed));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldEvaluateScrollSpeedOnEachCallWhenSupplied() {
        AtomicReference<Float> scrollSpeed = new AtomicReference<>(0.5f);
        Panel panel = Panel.panelBuilder("panel").size(10, 10).scrollSpeed(scrollSpeed::get).build();

        float before = panel.getScrollSpeed();
        scrollSpeed.set(3f);
        float after = panel.getScrollSpeed();

        Assertions.assertEquals(0.5f, before, 1e-6f);
        Assertions.assertEquals(3f, after, 1e-6f);
    }

    @Test
    void shouldRejectNullScrollSpeedSupplier() {
        assertNullPointer("scrollSpeed", () -> Panel.panelBuilder("panel").scrollSpeed((Supplier<Float>) null));
    }

    @Test
    void shouldDefaultToFullOpacityAndKeepASetValueOnEveryPanelType() {
        List<Executable> checks = new ArrayList<>();
        for (Panel panel : buildEachType(UnaryOperator.identity())) {
            checks.add(() -> Assertions.assertEquals(1f, panel.getOpacity(), 1e-6f, panel.getId()));
        }
        for (Panel panel : buildEachType(builder -> builder.opacity(0.25f))) {
            checks.add(() -> Assertions.assertEquals(0.25f, panel.getOpacity(), 1e-6f, panel.getId()));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldAcceptOnlyOpacitiesFromZeroToOne() {
        List<Executable> checks = new ArrayList<>();
        for (float opacity : new float[] {0f, 1f}) {
            Panel constant = Panel.panelBuilder("panel").size(10, 10).opacity(opacity).build();
            Panel supplied = Panel.panelBuilder("panel").size(10, 10).opacity(() -> opacity).build();
            checks.add(() -> Assertions.assertEquals(opacity, constant.getOpacity(), 1e-6f));
            checks.add(() -> Assertions.assertEquals(opacity, supplied.getOpacity(), 1e-6f));
        }
        for (float opacity : new float[] {-0.1f, 1.1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY}) {
            String message = "Opacity " + opacity + " is not in the range 0.0 to 1.0";
            Panel supplied = Panel.panelBuilder("panel").size(10, 10).opacity(() -> opacity).build();
            checks.add(() -> assertIllegalArgument(message, () -> Panel.panelBuilder("panel").opacity(opacity)));
            checks.add(() -> assertIllegalArgument(message, supplied::getOpacity));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldEvaluateOpacitySupplierOnEachCallAndRejectANullOne() {
        AtomicReference<Float> opacity = new AtomicReference<>(0.5f);
        Panel panel = Panel.panelBuilder("panel").size(10, 10).opacity(opacity::get).build();

        float before = panel.getOpacity();
        opacity.set(0.75f);
        float after = panel.getOpacity();

        Assertions.assertAll(
                () -> Assertions.assertEquals(0.5f, before, 1e-6f),
                () -> Assertions.assertEquals(0.75f, after, 1e-6f),
                () -> assertNullPointer("opacity",
                        () -> Panel.panelBuilder("panel").opacity((Supplier<Float>) null)));
    }

    @Test
    void shouldReportZeroPositionAndNoRequestWhenBuilt() {
        List<Executable> checks = new ArrayList<>();
        for (Panel panel : buildEachType(UnaryOperator.identity())) {
            checks.add(() -> Assertions.assertEquals(0f, panel.getVerticalScrollPosition(), 1e-6f, panel.getId()));
            checks.add(() -> Assertions.assertFalse(panel.requestsVerticalScrollPosition(), panel.getId()));
            checks.add(() -> Assertions.assertEquals(0L, panel.getVerticalScrollPositionRequestTime(),
                    panel.getId()));
            checks.add(() -> Assertions.assertEquals(0f, panel.getHorizontalScrollPosition(), 1e-6f, panel.getId()));
            checks.add(() -> Assertions.assertFalse(panel.requestsHorizontalScrollPosition(), panel.getId()));
            checks.add(() -> Assertions.assertEquals(0L, panel.getHorizontalScrollPositionRequestTime(),
                    panel.getId()));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldKeepRequestStateWhenAnyPanelTypeRejectsScrollPosition() {
        List<Executable> checks = new ArrayList<>();
        for (Panel panel : buildEachType(UnaryOperator.identity())) {
            addScrollPositionRejectionChecks(checks, panel::setVerticalScrollPosition);
            addScrollPositionRejectionChecks(checks, panel::setHorizontalScrollPosition);
            checks.add(() -> Assertions.assertFalse(panel.requestsVerticalScrollPosition(), panel.getId()));
            checks.add(() -> Assertions.assertEquals(0L, panel.getVerticalScrollPositionRequestTime(),
                    panel.getId()));
            checks.add(() -> Assertions.assertFalse(panel.requestsHorizontalScrollPosition(), panel.getId()));
            checks.add(() -> Assertions.assertEquals(0L, panel.getHorizontalScrollPositionRequestTime(),
                    panel.getId()));
        }
        for (Panel panel : buildEachType(UnaryOperator.identity())) {
            panel.setVerticalScrollPosition(0.25f);
            panel.setHorizontalScrollPosition(0.75f);
            long verticalStamp = panel.getVerticalScrollPositionRequestTime();
            long horizontalStamp = panel.getHorizontalScrollPositionRequestTime();
            addScrollPositionRejectionChecks(checks, panel::setVerticalScrollPosition);
            addScrollPositionRejectionChecks(checks, panel::setHorizontalScrollPosition);
            checks.add(() -> Assertions.assertTrue(panel.requestsVerticalScrollPosition(), panel.getId()));
            checks.add(() -> Assertions.assertEquals(0.25f, panel.getRequestedVerticalScrollPosition(), 1e-6f,
                    panel.getId()));
            checks.add(() -> Assertions.assertEquals(verticalStamp, panel.getVerticalScrollPositionRequestTime(),
                    panel.getId()));
            checks.add(() -> Assertions.assertTrue(panel.requestsHorizontalScrollPosition(), panel.getId()));
            checks.add(() -> Assertions.assertEquals(0.75f, panel.getRequestedHorizontalScrollPosition(), 1e-6f,
                    panel.getId()));
            checks.add(() -> Assertions.assertEquals(horizontalStamp,
                    panel.getHorizontalScrollPositionRequestTime(), panel.getId()));
        }
        Assertions.assertAll(checks);
    }

    @Test
    void shouldAcceptBothEndsWhenScrollPositionSet() {
        Panel start = Panel.panelBuilder("start").size(10, 10).build();
        Panel end = Panel.panelBuilder("end").size(10, 10).build();

        start.setVerticalScrollPosition(0f);
        start.setHorizontalScrollPosition(0f);
        end.setVerticalScrollPosition(1f);
        end.setHorizontalScrollPosition(1f);

        Assertions.assertAll(
                () -> Assertions.assertTrue(start.requestsVerticalScrollPosition()),
                () -> Assertions.assertEquals(0f, start.getRequestedVerticalScrollPosition(), 1e-6f),
                () -> Assertions.assertTrue(start.requestsHorizontalScrollPosition()),
                () -> Assertions.assertEquals(0f, start.getRequestedHorizontalScrollPosition(), 1e-6f),
                () -> Assertions.assertTrue(end.requestsVerticalScrollPosition()),
                () -> Assertions.assertEquals(1f, end.getRequestedVerticalScrollPosition(), 1e-6f),
                () -> Assertions.assertTrue(end.requestsHorizontalScrollPosition()),
                () -> Assertions.assertEquals(1f, end.getRequestedHorizontalScrollPosition(), 1e-6f));
    }

    @Test
    void shouldKeepDirectionsApartWhenOnlyOneRequestedOrReported() {
        Panel vertical = Panel.panelBuilder("vertical").size(10, 10).build();
        Panel horizontal = Panel.panelBuilder("horizontal").size(10, 10).build();

        vertical.setVerticalScrollPosition(0.5f);
        vertical.reportVerticalScrollPosition(0.25f);
        horizontal.setHorizontalScrollPosition(0.5f);
        horizontal.reportHorizontalScrollPosition(0.25f);

        Assertions.assertAll(
                () -> Assertions.assertFalse(vertical.requestsHorizontalScrollPosition()),
                () -> Assertions.assertEquals(0f, vertical.getHorizontalScrollPosition(), 1e-6f),
                () -> Assertions.assertFalse(horizontal.requestsVerticalScrollPosition()),
                () -> Assertions.assertEquals(0f, horizontal.getVerticalScrollPosition(), 1e-6f));
    }

    @Test
    void shouldReflectAndValidateReportedPositionWhenReported() {
        Panel panel = Panel.panelBuilder("panel").size(10, 10).build();

        panel.reportVerticalScrollPosition(0.25f);
        panel.reportHorizontalScrollPosition(0.75f);

        Assertions.assertEquals(0.25f, panel.getVerticalScrollPosition(), 1e-6f);
        Assertions.assertEquals(0.75f, panel.getHorizontalScrollPosition(), 1e-6f);
        List<Executable> checks = new ArrayList<>();
        addScrollPositionRejectionChecks(checks, panel::reportVerticalScrollPosition);
        addScrollPositionRejectionChecks(checks, panel::reportHorizontalScrollPosition);
        Assertions.assertAll(checks);
        Assertions.assertEquals(0.25f, panel.getVerticalScrollPosition(), 1e-6f);
        Assertions.assertEquals(0.75f, panel.getHorizontalScrollPosition(), 1e-6f);
    }

    @Test
    void shouldClearOnlyFlagWhenScrollPositionRequestCleared() {
        Panel panel = Panel.panelBuilder("panel").size(10, 10).build();
        panel.setVerticalScrollPosition(0.5f);
        panel.setHorizontalScrollPosition(0.75f);
        long verticalStamp = panel.getVerticalScrollPositionRequestTime();
        long horizontalStamp = panel.getHorizontalScrollPositionRequestTime();

        panel.clearVerticalScrollPositionRequest();
        boolean horizontalPendingAfterVerticalCleared = panel.requestsHorizontalScrollPosition();
        panel.clearHorizontalScrollPositionRequest();

        Assertions.assertAll(
                () -> Assertions.assertTrue(horizontalPendingAfterVerticalCleared),
                () -> Assertions.assertFalse(panel.requestsVerticalScrollPosition()),
                () -> Assertions.assertEquals(0.5f, panel.getRequestedVerticalScrollPosition(), 1e-6f),
                () -> Assertions.assertEquals(verticalStamp, panel.getVerticalScrollPositionRequestTime()),
                () -> Assertions.assertFalse(panel.requestsHorizontalScrollPosition()),
                () -> Assertions.assertEquals(0.75f, panel.getRequestedHorizontalScrollPosition(), 1e-6f),
                () -> Assertions.assertEquals(horizontalStamp, panel.getHorizontalScrollPositionRequestTime()));
    }

    @Test
    @SuppressWarnings("removal")
    void shouldActOnVerticalDirectionWhenDeprecatedScrollPositionMethodsUsed() {
        Panel panel = Panel.panelBuilder("panel").size(10, 10).build();

        panel.setScrollPosition(0.5f);
        panel.reportScrollPosition(0.25f);
        boolean pending = panel.requestsScrollPosition();
        boolean verticalPending = panel.requestsVerticalScrollPosition();
        panel.clearScrollPositionRequest();

        Assertions.assertAll(
                () -> Assertions.assertTrue(pending),
                () -> Assertions.assertTrue(verticalPending),
                () -> Assertions.assertFalse(panel.requestsVerticalScrollPosition()),
                () -> Assertions.assertFalse(panel.requestsHorizontalScrollPosition()),
                () -> Assertions.assertEquals(0.5f, panel.getRequestedScrollPosition(), 1e-6f),
                () -> Assertions.assertEquals(0.5f, panel.getRequestedVerticalScrollPosition(), 1e-6f),
                () -> Assertions.assertEquals(panel.getVerticalScrollPositionRequestTime(),
                        panel.getScrollPositionRequestTime()),
                () -> Assertions.assertEquals(0.25f, panel.getScrollPosition(), 1e-6f),
                () -> Assertions.assertEquals(0.25f, panel.getVerticalScrollPosition(), 1e-6f),
                () -> Assertions.assertEquals(0f, panel.getHorizontalScrollPosition(), 1e-6f),
                () -> assertIllegalArgument("Scroll position 1.1 is not in the range 0.0 to 1.0",
                        () -> panel.setScrollPosition(1.1f)),
                () -> assertIllegalArgument("Scroll position -0.1 is not in the range 0.0 to 1.0",
                        () -> panel.reportScrollPosition(-0.1f)));
    }

    private static List<Panel> buildEachType(UnaryOperator<Panel.BaseBuilder<?, ?>> configure) {
        return List.of(
                configure.apply(Panel.panelBuilder("panel").size(10, 10)).build(),
                configure.apply(Button.buttonBuilder("button").size(10, 10)).build(),
                configure.apply(Popup.popupBuilder("popup").size(10, 10)).build(),
                configure.apply(ModalPopup.popupBuilder("modal").size(10, 10)).build());
    }

    private static void assertPadding(List<Panel> panels, int top, int bottom, int left, int right) {
        List<Executable> checks = new ArrayList<>();
        for (Panel panel : panels) {
            checks.add(() -> Assertions.assertEquals(top, panel.getPaddingTop(), panel.getId() + " top"));
            checks.add(() -> Assertions.assertEquals(bottom, panel.getPaddingBottom(), panel.getId() + " bottom"));
            checks.add(() -> Assertions.assertEquals(left, panel.getPaddingLeft(), panel.getId() + " left"));
            checks.add(() -> Assertions.assertEquals(right, panel.getPaddingRight(), panel.getId() + " right"));
        }
        Assertions.assertAll(checks);
    }

    private static void addScrollPositionRejectionChecks(List<Executable> checks, FloatConsumer positionMethod) {
        checks.add(() -> assertIllegalArgument("Scroll position NaN is not in the range 0.0 to 1.0",
                () -> positionMethod.accept(Float.NaN)));
        checks.add(() -> assertIllegalArgument("Scroll position -0.1 is not in the range 0.0 to 1.0",
                () -> positionMethod.accept(-0.1f)));
        checks.add(() -> assertIllegalArgument("Scroll position 1.1 is not in the range 0.0 to 1.0",
                () -> positionMethod.accept(1.1f)));
    }

    private static void assertIllegalArgument(String expectedMessage, Executable executable) {
        Assertions.assertEquals(expectedMessage,
                Assertions.assertThrows(IllegalArgumentException.class, executable).getMessage());
    }

    private static void assertNullPointer(String expectedMessage, Executable executable) {
        Assertions.assertEquals(expectedMessage,
                Assertions.assertThrows(NullPointerException.class, executable).getMessage());
    }

    @FunctionalInterface
    private interface FloatConsumer {
        void accept(float position);
    }
}
