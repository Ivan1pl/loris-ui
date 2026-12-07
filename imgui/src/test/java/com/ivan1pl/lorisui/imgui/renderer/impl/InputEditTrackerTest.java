package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.TextInput;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class InputEditTrackerTest {
    private static final InputTextResult EDITED_WHILE_EDITING = new InputTextResult(true, false, true, false);
    private static final InputTextResult UNCHANGED_WHILE_EDITING = new InputTextResult(false, false, true, false);
    private static final InputTextResult NOT_EDITING = new InputTextResult(false, false, false, false);
    private static final InputEdit NOTHING = new InputEdit(null, null);

    @Test
    void shouldCommitEditOnceOnFirstFrameWithoutEditing() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "", "a", EDITED_WHILE_EDITING);
        tracker.update(input, "", "ab", EDITED_WHILE_EDITING);
        InputEdit editingEnded = tracker.update(input, "", "", NOT_EDITING);
        InputEdit afterCommit = tracker.update(input, "ab", "ab", NOT_EDITING);

        Assertions.assertEquals(new InputEdit(null, "ab"), editingEnded);
        Assertions.assertEquals(NOTHING, afterCommit);
    }

    @Test
    void shouldReportPendingEditOnceEachTimeItsTextChanges() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        InputEdit typed = tracker.update(input, "", "a", EDITED_WHILE_EDITING);
        InputEdit unchanged = tracker.update(input, "", "a", EDITED_WHILE_EDITING);
        InputEdit typedMore = tracker.update(input, "", "ab", EDITED_WHILE_EDITING);
        tracker.update(input, "", "", NOT_EDITING);
        InputEdit typedAfterCommit = tracker.update(input, "ab", "abc", EDITED_WHILE_EDITING);

        Assertions.assertEquals(new InputEdit("a", null), typed);
        Assertions.assertEquals(NOTHING, unchanged);
        Assertions.assertEquals(new InputEdit("ab", null), typedMore);
        Assertions.assertEquals(new InputEdit("abc", null), typedAfterCommit);
    }

    @Test
    void shouldDropPendingEditAndReportBoundValueWhenNotEditedWhileEditing() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "old", "old1", EDITED_WHILE_EDITING);
        InputEdit deletedAgain = tracker.update(input, "old", "old", UNCHANGED_WHILE_EDITING);
        InputEdit stillUnchanged = tracker.update(input, "old", "old", UNCHANGED_WHILE_EDITING);
        InputEdit editingEnded = tracker.update(input, "old", "old", NOT_EDITING);

        Assertions.assertEquals(new InputEdit("old", null), deletedAgain);
        Assertions.assertEquals(NOTHING, stillUnchanged);
        Assertions.assertEquals(NOTHING, editingEnded);
    }

    @Test
    void shouldNotReportBoundValueThatEqualsDroppedPendingEdit() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "", "a", EDITED_WHILE_EDITING);
        InputEdit boundValueFollowedEdit = tracker.update(input, "a", "a", UNCHANGED_WHILE_EDITING);
        InputEdit editingEnded = tracker.update(input, "a", "a", NOT_EDITING);

        Assertions.assertEquals(NOTHING, boundValueFollowedEdit);
        Assertions.assertEquals(NOTHING, editingEnded);
    }

    @Test
    void shouldCommitSameFrameEditOnSubmitButNotStalePendingEdit() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput editedOnSubmit = textInput();
        TextInput unchangedOnSubmit = textInput();

        InputEdit submittedWithEdit = tracker.update(editedOnSubmit, "", "a",
                new InputTextResult(true, true, true, false));
        InputEdit afterSubmitWithEdit = tracker.update(editedOnSubmit, "a", "a", NOT_EDITING);
        tracker.update(unchangedOnSubmit, "", "b", EDITED_WHILE_EDITING);
        InputEdit submittedWithoutEdit = tracker.update(unchangedOnSubmit, "", "",
                new InputTextResult(false, true, true, false));
        InputEdit afterSubmitWithoutEdit = tracker.update(unchangedOnSubmit, "", "", NOT_EDITING);

        Assertions.assertEquals(new InputEdit("a", "a"), submittedWithEdit);
        Assertions.assertEquals(NOTHING, afterSubmitWithEdit);
        Assertions.assertEquals(new InputEdit("", null), submittedWithoutEdit);
        Assertions.assertEquals(NOTHING, afterSubmitWithoutEdit);
    }

    @Test
    void shouldCommitEditReportedInDeactivationFrameInNextFrame() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "", "typed", EDITED_WHILE_EDITING);
        InputEdit revertedOnDeactivation = tracker.update(input, "", "old", EDITED_WHILE_EDITING);
        InputEdit nextFrame = tracker.update(input, "", "", NOT_EDITING);

        Assertions.assertEquals(new InputEdit("old", null), revertedOnDeactivation);
        Assertions.assertEquals(new InputEdit(null, "old"), nextFrame);
    }

    @Test
    void shouldDiscardPendingAndSameFrameEditAndReportBoundValueWhenCancelled() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();

        tracker.update(input, "old", "olda", EDITED_WHILE_EDITING);
        InputEdit cancelled = tracker.update(input, "old", "oldab", new InputTextResult(true, false, true, true));
        InputEdit nextFrame = tracker.update(input, "old", "old", NOT_EDITING);
        InputEdit laterFrame = tracker.update(input, "old", "old", NOT_EDITING);

        Assertions.assertEquals(new InputEdit("old", null), cancelled);
        Assertions.assertEquals(NOTHING, nextFrame);
        Assertions.assertEquals(NOTHING, laterFrame);
    }

    @Test
    void shouldReportNothingWhenCancelledWithoutReportedEdit() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput editedInCancelFrame = textInput();
        TextInput unedited = textInput();

        InputEdit cancelledWithEdit = tracker.update(editedInCancelFrame, "old", "olda",
                new InputTextResult(true, false, true, true));
        InputEdit afterCancelWithEdit = tracker.update(editedInCancelFrame, "old", "old", NOT_EDITING);
        InputEdit cancelledWithoutEdit = tracker.update(unedited, "old", "old",
                new InputTextResult(false, false, true, true));

        Assertions.assertEquals(NOTHING, cancelledWithEdit);
        Assertions.assertEquals(NOTHING, afterCancelWithEdit);
        Assertions.assertEquals(NOTHING, cancelledWithoutEdit);
    }

    @Test
    void shouldCommitEditOnNextNonEditedFrameWithoutEditingState() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput input = textInput();
        InputTextResult editedWithoutFocus = new InputTextResult(true, false, false, false);

        InputEdit edited = tracker.update(input, "", "a", editedWithoutFocus);
        InputEdit editedAgain = tracker.update(input, "", "ab", editedWithoutFocus);
        InputEdit notEdited = tracker.update(input, "", "", NOT_EDITING);
        InputEdit afterCommit = tracker.update(input, "ab", "ab", NOT_EDITING);

        Assertions.assertEquals(new InputEdit("a", null), edited);
        Assertions.assertEquals(new InputEdit("ab", null), editedAgain);
        Assertions.assertEquals(new InputEdit(null, "ab"), notEdited);
        Assertions.assertEquals(NOTHING, afterCommit);
    }

    @Test
    void shouldTrackEachInputSeparately() {
        InputEditTracker tracker = new InputEditTracker();
        TextInput first = textInput();
        TextInput second = textInput();

        tracker.update(first, "", "a", EDITED_WHILE_EDITING);
        InputEdit secondTyped = tracker.update(second, "", "a", EDITED_WHILE_EDITING);
        InputEdit secondEnded = tracker.update(second, "", "", NOT_EDITING);
        InputEdit firstUnchanged = tracker.update(first, "", "a", EDITED_WHILE_EDITING);

        Assertions.assertEquals(new InputEdit("a", null), secondTyped);
        Assertions.assertEquals(new InputEdit(null, "a"), secondEnded);
        Assertions.assertEquals(NOTHING, firstUnchanged);
    }

    private static TextInput textInput() {
        return TextInput.builder()
                .value(() -> "", _ -> {})
                .build();
    }
}
