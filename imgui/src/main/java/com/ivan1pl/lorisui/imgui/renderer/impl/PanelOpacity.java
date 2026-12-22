package com.ivan1pl.lorisui.imgui.renderer.impl;

// The style alpha to draw a panel with. The alpha in force already holds the opacity of the panels around the panel
// and the dimming of disabled content, so nested opacities multiply.
//
// An invisible panel is drawn with the smallest normal float instead of 0. Every vertex still gets an alpha of 0, but
// at a style alpha of exactly 0 Dear ImGui skips the contents of windows, which would lose their sizes and scroll
// ranges, and closes popups.
final class PanelOpacity {
    private static final float INVISIBLE_ALPHA = Float.MIN_NORMAL;

    private PanelOpacity() {}

    static float alpha(float currentAlpha, float opacity) {
        return Math.max(currentAlpha * opacity, INVISIBLE_ALPHA);
    }

    // Takes the result of alpha(...)
    static boolean isVisible(float alpha) {
        return alpha > INVISIBLE_ALPHA;
    }
}
