package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Panel;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.concurrent.TimeUnit;

class PanelScrollTrackerTest {
    private static final int ID_A = 101;
    private static final int ID_B = 202;
    private static final int ID_C = 303;
    private static final float NO_TARGET = -1f;
    private static final float DELTA = 1e-6f;
    private static final long TIMEOUT_MILLIS = 5_000;

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldReportClampedRatioOrZeroWhenUpdated(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");

        tracker.update(panel, ID_A, 1, 25f, 100f);
        float inRange = position(axis, panel);
        tracker.update(panel, ID_A, 2, 150f, 100f);
        float aboveRange = position(axis, panel);
        tracker.update(panel, ID_A, 3, -5f, 100f);
        float belowRange = position(axis, panel);
        tracker.update(panel, ID_A, 4, 30f, 0f);
        float contentFits = position(axis, panel);

        Assertions.assertEquals(0.25f, inRange, DELTA);
        Assertions.assertEquals(1f, aboveRange, DELTA);
        Assertions.assertEquals(0f, belowRange, DELTA);
        Assertions.assertEquals(0f, contentFits, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldReturnNoTargetUntilThirdConsecutiveFrame(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 1f);

        float firstFrame = draw(tracker, panel, ID_A, 1, 0f, 0f);
        float secondFrame = draw(tracker, panel, ID_A, 2, 0f, 200f);
        float thirdFrame = tracker.scrollTarget(panel, ID_A, 3);

        Assertions.assertEquals(NO_TARGET, firstFrame, DELTA);
        Assertions.assertEquals(NO_TARGET, secondFrame, DELTA);
        Assertions.assertEquals(200f, thirdFrame, DELTA);
        Assertions.assertTrue(pending(axis, panel));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldKeepRangeKnownWhenSameIdDrawnTwiceInFrame(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 1f);
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        draw(tracker, panel, ID_A, 2, 0f, 200f);

        float firstDraw = draw(tracker, panel, ID_A, 3, 200f, 300f);
        float secondDraw = draw(tracker, panel, ID_A, 3, 0f, 50f);
        float reportedBySecondDraw = position(axis, panel);
        float nextFrame = tracker.scrollTarget(panel, ID_A, 4);

        Assertions.assertEquals(200f, firstDraw, DELTA);
        Assertions.assertEquals(NO_TARGET, secondDraw, DELTA);
        Assertions.assertEquals(0f, reportedBySecondDraw, DELTA);
        Assertions.assertEquals(300f, nextFrame, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldRestartWaitWhenFrameSkipped(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 1f);
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        draw(tracker, panel, ID_A, 2, 0f, 100f);

        float afterSkip = draw(tracker, panel, ID_A, 4, 0f, 100f);
        float secondAfterSkip = draw(tracker, panel, ID_A, 5, 0f, 150f);
        float thirdAfterSkip = tracker.scrollTarget(panel, ID_A, 6);

        Assertions.assertEquals(NO_TARGET, afterSkip, DELTA);
        Assertions.assertEquals(NO_TARGET, secondAfterSkip, DELTA);
        Assertions.assertEquals(150f, thirdAfterSkip, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldRestartWaitWhenFrameNumberDecreases(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        Panel other = panel("b");
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        draw(tracker, panel, ID_A, 2, 0f, 100f);
        draw(tracker, panel, ID_A, 3, 0f, 100f);
        draw(tracker, other, ID_B, 4, 0f, 100f);
        request(axis, panel, 1f);

        float firstNewFrame = draw(tracker, panel, ID_A, 3, 0f, 200f);
        float secondNewFrame = draw(tracker, panel, ID_A, 4, 0f, 300f);
        float thirdNewFrame = tracker.scrollTarget(panel, ID_A, 5);

        Assertions.assertEquals(NO_TARGET, firstNewFrame, DELTA);
        Assertions.assertEquals(NO_TARGET, secondNewFrame, DELTA);
        Assertions.assertEquals(300f, thirdNewFrame, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldApplyNothingStaleWhenScrollTargetHasNoUpdate(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        Panel sameId = panel("b");
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        draw(tracker, panel, ID_A, 2, 0f, 100f);
        request(axis, panel, 1f);

        float notOpened = tracker.scrollTarget(panel, ID_A, 3);
        float afterNotOpened = tracker.scrollTarget(panel, ID_A, 4);
        float withoutRequest = tracker.scrollTarget(sameId, ID_A, 4);
        tracker.update(sameId, ID_A, 4, 0f, 100f);
        float secondFrame = draw(tracker, panel, ID_A, 5, 100f, 100f);
        boolean pendingAfterSecondFrame = pending(axis, panel);
        float thirdFrame = tracker.scrollTarget(panel, ID_A, 6);

        Assertions.assertEquals(100f, notOpened, DELTA);
        Assertions.assertEquals(NO_TARGET, afterNotOpened, DELTA);
        Assertions.assertEquals(NO_TARGET, withoutRequest, DELTA);
        Assertions.assertEquals(NO_TARGET, secondFrame, DELTA);
        Assertions.assertTrue(pendingAfterSecondFrame);
        Assertions.assertEquals(100f, thirdFrame, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldRestartWaitWhenIdNotDrawnInFrame(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel hidden = panel("a");
        Panel shown = panel("b");
        draw(tracker, hidden, ID_A, 1, 0f, 100f);
        draw(tracker, shown, ID_B, 1, 0f, 100f);
        draw(tracker, hidden, ID_A, 2, 0f, 100f);
        draw(tracker, shown, ID_B, 2, 0f, 100f);
        request(axis, hidden, 1f);
        request(axis, shown, 1f);

        float shownTarget = draw(tracker, shown, ID_B, 3, 100f, 100f);
        float firstAfterHidden = draw(tracker, hidden, ID_A, 4, 0f, 100f);
        float secondAfterHidden = draw(tracker, hidden, ID_A, 5, 0f, 100f);
        boolean pendingAfterSecond = pending(axis, hidden);
        float thirdAfterHidden = tracker.scrollTarget(hidden, ID_A, 6);

        Assertions.assertEquals(100f, shownTarget, DELTA);
        Assertions.assertEquals(NO_TARGET, firstAfterHidden, DELTA);
        Assertions.assertEquals(NO_TARGET, secondAfterHidden, DELTA);
        Assertions.assertTrue(pendingAfterSecond);
        Assertions.assertEquals(100f, thirdAfterHidden, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldDiscardJudgmentWhenFrameChangesBeforeUpdate(PanelScrollTracker.Axis axis) {
        PanelScrollTracker newContext = new PanelScrollTracker(axis);
        Panel restarted = panel("a");
        draw(newContext, restarted, ID_A, 1, 0f, 100f);
        draw(newContext, restarted, ID_A, 2, 0f, 100f);
        request(axis, restarted, 1f);
        float restartedTarget = newContext.scrollTarget(restarted, ID_A, 3);
        newContext.update(restarted, ID_A, 1, 40f, 100f);

        PanelScrollTracker nextFrame = new PanelScrollTracker(axis);
        Panel advanced = panel("b");
        draw(nextFrame, advanced, ID_A, 1, 0f, 100f);
        draw(nextFrame, advanced, ID_A, 2, 0f, 100f);
        request(axis, advanced, 1f);
        float advancedTarget = nextFrame.scrollTarget(advanced, ID_A, 3);
        nextFrame.update(advanced, ID_A, 4, 40f, 100f);

        Assertions.assertEquals(100f, restartedTarget, DELTA);
        Assertions.assertTrue(pending(axis, restarted), "a lower frame is not taken for a drag");
        Assertions.assertEquals(100f, advancedTarget, DELTA);
        Assertions.assertTrue(pending(axis, advanced), "a later frame is not taken for a drag");
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldClearWhenOffsetWithinHalfPixelOfTarget(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 0.5f);
        draw(tracker, panel, ID_A, 1, 0f, 200f);
        draw(tracker, panel, ID_A, 2, 0f, 200f);

        float target = tracker.scrollTarget(panel, ID_A, 3);
        tracker.update(panel, ID_A, 3, 100.5f, 200f);

        Assertions.assertEquals(100f, target, DELTA);
        Assertions.assertFalse(pending(axis, panel));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldKeepPendingWhenOffsetOnePixelFromTarget(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 0.5f);
        draw(tracker, panel, ID_A, 1, 0f, 200f);
        draw(tracker, panel, ID_A, 2, 0f, 200f);

        float target = tracker.scrollTarget(panel, ID_A, 3);
        tracker.update(panel, ID_A, 3, 100f, 202f);

        Assertions.assertEquals(100f, target, DELTA);
        Assertions.assertTrue(pending(axis, panel));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldNotClearInFirstFrameRequestIsSeen(PanelScrollTracker.Axis axis) {
        PanelScrollTracker atOldBottom = new PanelScrollTracker(axis);
        Panel log = panel("log");
        draw(atOldBottom, log, ID_A, 1, 100f, 100f);
        draw(atOldBottom, log, ID_A, 2, 100f, 100f);
        request(axis, log, 1f);
        float oldBottomTarget = draw(atOldBottom, log, ID_A, 3, 100f, 100f);
        boolean pendingAtOldBottom = pending(axis, log);

        PanelScrollTracker overflowing = new PanelScrollTracker(axis);
        Panel growing = panel("growing");
        draw(overflowing, growing, ID_B, 1, 0f, 0f);
        draw(overflowing, growing, ID_B, 2, 0f, 0f);
        request(axis, growing, 1f);
        float fitsTarget = draw(overflowing, growing, ID_B, 3, 0f, 0f);
        boolean pendingWhileFits = pending(axis, growing);
        float startsToOverflowTarget = draw(overflowing, growing, ID_B, 4, 0f, 150f);
        boolean pendingWhenOverflowStarts = pending(axis, growing);
        float appliedTarget = draw(overflowing, growing, ID_B, 5, 150f, 150f);

        Assertions.assertEquals(100f, oldBottomTarget, DELTA);
        Assertions.assertTrue(pendingAtOldBottom);
        Assertions.assertEquals(NO_TARGET, fitsTarget, DELTA);
        Assertions.assertTrue(pendingWhileFits);
        Assertions.assertEquals(NO_TARGET, startsToOverflowTarget, DELTA);
        Assertions.assertTrue(pendingWhenOverflowStarts);
        Assertions.assertEquals(150f, appliedTarget, DELTA);
        Assertions.assertFalse(pending(axis, growing));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldClearWithoutTargetWhenContentFitsAtEitherEnd(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel top = panel("top");
        Panel middle = panel("middle");
        Panel bottom = panel("bottom");
        request(axis, top, 0f);
        request(axis, middle, 0.5f);
        request(axis, bottom, 1f);

        float topFirst = draw(tracker, top, ID_A, 1, 0f, 0f);
        float middleFirst = draw(tracker, middle, ID_C, 1, 0f, 0f);
        float bottomFirst = draw(tracker, bottom, ID_B, 1, 0f, 0f);
        boolean topPendingAfterFirst = pending(axis, top);
        boolean middlePendingAfterFirst = pending(axis, middle);
        boolean bottomPendingAfterFirst = pending(axis, bottom);
        float topSecond = draw(tracker, top, ID_A, 2, 0f, 0f);
        float middleSecond = draw(tracker, middle, ID_C, 2, 0f, 0f);
        float bottomSecond = draw(tracker, bottom, ID_B, 2, 0f, 0f);

        Assertions.assertEquals(NO_TARGET, topFirst, DELTA);
        Assertions.assertEquals(NO_TARGET, middleFirst, DELTA);
        Assertions.assertEquals(NO_TARGET, bottomFirst, DELTA);
        Assertions.assertTrue(topPendingAfterFirst);
        Assertions.assertTrue(middlePendingAfterFirst);
        Assertions.assertTrue(bottomPendingAfterFirst);
        Assertions.assertEquals(NO_TARGET, topSecond, DELTA);
        Assertions.assertEquals(NO_TARGET, middleSecond, DELTA);
        Assertions.assertEquals(NO_TARGET, bottomSecond, DELTA);
        Assertions.assertFalse(pending(axis, top));
        Assertions.assertFalse(pending(axis, middle));
        Assertions.assertFalse(pending(axis, bottom));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldApplyZeroTargetWhenTopRequested(PanelScrollTracker.Axis axis) {
        PanelScrollTracker reached = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        draw(reached, panel, ID_A, 1, 100f, 100f);
        draw(reached, panel, ID_A, 2, 100f, 100f);
        request(axis, panel, 0f);
        float firstTarget = draw(reached, panel, ID_A, 3, 0f, 100f);
        boolean pendingAfterFirst = pending(axis, panel);
        float secondTarget = draw(reached, panel, ID_A, 4, 0f, 100f);

        PanelScrollTracker dragged = new PanelScrollTracker(axis);
        Panel draggedPanel = panel("b");
        draw(dragged, draggedPanel, ID_B, 1, 100f, 100f);
        draw(dragged, draggedPanel, ID_B, 2, 100f, 100f);
        request(axis, draggedPanel, 0f);
        float draggedTarget = draw(dragged, draggedPanel, ID_B, 3, 40f, 100f);

        Assertions.assertEquals(0f, firstTarget, DELTA);
        Assertions.assertTrue(pendingAfterFirst);
        Assertions.assertEquals(0f, secondTarget, DELTA);
        Assertions.assertFalse(pending(axis, panel));
        Assertions.assertEquals(0f, draggedTarget, DELTA);
        Assertions.assertFalse(pending(axis, draggedPanel), "a drag away from a zero target clears");
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldNotClearInFirstFrameRenewedRequestIsSeen(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        draw(tracker, panel, ID_A, 1, 100f, 100f);
        draw(tracker, panel, ID_A, 2, 100f, 100f);
        request(axis, panel, 1f);
        draw(tracker, panel, ID_A, 3, 100f, 100f);
        boolean pendingAfterFirst = pending(axis, panel);

        renewRequest(axis, panel, 1f);
        float renewedTarget = draw(tracker, panel, ID_A, 4, 100f, 100f);
        boolean pendingAfterRenewal = pending(axis, panel);
        float nextTarget = draw(tracker, panel, ID_A, 5, 100f, 100f);

        Assertions.assertTrue(pendingAfterFirst);
        Assertions.assertEquals(100f, renewedTarget, DELTA);
        Assertions.assertTrue(pendingAfterRenewal, "the renewed request was not pending at the previous draw");
        Assertions.assertEquals(100f, nextTarget, DELTA);
        Assertions.assertFalse(pending(axis, panel));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldReapplyWithNewerRangeWhenContentGrows(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 1f);
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        draw(tracker, panel, ID_A, 2, 0f, 100f);

        float shortTarget = draw(tracker, panel, ID_A, 3, 100f, 130f);
        boolean pendingAfterShortTarget = pending(axis, panel);
        float newerTarget = draw(tracker, panel, ID_A, 4, 130f, 130f);

        Assertions.assertEquals(100f, shortTarget, DELTA);
        Assertions.assertTrue(pendingAfterShortTarget);
        Assertions.assertEquals(130f, newerTarget, DELTA);
        Assertions.assertFalse(pending(axis, panel));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldClearWithoutReachingWhenUserDragsScrollbar(PanelScrollTracker.Axis axis) {
        PanelScrollTracker dragged = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 1f);
        draw(dragged, panel, ID_A, 1, 0f, 100f);
        draw(dragged, panel, ID_A, 2, 0f, 100f);
        float draggedTarget = draw(dragged, panel, ID_A, 3, 40f, 100f);
        boolean pendingAfterDrag = pending(axis, panel);
        float afterDrag = dragged.scrollTarget(panel, ID_A, 4);

        PanelScrollTracker shrunk = new PanelScrollTracker(axis);
        Panel shrinking = panel("b");
        request(axis, shrinking, 0.5f);
        draw(shrunk, shrinking, ID_B, 1, 0f, 200f);
        draw(shrunk, shrinking, ID_B, 2, 0f, 200f);
        float clampedTarget = draw(shrunk, shrinking, ID_B, 3, 80f, 80f);
        boolean pendingAfterClamp = pending(axis, shrinking);
        float afterClamp = draw(shrunk, shrinking, ID_B, 4, 40f, 80f);

        Assertions.assertEquals(100f, draggedTarget, DELTA);
        Assertions.assertFalse(pendingAfterDrag);
        Assertions.assertEquals(NO_TARGET, afterDrag, DELTA);
        Assertions.assertEquals(100f, clampedTarget, DELTA);
        Assertions.assertTrue(pendingAfterClamp);
        Assertions.assertEquals(40f, afterClamp, DELTA);
        Assertions.assertFalse(pending(axis, shrinking));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldMoveFromPreviousOffsetWithinRangeWhenWheelTurned(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");

        float neverDrawn = drawWithWheel(tracker, panel, 1, 10f, 40f, 100f);
        float moved = drawWithWheel(tracker, panel, 2, 10f, 50f, 100f);
        float notTurned = drawWithWheel(tracker, panel, 3, 0f, 50f, 100f);
        float beyondEnd = drawWithWheel(tracker, panel, 4, 500f, 100f, 100f);
        float beyondStart = drawWithWheel(tracker, panel, 5, Float.NEGATIVE_INFINITY, 0f, 100f);
        float afterSkip = drawWithWheel(tracker, panel, 7, 10f, 0f, 100f);

        Assertions.assertEquals(NO_TARGET, neverDrawn, DELTA);
        Assertions.assertEquals(50f, moved, DELTA);
        Assertions.assertEquals(NO_TARGET, notTurned, DELTA);
        Assertions.assertEquals(100f, beyondEnd, DELTA);
        Assertions.assertEquals(0f, beyondStart, DELTA);
        Assertions.assertEquals(NO_TARGET, afterSkip, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldScrollOnlyWhenContentOverflowedAtLastDraw(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");

        boolean neverDrawn = tracker.scrolls(ID_A);
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        boolean overflowed = tracker.scrolls(ID_A);
        draw(tracker, panel, ID_A, 2, 0f, 0f);
        boolean fits = tracker.scrolls(ID_A);

        Assertions.assertFalse(neverDrawn);
        Assertions.assertTrue(overflowed);
        Assertions.assertFalse(fits);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldAddUpWheelDistancesBelowOnePixelUntilOffsetMovesOtherwise(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        drawWithWheel(tracker, panel, 1, 0f, 40f, 100f);

        float first = drawWithWheel(tracker, panel, 2, 0.4f, 40f, 100f);
        drawWithWheel(tracker, panel, 3, 0f, 40f, 100f);
        float second = drawWithWheel(tracker, panel, 4, 0.4f, 41f, 100f);
        float third = drawWithWheel(tracker, panel, 5, 0.4f, 41f, 100f);
        drawWithWheel(tracker, panel, 6, 0f, 70f, 100f);
        float afterDrag = drawWithWheel(tracker, panel, 7, 0.4f, 70f, 100f);

        Assertions.assertEquals(40.4f, first, 1e-4f);
        Assertions.assertEquals(40.8f, second, 1e-4f);
        Assertions.assertEquals(41.2f, third, 1e-4f);
        Assertions.assertEquals(70.4f, afterDrag, 1e-4f);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldKeepRequestRenewedBetweenScrollTargetAndUpdate(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        request(axis, panel, 1f);
        draw(tracker, panel, ID_A, 1, 0f, 100f);
        draw(tracker, panel, ID_A, 2, 0f, 100f);

        float target = tracker.scrollTarget(panel, ID_A, 3);
        renewRequest(axis, panel, 0.5f);
        tracker.update(panel, ID_A, 3, 100f, 100f);

        Assertions.assertEquals(100f, target, DELTA);
        Assertions.assertTrue(pending(axis, panel));
        Assertions.assertEquals(0.5f, requested(axis, panel), DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldHoldOffsetOfFrameBeforeOnlyUntilDrawnAgain(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");

        float neverDrawn = tracker.heldTarget(ID_A, 1);
        draw(tracker, panel, ID_A, 1, 40f, 100f);
        tracker.scrollTarget(panel, ID_A, 2);
        float held = tracker.heldTarget(ID_A, 2);
        tracker.update(panel, ID_A, 2, 30f, 30f);
        float drawnInSameFrame = tracker.heldTarget(ID_A, 2);
        float afterClamp = tracker.heldTarget(ID_A, 3);
        float afterSkip = tracker.heldTarget(ID_A, 4);

        Assertions.assertEquals(NO_TARGET, neverDrawn, DELTA);
        Assertions.assertEquals(40f, held, DELTA);
        Assertions.assertEquals(NO_TARGET, drawnInSameFrame, DELTA);
        Assertions.assertEquals(30f, afterClamp, DELTA);
        Assertions.assertEquals(NO_TARGET, afterSkip, DELTA);
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldKeepRequestPendingWhileOffsetIsHeld(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        Panel panel = panel("a");
        draw(tracker, panel, ID_A, 1, 40f, 100f);
        request(axis, panel, 1f);

        float notYetKnown = tracker.scrollTarget(panel, ID_A, 2);
        float held = tracker.heldTarget(ID_A, 2);
        tracker.update(panel, ID_A, 2, held, 100f);
        boolean pendingWhileHeld = pending(axis, panel);
        float requested = draw(tracker, panel, ID_A, 3, 100f, 100f);

        Assertions.assertEquals(NO_TARGET, notYetKnown, DELTA);
        Assertions.assertEquals(40f, held, DELTA);
        Assertions.assertTrue(pendingWhileHeld);
        Assertions.assertEquals(100f, requested, DELTA);
        Assertions.assertFalse(pending(axis, panel));
    }

    @ParameterizedTest
    @EnumSource(PanelScrollTracker.Axis.class)
    void shouldHoldOffsetsOfWindowsUpdatedWithoutPanel(PanelScrollTracker.Axis axis) {
        PanelScrollTracker tracker = new PanelScrollTracker(axis);
        tracker.update(ID_A, 1, 40f, 100f);
        tracker.update(ID_B, 1, 70f, 100f);

        float first = tracker.heldTarget(ID_A, 2);
        float second = tracker.heldTarget(ID_B, 2);
        tracker.update(ID_A, 2, 40f, 100f);
        tracker.update(ID_A, 3, 50f, 100f);
        float stillDrawn = tracker.heldTarget(ID_A, 4);
        float noLongerDrawn = tracker.heldTarget(ID_B, 4);

        Assertions.assertEquals(40f, first, DELTA);
        Assertions.assertEquals(70f, second, DELTA);
        Assertions.assertEquals(50f, stillDrawn, DELTA);
        Assertions.assertEquals(NO_TARGET, noLongerDrawn, DELTA);
    }

    @Test
    void shouldLeaveOtherDirectionUntouchedWhenBothRequested() {
        PanelScrollTracker vertical = new PanelScrollTracker(PanelScrollTracker.Axis.VERTICAL);
        PanelScrollTracker horizontal = new PanelScrollTracker(PanelScrollTracker.Axis.HORIZONTAL);
        Panel panel = panel("a");
        panel.setVerticalScrollPosition(1f);
        panel.setHorizontalScrollPosition(0.5f);
        draw(vertical, panel, ID_A, 1, 0f, 100f);
        draw(horizontal, panel, ID_A, 1, 0f, 0f);
        draw(vertical, panel, ID_A, 2, 0f, 100f);
        draw(horizontal, panel, ID_A, 2, 0f, 0f);
        boolean verticalPendingAfterHorizontalDropped = panel.requestsVerticalScrollPosition();
        boolean horizontalPendingAfterDropped = panel.requestsHorizontalScrollPosition();
        panel.setHorizontalScrollPosition(0.5f);

        float verticalTarget = draw(vertical, panel, ID_A, 3, 100f, 100f);
        float horizontalTarget = draw(horizontal, panel, ID_A, 3, 0f, 0f);
        draw(vertical, panel, ID_A, 4, 100f, 100f);

        Assertions.assertTrue(verticalPendingAfterHorizontalDropped);
        Assertions.assertFalse(horizontalPendingAfterDropped, "a direction without a range drops its request");
        Assertions.assertEquals(100f, verticalTarget, DELTA);
        Assertions.assertEquals(NO_TARGET, horizontalTarget, DELTA);
        Assertions.assertFalse(panel.requestsVerticalScrollPosition());
        Assertions.assertTrue(panel.requestsHorizontalScrollPosition(), "the vertical tracker clears only its own");
        Assertions.assertEquals(1f, panel.getVerticalScrollPosition(), DELTA);
        Assertions.assertEquals(0f, panel.getHorizontalScrollPosition(), DELTA);
    }

    private static float draw(PanelScrollTracker tracker, Panel panel, int id, int frame, float offset, float range) {
        float target = tracker.scrollTarget(panel, id, frame);
        tracker.update(panel, id, frame, offset, range);
        return target;
    }

    // Draws the panel with the given wheel distance and returns the target of the wheel
    private static float drawWithWheel(PanelScrollTracker tracker, Panel panel, int frame, float distance,
                                       float offset, float range) {
        tracker.scrollTarget(panel, ID_A, frame);
        float target = tracker.wheelTarget(ID_A, frame, distance);
        tracker.update(panel, ID_A, frame, offset, range);
        return target;
    }

    // Spins until the clock has moved past the pending stamp, so the renewed request cannot get an equal stamp
    private static void renewRequest(PanelScrollTracker.Axis axis, Panel panel, float position) {
        long firstStamp = stamp(axis, panel);
        long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MILLIS);
        while (System.nanoTime() - firstStamp <= 0 && deadline - System.nanoTime() > 0) {
            Thread.onSpinWait();
        }
        request(axis, panel, position);
        Assertions.assertNotEquals(firstStamp, stamp(axis, panel),
                "the renewed request has a new stamp");
    }

    private static void request(PanelScrollTracker.Axis axis, Panel panel, float position) {
        switch (axis) {
            case VERTICAL -> panel.setVerticalScrollPosition(position);
            case HORIZONTAL -> panel.setHorizontalScrollPosition(position);
        }
    }

    private static float position(PanelScrollTracker.Axis axis, Panel panel) {
        return switch (axis) {
            case VERTICAL -> panel.getVerticalScrollPosition();
            case HORIZONTAL -> panel.getHorizontalScrollPosition();
        };
    }

    private static boolean pending(PanelScrollTracker.Axis axis, Panel panel) {
        return switch (axis) {
            case VERTICAL -> panel.requestsVerticalScrollPosition();
            case HORIZONTAL -> panel.requestsHorizontalScrollPosition();
        };
    }

    private static float requested(PanelScrollTracker.Axis axis, Panel panel) {
        return switch (axis) {
            case VERTICAL -> panel.getRequestedVerticalScrollPosition();
            case HORIZONTAL -> panel.getRequestedHorizontalScrollPosition();
        };
    }

    private static long stamp(PanelScrollTracker.Axis axis, Panel panel) {
        return switch (axis) {
            case VERTICAL -> panel.getVerticalScrollPositionRequestTime();
            case HORIZONTAL -> panel.getHorizontalScrollPositionRequestTime();
        };
    }

    private static Panel panel(String id) {
        return Panel.panelBuilder(id)
                .size(10, 10)
                .build();
    }
}
