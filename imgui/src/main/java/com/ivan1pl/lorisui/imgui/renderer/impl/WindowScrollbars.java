package com.ivan1pl.lorisui.imgui.renderer.impl;

import imgui.internal.ImGuiWindow;
import imgui.internal.flag.ImGuiAxis;

final class WindowScrollbars {
    private WindowScrollbars() {}

    // Called immediately after the Begin of a window without input that can show a scrollbar. Dear ImGui goes on with
    // a scrollbar drag that has started, whatever the flags of the window, and scrolls the window with it while the
    // window begins
    static void release() {
        ImGuiWindow window = imgui.internal.ImGui.getCurrentWindow();
        int activeId = imgui.internal.ImGui.getActiveID();
        if (activeId == imgui.internal.ImGui.getWindowScrollbarID(window, ImGuiAxis.X)
                || activeId == imgui.internal.ImGui.getWindowScrollbarID(window, ImGuiAxis.Y)) {
            imgui.internal.ImGui.clearActiveID();
        }
    }
}
