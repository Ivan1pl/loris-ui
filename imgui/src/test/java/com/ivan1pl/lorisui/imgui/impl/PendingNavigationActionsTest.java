package com.ivan1pl.lorisui.imgui.impl;

import com.ivan1pl.lorisui.api.backend.NavigationAction;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class PendingNavigationActionsTest {
    private final PendingNavigationActions actions = new PendingNavigationActions();

    @Test
    void shouldKeepNetMoveAndArrowCounts() {
        actions.record(NavigationAction.FOCUS_NEXT);
        actions.record(NavigationAction.FOCUS_NEXT);
        actions.record(NavigationAction.FOCUS_PREVIOUS);
        actions.record(NavigationAction.DOWN);
        actions.record(NavigationAction.UP);

        Assertions.assertEquals(1, actions.getMoveCount());
        Assertions.assertEquals(0, actions.getArrowCount());
        Assertions.assertFalse(actions.isActivate());
        Assertions.assertFalse(actions.isCancel());
    }

    @Test
    void shouldKeepActivateAndCancelSetWhenRecordedTwice() {
        actions.record(NavigationAction.ACTIVATE);
        actions.record(NavigationAction.CANCEL);
        actions.record(NavigationAction.ACTIVATE);
        actions.record(NavigationAction.CANCEL);

        Assertions.assertTrue(actions.isActivate());
        Assertions.assertTrue(actions.isCancel());
        Assertions.assertEquals(0, actions.getMoveCount());
        Assertions.assertEquals(0, actions.getArrowCount());
    }

    @Test
    void shouldResetCountsAndFlagsOnClear() {
        actions.record(NavigationAction.FOCUS_PREVIOUS);
        actions.record(NavigationAction.UP);
        actions.record(NavigationAction.ACTIVATE);
        actions.record(NavigationAction.CANCEL);

        actions.clear();

        Assertions.assertEquals(0, actions.getMoveCount());
        Assertions.assertEquals(0, actions.getArrowCount());
        Assertions.assertFalse(actions.isActivate());
        Assertions.assertFalse(actions.isCancel());
    }
}
