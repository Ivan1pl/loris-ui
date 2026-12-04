package com.ivan1pl.lorisui.imgui;

// Maps the window size and the mouse positions that the host passes in window coordinates to the UI pixels that Dear
// ImGui and the screens work in. Each renderer owns one; the factors follow the sizes of the latest frame, so they
// match Dear ImGui's display exactly on both axes even where rounding to whole UI pixels makes them differ slightly
// from the display scale.
final class DisplayScaling {
    private float mouseScaleX = 1f;
    private float mouseScaleY = 1f;
    private float windowMouseX;
    private float windowMouseY;
    private boolean windowMouseKnown;

    // Rounded to whole UI pixels, so the screens see the size of Dear ImGui's display, and never 0 for a window that
    // is not empty
    static int uiSize(int windowSize, float displayScale) {
        if (windowSize <= 0) {
            return windowSize;
        }
        return Math.max(1, Math.round(windowSize / displayScale));
    }

    // The framebuffer scale that maps uiSize UI pixels onto the framebuffer pixels the platform's scale gives the
    // window. The renderer backends truncate uiSize * scale to whole pixels, so the scale is raised until that product
    // reaches the framebuffer size instead of falling one pixel short
    static float framebufferScale(int windowSize, float platformScale, int uiSize) {
        if (uiSize == windowSize || uiSize <= 0) {
            return platformScale;
        }
        int pixels = (int) (windowSize * platformScale);
        float scale = (float) pixels / uiSize;
        while ((int) (uiSize * scale) < pixels) {
            scale = Math.nextUp(scale);
        }
        return scale;
    }

    // Before the first frame of a Dear ImGui context, mouse positions are scaled by the display scale alone
    void reset(float displayScale) {
        mouseScaleX = 1f / displayScale;
        mouseScaleY = 1f / displayScale;
        windowMouseKnown = false;
    }

    // Returns true when the factors changed while the mouse position is known; Dear ImGui then holds that position in
    // the old factors, and the caller passes it again
    boolean update(int windowWidth, int windowHeight, int uiWidth, int uiHeight) {
        float scaleX = windowWidth > 0 ? (float) uiWidth / windowWidth : mouseScaleX;
        float scaleY = windowHeight > 0 ? (float) uiHeight / windowHeight : mouseScaleY;
        boolean changed = scaleX != mouseScaleX || scaleY != mouseScaleY;
        mouseScaleX = scaleX;
        mouseScaleY = scaleY;
        return changed && windowMouseKnown;
    }

    boolean isScaled() {
        return mouseScaleX != 1f || mouseScaleY != 1f;
    }

    // The latest mouse position passed to Dear ImGui, in window coordinates
    void trackMouse(float windowX, float windowY) {
        windowMouseX = windowX;
        windowMouseY = windowY;
        windowMouseKnown = true;
    }

    // The mouse left the window, so Dear ImGui no longer has a position to correct
    void forgetMouse() {
        windowMouseKnown = false;
    }

    boolean isMouseKnown() {
        return windowMouseKnown;
    }

    float toUiX(float windowX) {
        return windowX * mouseScaleX;
    }

    float toUiY(float windowY) {
        return windowY * mouseScaleY;
    }

    float getUiMouseX() {
        return toUiX(windowMouseX);
    }

    float getUiMouseY() {
        return toUiY(windowMouseY);
    }
}
