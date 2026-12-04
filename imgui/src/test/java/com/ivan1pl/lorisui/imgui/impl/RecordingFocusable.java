package com.ivan1pl.lorisui.imgui.impl;

import com.ivan1pl.lorisui.api.component.Focusable;

import java.util.ArrayList;
import java.util.List;

// Records the backend's focus write-back, focus actions and request clears; tests set requests with explicit stamps
final class RecordingFocusable implements Focusable {
    private boolean focused;
    private boolean requested;
    private long requestTime;
    private int focusedTrueCount;
    private int focusedFalseCount;
    private int requestClearCount;
    private final List<Boolean> focusActions = new ArrayList<>();
    private FocusAction focusAction = _ -> {};

    void request(long requestTime) {
        this.requestTime = requestTime;
        requested = true;
    }

    int getFocusedTrueCount() {
        return focusedTrueCount;
    }

    int getFocusedFalseCount() {
        return focusedFalseCount;
    }

    int getRequestClearCount() {
        return requestClearCount;
    }

    // The states of the focus actions run so far, in order
    List<Boolean> getFocusActions() {
        return focusActions;
    }

    // Runs after the state is recorded, for example to throw or to log across fakes
    void setFocusAction(FocusAction focusAction) {
        this.focusAction = focusAction;
    }

    // KeyboardFocus never reads it: the renderers pass the enabled state they evaluated
    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public boolean isFocused() {
        return focused;
    }

    @Override
    public void setFocused(boolean focused) {
        if (focused) {
            focusedTrueCount++;
        } else {
            focusedFalseCount++;
        }
        this.focused = focused;
    }

    @Override
    public boolean requestsFocus() {
        return requested;
    }

    @Override
    public void setRequestsFocus(boolean requestsFocus) {
        if (!requestsFocus) {
            requestClearCount++;
        }
        requested = requestsFocus;
    }

    @Override
    public long getFocusRequestTime() {
        return requestTime;
    }

    @Override
    public void focusChanged(boolean focused) {
        focusActions.add(focused);
        focusAction.focusChanged(focused);
    }
}
