package com.ivan1pl.lorisui.imgui.renderer.impl;

import imgui.flag.ImGuiWindowFlags;

// The input flags for a window that a renderer begins, added to the window's other flags. A window that takes no input
// at all gets NoInputs; one that only lets the mouse through gets NoMouseInputs, so the window and the items drawn in
// it are never hovered while the windows begun inside it still decide for themselves.
final class WindowInputFlags {
    private WindowInputFlags() {}

    static int of(boolean enableInput, boolean ignoreMouseInput) {
        if (!enableInput) {
            return ImGuiWindowFlags.NoInputs;
        }
        return ignoreMouseInput ? ImGuiWindowFlags.NoMouseInputs : 0;
    }
}
