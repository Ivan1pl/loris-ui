package com.ivan1pl.lorisui.imgui.renderer.impl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class PanelOpacityTest {
    private static final float DELTA = 1e-6f;

    @Test
    void shouldMultiplyOpacitiesOfNestedPanels() {
        float outer = PanelOpacity.alpha(0.8f, 0.5f);

        Assertions.assertEquals(0.4f, outer, DELTA);
        Assertions.assertEquals(0.1f, PanelOpacity.alpha(outer, 0.25f), DELTA);
    }

    // Compared exactly, because a panel that is not faded must be drawn with the very alpha already in force
    @Test
    void shouldKeepAlphaUnchangedAtFullOpacity() {
        Assertions.assertEquals(1f, PanelOpacity.alpha(1f, 1f));
        Assertions.assertEquals(0.6f, PanelOpacity.alpha(0.6f, 1f));
    }

    @Test
    void shouldDrawInvisiblePanelWithSmallestNormalAlpha() {
        float alpha = PanelOpacity.alpha(1f, 0f);

        Assertions.assertEquals(Float.MIN_NORMAL, alpha);
        Assertions.assertFalse(PanelOpacity.isVisible(alpha));
    }

    @Test
    void shouldKeepOpaquePanelInsideInvisiblePanelInvisible() {
        float alpha = PanelOpacity.alpha(PanelOpacity.alpha(1f, 0f), 1f);

        Assertions.assertEquals(Float.MIN_NORMAL, alpha);
        Assertions.assertFalse(PanelOpacity.isVisible(alpha));
    }

    @Test
    void shouldDrawPanelWhoseAlphaIsTooSmallToRepresentAsInvisible() {
        // Both factors are above 0, but their product is 0 in float
        float alpha = PanelOpacity.alpha(1e-30f, 1e-30f);

        Assertions.assertEquals(Float.MIN_NORMAL, alpha);
        Assertions.assertFalse(PanelOpacity.isVisible(alpha));
    }

    @Test
    void shouldTreatPanelWithSmallOpacityAsVisible() {
        float alpha = PanelOpacity.alpha(1f, 1e-4f);

        Assertions.assertEquals(1e-4f, alpha, 1e-10f);
        Assertions.assertTrue(PanelOpacity.isVisible(alpha));
    }
}
