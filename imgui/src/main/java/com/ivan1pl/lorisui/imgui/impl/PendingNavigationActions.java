package com.ivan1pl.lorisui.imgui.impl;

import com.ivan1pl.lorisui.api.backend.NavigationAction;

public final class PendingNavigationActions {
    private int moveCount;
    private int arrowCount;
    private boolean activate;
    private boolean cancel;

    public int getMoveCount() {
        return moveCount;
    }

    public int getArrowCount() {
        return arrowCount;
    }

    public boolean isActivate() {
        return activate;
    }

    public boolean isCancel() {
        return cancel;
    }

    public void record(NavigationAction action) {
        switch (action) {
            case FOCUS_NEXT -> moveCount++;
            case FOCUS_PREVIOUS -> moveCount--;
            case DOWN -> arrowCount++;
            case UP -> arrowCount--;
            case ACTIVATE -> activate = true;
            case CANCEL -> cancel = true;
        }
    }

    public void clear() {
        moveCount = 0;
        arrowCount = 0;
        activate = false;
        cancel = false;
    }
}
