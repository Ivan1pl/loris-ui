package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Focusable;

import java.util.Map;
import java.util.WeakHashMap;

final class InputEditTracker {
    private final Map<Focusable, String> pendingEdits = new WeakHashMap<>();

    // Returns what this frame's draw means for the component, from the bound value the input was drawn with and its
    // text after the draw. An edit is kept pending while the input is edited and committed once the editing has ended
    // or on submit; a cancel discards it, including an edit of the same frame. A pending edit is reported as edited
    // each time its text changes; when it is dropped without a commit, the bound value shown in its place is reported
    InputEdit update(Focusable component, String value, String buffer, InputTextResult result) {
        if (result.cancelled()) {
            return new InputEdit(restoredValue(pendingEdits.remove(component), value), null);
        }
        String edited = null;
        if (result.edited()) {
            String previous = pendingEdits.put(component, buffer);
            if (!buffer.equals(previous)) {
                edited = buffer;
            }
        } else if (result.editing()) {
            // While the input is active, Dear ImGui reports an edit whenever its text differs from the bound value
            // passed in, so no edit means the text equals the bound value again and the pending text is stale
            edited = restoredValue(pendingEdits.remove(component), value);
        }
        String committed = null;
        if (result.submitted() || (!result.edited() && !result.editing())) {
            committed = pendingEdits.remove(component);
        }
        return new InputEdit(edited, committed);
    }

    // The bound value to report in place of a dropped pending edit, or null when nothing was pending or the pending
    // text was the bound value already, as when the edit action itself stores the text in the bound value
    private static String restoredValue(String dropped, String value) {
        return dropped == null || dropped.equals(value) ? null : value;
    }
}
