package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.TextInput;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class InputEditTrackerTest {
    private static final InputTextResult EDITED_WHILE_EDITING = new InputTextResult(true, false, true, false);
    private static final InputTextResult UNCHANGED_WHILE_EDITING = new InputTextResult(false, false, true, false);
    private static final InputTextResult NOT_EDITING = new InputTextResult(false, false, false, false);

    @Test
    void shouldCommitEditOnceOnFirstFrameWithoutEditing() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        String firstFrame = tracker.update(input, "a", EDITED_WHILE_EDITING);
        String secondFrame = tracker.update(input, "ab", EDITED_WHILE_EDITING);
        String editingEnded = tracker.update(input, "", NOT_EDITING);
        String afterCommit = tracker.update(input, "ab", NOT_EDITING);

        Assertions.assertNull(firstFrame);
        Assertions.assertNull(secondFrame);
        Assertions.assertEquals("ab", editingEnded);
        Assertions.assertNull(afterCommit);
    }

    @Test
    void shouldDropPendingEditWhenNotEditedWhileEditing() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        String typed = tracker.update(input, "a", EDITED_WHILE_EDITING);
        String deletedAgain = tracker.update(input, "", UNCHANGED_WHILE_EDITING);
        String editingEnded = tracker.update(input, "", NOT_EDITING);

        Assertions.assertNull(typed);
        Assertions.assertNull(deletedAgain);
        Assertions.assertNull(editingEnded);
    }

    @Test
    void shouldCommitSameFrameEditOnSubmitButNotStalePendingEdit() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput editedOnSubmit = textInput();
        TextInput unchangedOnSubmit = textInput();

        String submittedWithEdit = tracker.update(editedOnSubmit, "a", new InputTextResult(true, true, true, false));
        String afterSubmitWithEdit = tracker.update(editedOnSubmit, "a", NOT_EDITING);
        tracker.update(unchangedOnSubmit, "b", EDITED_WHILE_EDITING);
        String submittedWithoutEdit = tracker.update(unchangedOnSubmit, "",
                new InputTextResult(false, true, true, false));
        String afterSubmitWithoutEdit = tracker.update(unchangedOnSubmit, "", NOT_EDITING);

        Assertions.assertEquals("a", submittedWithEdit);
        Assertions.assertNull(afterSubmitWithEdit);
        Assertions.assertNull(submittedWithoutEdit);
        Assertions.assertNull(afterSubmitWithoutEdit);
    }

    @Test
    void shouldCommitEditReportedInDeactivationFrameInNextFrame() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "typed", EDITED_WHILE_EDITING);
        String revertedOnDeactivation = tracker.update(input, "old", EDITED_WHILE_EDITING);
        String nextFrame = tracker.update(input, "typed", NOT_EDITING);

        Assertions.assertNull(revertedOnDeactivation);
        Assertions.assertEquals("old", nextFrame);
    }

    @Test
    void shouldDiscardPendingAndSameFrameEditWhenCancelled() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "a", EDITED_WHILE_EDITING);
        String cancelled = tracker.update(input, "ab", new InputTextResult(true, false, true, true));
        String nextFrame = tracker.update(input, "", NOT_EDITING);
        String laterFrame = tracker.update(input, "", NOT_EDITING);

        Assertions.assertNull(cancelled);
        Assertions.assertNull(nextFrame);
        Assertions.assertNull(laterFrame);
    }

    @Test
    void shouldCommitEditOnNextNonEditedFrameWithoutEditingState() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();
        InputTextResult editedWithoutFocus = new InputTextResult(true, false, false, false);

        String edited = tracker.update(input, "a", editedWithoutFocus);
        String editedAgain = tracker.update(input, "ab", editedWithoutFocus);
        String notEdited = tracker.update(input, "", NOT_EDITING);
        String afterCommit = tracker.update(input, "", NOT_EDITING);

        Assertions.assertNull(edited);
        Assertions.assertNull(editedAgain);
        Assertions.assertEquals("ab", notEdited);
        Assertions.assertNull(afterCommit);
    }

    private static TextInput textInput() {
        return TextInput.builder()
                .value(() -> "", _ -> {})
                .build();
    }
}
