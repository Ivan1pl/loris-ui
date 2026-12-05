package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Focusable;

import java.util.Map;
import java.util.WeakHashMap;

final class InputEditTracker {
    private final Map<Focusable, String> pendingEdits = new WeakHashMap<>();

    // Returns the text to commit in this frame, or null. An edit is kept pending while the input is edited and
    // committed once the editing has ended or on submit; a cancel discards it, including an edit of the same frame
    String update(Focusable component, String buffer, InputTextResult result) {
        if (result.cancelled()) {
            pendingEdits.remove(component);
            return null;
        }
        if (result.edited()) {
            pendingEdits.put(component, buffer);
        } else if (result.editing()) {
            // While the input is active, Dear ImGui reports an edit whenever its text differs from the bound value
            // passed in, so no edit means the text equals the bound value again and the pending text is stale
            pendingEdits.remove(component);
        }
        if (result.submitted() || (!result.edited() && !result.editing())) {
            return pendingEdits.remove(component);
        }
        return null;
    }
}
