package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Button;
import com.ivan1pl.lorisui.api.component.Panel;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

class PanelInputTrackerTest {
    private static final int ID_A = 101;
    private static final int ID_B = 202;
    private static final int ID_C = 303;

    @Test
    void shouldClickButtonWhenPressedAndReleasedOverIt() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = button("a", clicks);

        tracker.update(a, ID_A, 1, true, true, true, false, false, false);
        tracker.update(a, ID_A, 2, true, false, true, false, false, false);
        tracker.update(a, ID_A, 3, true, false, false, true, false, false);

        Assertions.assertEquals(1, clicks.get());
    }

    @Test
    void shouldNotClickButtonReleasedOverWhenPressWasOnAnotherButton() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicksA = new AtomicInteger();
        AtomicInteger clicksB = new AtomicInteger();
        Button a = button("a", clicksA);
        Button b = button("b", clicksB);

        tracker.update(a, ID_A, 1, true, true, true, false, false, false);
        tracker.update(b, ID_B, 1, false, true, true, false, false, false);
        tracker.update(a, ID_A, 2, false, false, true, false, false, false);
        tracker.update(b, ID_B, 2, true, false, true, false, false, false);
        tracker.update(a, ID_A, 3, false, false, false, true, false, false);
        tracker.update(b, ID_B, 3, true, false, false, true, false, false);

        Assertions.assertEquals(0, clicksA.get());
        Assertions.assertEquals(0, clicksB.get());
    }

    @Test
    void shouldNotClickButtonWhenPressStartedOutsideAnyButton() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = button("a", clicks);

        tracker.update(a, ID_A, 1, false, true, true, false, false, false);
        tracker.update(a, ID_A, 2, true, false, true, false, false, false);
        tracker.update(a, ID_A, 3, true, false, false, true, false, false);

        Assertions.assertEquals(0, clicks.get());
    }

    @Test
    void shouldNotShowActiveStateWhenDraggedOntoButtonPressedElsewhere() {
        PanelInputTracker tracker = new PanelInputTracker();
        Button a = button("a", new AtomicInteger());

        tracker.update(a, ID_A, 1, false, true, true, false, false, false);

        Assertions.assertFalse(tracker.update(a, ID_A, 2, true, false, true, false, false, false));
    }

    @Test
    void shouldClickOnlyInnermostOfNestedButtons() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger outerClicks = new AtomicInteger();
        AtomicInteger innerClicks = new AtomicInteger();
        Button outer = button("outer", outerClicks);
        Button inner = button("inner", innerClicks);

        tracker.update(outer, ID_A, 1, true, true, true, false, false, false);
        tracker.update(inner, ID_B, 1, true, true, true, false, false, false);
        tracker.update(outer, ID_A, 2, true, false, false, true, false, false);
        tracker.update(inner, ID_B, 2, true, false, false, true, false, false);

        Assertions.assertEquals(0, outerClicks.get());
        Assertions.assertEquals(1, innerClicks.get());
    }

    @Test
    void shouldStartHoverOnceWhileButtonStaysHovered() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Button a = hoverButton("a", hovers, new AtomicInteger(), true);

        tracker.update(a, ID_A, 1, true, false, false, false, false, false);
        tracker.update(a, ID_A, 2, true, false, false, false, false, false);
        tracker.update(a, ID_A, 3, true, false, false, false, false, false);

        Assertions.assertEquals(List.of(true), hovers);
    }

    @Test
    void shouldEndHoverWhenPointerLeavesAndStartItAgainWhenItReturns() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Button a = hoverButton("a", hovers, new AtomicInteger(), true);

        tracker.update(a, ID_A, 1, true, false, false, false, false, false);
        tracker.update(a, ID_A, 2, false, false, false, false, false, false);
        tracker.update(a, ID_A, 3, false, false, false, false, false, false);
        tracker.update(a, ID_A, 4, true, false, false, false, false, false);

        Assertions.assertEquals(List.of(true, false, true), hovers);
    }

    @Test
    void shouldEndHoverOfButtonNotDrawnInEndedFrameAndOfAllButtonsAfterFrameGap() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Button a = hoverButton("a", hovers, new AtomicInteger(), true);
        Button b = button("b", new AtomicInteger());

        tracker.update(a, ID_A, 1, true, false, false, false, false, false);
        tracker.update(b, ID_B, 2, false, false, false, false, false, false);
        List<Boolean> inFrameWithoutA = List.copyOf(hovers);
        tracker.update(b, ID_B, 3, false, false, false, false, false, false);
        List<Boolean> afterFrameWithoutA = List.copyOf(hovers);
        tracker.update(a, ID_A, 4, true, false, false, false, false, false);
        tracker.update(a, ID_A, 6, true, false, false, false, false, false);

        Assertions.assertEquals(List.of(true), inFrameWithoutA);
        Assertions.assertEquals(List.of(true, false), afterFrameWithoutA);
        Assertions.assertEquals(List.of(true, false, true, false, true), hovers);
    }

    @Test
    void shouldKeepHoverWhilePressIsHeldAndEndItOnReleaseOffButton() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        AtomicInteger clicks = new AtomicInteger();
        Button a = hoverButton("a", hovers, clicks, true);

        tracker.update(a, ID_A, 1, true, true, true, false, false, false);
        tracker.update(a, ID_A, 2, false, false, true, false, false, false);
        tracker.update(a, ID_A, 3, true, false, true, false, false, false);
        tracker.update(a, ID_A, 4, false, false, true, false, false, false);
        List<Boolean> whileHeld = List.copyOf(hovers);
        tracker.update(a, ID_A, 5, false, false, false, true, false, false);

        Assertions.assertEquals(List.of(true), whileHeld);
        Assertions.assertEquals(List.of(true, false), hovers);
        Assertions.assertEquals(0, clicks.get());
    }

    @Test
    void shouldRunHoverActionOfDisabledButton() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Button a = hoverButton("a", hovers, new AtomicInteger(), false);

        tracker.update(a, ID_A, 1, true, false, false, false, false, false);
        tracker.update(a, ID_A, 2, false, false, false, false, false, false);

        Assertions.assertEquals(List.of(true, false), hovers);
    }

    @Test
    void shouldClickWhenDraggedOffAndBackOntoPressedButton() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = hoverButton("a", new ArrayList<>(), clicks, true);

        boolean activeOnPress = tracker.update(a, ID_A, 1, true, true, true, false, false, false);
        boolean activeWhileOff = tracker.update(a, ID_A, 2, false, false, true, false, false, false);
        boolean activeWhenBack = tracker.update(a, ID_A, 3, true, false, true, false, false, false);
        boolean activeOnRelease = tracker.update(a, ID_A, 4, true, false, false, true, false, false);

        Assertions.assertTrue(activeOnPress);
        Assertions.assertFalse(activeWhileOff);
        Assertions.assertTrue(activeWhenBack);
        Assertions.assertFalse(activeOnRelease);
        Assertions.assertEquals(1, clicks.get());
    }

    @Test
    void shouldNotClickWhenPressWasRecordedBeforeSkippedFrame() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = hoverButton("a", new ArrayList<>(), clicks, true);

        tracker.update(a, ID_A, 1, true, true, true, false, false, false);
        tracker.update(a, ID_A, 3, true, false, true, false, false, false);
        tracker.update(a, ID_A, 4, true, false, false, true, false, false);

        Assertions.assertEquals(0, clicks.get());
    }

    @Test
    void shouldClickOnlyOnceWhenTwoButtonsShareId() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger firstClicks = new AtomicInteger();
        AtomicInteger secondClicks = new AtomicInteger();
        Button first = button("first", firstClicks);
        Button second = button("second", secondClicks);

        tracker.update(first, ID_A, 1, true, true, true, false, false, false);
        tracker.update(second, ID_A, 1, true, true, true, false, false, false);
        tracker.update(first, ID_A, 2, true, false, false, true, false, false);
        tracker.update(second, ID_A, 2, true, false, false, true, false, false);

        Assertions.assertEquals(1, firstClicks.get() + secondClicks.get());
    }

    @Test
    void shouldSkipClickAndForgetPressWhenHoverActionThrows() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        IllegalStateException failure = new IllegalStateException("hover failed");
        Button a = Button.buttonBuilder("a")
                .size(10, 10)
                .action(clicks::incrementAndGet)
                .hoverAction(hovered -> {
                    if (hovered) {
                        throw failure;
                    }
                })
                .build();

        IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                () -> tracker.update(a, ID_A, 1, true, true, false, true, false, false));
        tracker.update(a, ID_A, 2, true, false, false, true, false, false);

        Assertions.assertSame(failure, thrown);
        Assertions.assertEquals(0, clicks.get());
    }

    @Test
    void shouldKeepHoverAndPressAcrossFrameCounterWrap() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        AtomicInteger clicks = new AtomicInteger();
        Button a = hoverButton("a", hovers, clicks, true);

        tracker.update(a, ID_A, Integer.MAX_VALUE, true, true, true, false, false, false);
        tracker.update(a, ID_A, Integer.MIN_VALUE, true, false, false, true, false, false);

        Assertions.assertEquals(List.of(true), hovers);
        Assertions.assertEquals(1, clicks.get());
    }

    @Test
    void shouldTrackHoverSeparatelyForNestedButtons() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> outerHovers = new ArrayList<>();
        List<Boolean> innerHovers = new ArrayList<>();
        Button outer = hoverButton("outer", outerHovers, new AtomicInteger(), true);
        Button inner = hoverButton("inner", innerHovers, new AtomicInteger(), true);

        tracker.update(outer, ID_A, 1, true, false, false, false, false, false);
        tracker.update(inner, ID_B, 1, true, false, false, false, false, false);
        tracker.update(outer, ID_A, 2, true, false, false, false, false, false);
        tracker.update(inner, ID_B, 2, false, false, false, false, false, false);
        tracker.update(outer, ID_A, 3, true, false, false, false, false, false);
        tracker.update(inner, ID_B, 3, true, false, false, false, false, false);

        Assertions.assertEquals(List.of(true), outerHovers);
        Assertions.assertEquals(List.of(true, false, true), innerHovers);
    }

    @Test
    void shouldHoverButtonWhileItIsKeyboardFocused() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Button a = hoverButton("a", hovers, new AtomicInteger(), true);

        tracker.update(a, ID_A, 1, false, false, false, false, true, false);
        tracker.update(a, ID_A, 2, false, false, false, false, true, false);
        List<Boolean> whileFocused = List.copyOf(hovers);
        tracker.update(a, ID_A, 3, false, false, false, false, false, false);

        Assertions.assertEquals(List.of(true), whileFocused);
        Assertions.assertEquals(List.of(true, false), hovers);
    }

    @Test
    void shouldKeepOneHoverWhilePointerOrKeyboardFocusHoldsIt() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Button a = hoverButton("a", hovers, new AtomicInteger(), true);

        tracker.update(a, ID_A, 1, true, false, false, false, true, false);
        tracker.update(a, ID_A, 2, false, false, false, false, true, false);
        tracker.update(a, ID_A, 3, true, false, false, false, false, false);
        tracker.update(a, ID_A, 4, false, false, false, false, false, false);

        Assertions.assertEquals(List.of(true, false), hovers);
    }

    @Test
    void shouldClickButtonWhenActivationKeyIsPressed() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = button("a", clicks);

        boolean active = tracker.update(a, ID_A, 1, false, false, false, false, false, true);

        Assertions.assertEquals(1, clicks.get());
        Assertions.assertFalse(active);
    }

    @Test
    void shouldClickOnceWhenMouseReleaseAndActivationKeyCoincide() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = button("a", clicks);

        tracker.update(a, ID_A, 1, true, true, true, false, false, false);
        tracker.update(a, ID_A, 2, true, false, false, true, false, true);

        Assertions.assertEquals(1, clicks.get());
    }

    @Test
    void shouldNotClickFromKeyboardWhileDisabled() {
        PanelInputTracker tracker = new PanelInputTracker();
        AtomicInteger clicks = new AtomicInteger();
        Button a = hoverButton("a", new ArrayList<>(), clicks, false);

        tracker.update(a, ID_A, 1, false, false, false, false, false, true);

        Assertions.assertEquals(0, clicks.get());
    }

    @Test
    void shouldStartAndEndHoverOfPanel() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> hovers = new ArrayList<>();
        Panel a = hoverPanel("a", hovers);

        tracker.update(a, ID_A, 1, true);
        tracker.update(a, ID_A, 2, true);
        tracker.update(a, ID_A, 3, false);
        tracker.update(a, ID_A, 4, true);

        Assertions.assertEquals(List.of(true, false, true), hovers);
    }

    @Test
    void shouldEndHoverOfPanelNoLongerDrawnBeforeAnyHoverStartsInNextFrame() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<String> events = new ArrayList<>();
        Panel a = Panel.panelBuilder("a").size(10, 10).hoverAction(hovered -> events.add("a " + hovered)).build();
        Panel b = Panel.panelBuilder("b").size(10, 10).hoverAction(hovered -> events.add("b " + hovered)).build();

        tracker.update(a, ID_A, 1, true);
        tracker.update(b, ID_B, 2, false);
        tracker.update(b, ID_B, 3, true);

        Assertions.assertEquals(List.of("a true", "a false", "b true"), events);
    }

    @Test
    void shouldEndHoverOnMostRecentlyDrawnInstanceOfPanel() {
        PanelInputTracker tracker = new PanelInputTracker();
        List<Boolean> firstHovers = new ArrayList<>();
        List<Boolean> secondHovers = new ArrayList<>();
        Panel first = hoverPanel("a", firstHovers);
        Panel second = hoverPanel("a", secondHovers);

        tracker.update(first, ID_A, 1, true);
        tracker.update(second, ID_A, 2, true);
        tracker.update(second, ID_A, 3, false);

        Assertions.assertEquals(List.of(true), firstHovers);
        Assertions.assertEquals(List.of(false), secondHovers);
    }

    @Test
    void shouldEndRemainingHoversInNextUpdateWhenEndingOneThrows() {
        PanelInputTracker tracker = new PanelInputTracker();
        IllegalStateException failure = new IllegalStateException("hover end failed");
        List<Boolean> hovers = new ArrayList<>();
        Panel throwing = Panel.panelBuilder("throwing")
                .size(10, 10)
                .hoverAction(hovered -> {
                    if (!hovered) {
                        throw failure;
                    }
                })
                .build();
        Panel other = hoverPanel("other", hovers);
        Panel c = hoverPanel("c", new ArrayList<>());

        tracker.update(throwing, ID_A, 1, true);
        tracker.update(other, ID_B, 1, true);
        tracker.update(c, ID_C, 2, false);
        IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class,
                () -> tracker.update(c, ID_C, 3, false));
        tracker.update(c, ID_C, 3, false);
        tracker.update(c, ID_C, 4, false);

        Assertions.assertSame(failure, thrown);
        Assertions.assertEquals(List.of(true, false), hovers);
    }

    private static Button button(String id, AtomicInteger clicks) {
        return Button.buttonBuilder(id)
                .size(10, 10)
                .action(clicks::incrementAndGet)
                .build();
    }

    private static Button hoverButton(String id, List<Boolean> hovers, AtomicInteger clicks, boolean enabled) {
        return Button.buttonBuilder(id)
                .size(10, 10)
                .enabled(enabled)
                .action(clicks::incrementAndGet)
                .hoverAction(hovers::add)
                .build();
    }

    private static Panel hoverPanel(String id, List<Boolean> hovers) {
        return Panel.panelBuilder(id)
                .size(10, 10)
                .hoverAction(hovers::add)
                .build();
    }
}
