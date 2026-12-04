package com.ivan1pl.lorisui.imgui;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class DisplayScalingTest {
    private static final float[] DISPLAY_SCALES = { 0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f, 4f };
    private static final float[] PLATFORM_SCALES = { 1f, 1.25f, 1.5f, 2f };

    private final DisplayScaling scaling = new DisplayScaling();

    @Test
    void shouldKeepWindowSizeAtDisplayScaleOfOne() {
        Assertions.assertEquals(1280, DisplayScaling.uiSize(1280, 1f));
    }

    @Test
    void shouldDivideWindowSizeByDisplayScaleRoundingToWholeUiPixels() {
        Assertions.assertEquals(853, DisplayScaling.uiSize(1280, 1.5f));
        Assertions.assertEquals(641, DisplayScaling.uiSize(1281, 2f));
        Assertions.assertEquals(2560, DisplayScaling.uiSize(1280, 0.5f));
    }

    @Test
    void shouldGiveNonEmptyWindowAtLeastOneUiPixel() {
        Assertions.assertEquals(1, DisplayScaling.uiSize(1, 4f));
    }

    @Test
    void shouldKeepEmptyWindowEmpty() {
        Assertions.assertEquals(0, DisplayScaling.uiSize(0, 2f));
    }

    @Test
    void shouldKeepPlatformFramebufferScaleWhenUiSizeIsWindowSize() {
        Assertions.assertEquals(1.25f, DisplayScaling.framebufferScale(1280, 1.25f, 1280));
    }

    @Test
    void shouldKeepPlatformFramebufferScaleForEmptyWindow() {
        Assertions.assertEquals(2f, DisplayScaling.framebufferScale(0, 2f, 0));
    }

    @Test
    void shouldMapUiPixelsOntoExactlyTheWindowsFramebufferPixels() {
        for (float platformScale : PLATFORM_SCALES) {
            for (float displayScale : DISPLAY_SCALES) {
                for (int windowSize = 1; windowSize <= 4096; windowSize++) {
                    int uiSize = DisplayScaling.uiSize(windowSize, displayScale);

                    float scale = DisplayScaling.framebufferScale(windowSize, platformScale, uiSize);

                    // The renderer backends compute the framebuffer size with float math and truncate it like this
                    Assertions.assertEquals((int) (windowSize * platformScale), (int) (uiSize * scale),
                            "window " + windowSize + ", display scale " + displayScale + ", platform scale "
                                    + platformScale);
                }
            }
        }
    }

    @Test
    void shouldScaleMousePositionsByDisplayScaleBeforeFirstFrame() {
        scaling.reset(2f);

        Assertions.assertTrue(scaling.isScaled());
        Assertions.assertEquals(50f, scaling.toUiX(100f), 1e-6f);
        Assertions.assertEquals(25f, scaling.toUiY(50f), 1e-6f);
    }

    @Test
    void shouldNotScaleMousePositionsAtDisplayScaleOfOne() {
        scaling.reset(1f);
        scaling.update(1280, 720, 1280, 720);

        Assertions.assertFalse(scaling.isScaled());
        Assertions.assertEquals(100f, scaling.toUiX(100f));
        Assertions.assertEquals(50f, scaling.toUiY(50f));
    }

    @Test
    void shouldMapMousePositionsOntoTheFramesUiSizeOnEachAxis() {
        scaling.reset(1.5f);

        scaling.update(1280, 720, 853, 480);

        Assertions.assertEquals(853f, scaling.toUiX(1280f), 1e-3f);
        Assertions.assertEquals(480f, scaling.toUiY(720f), 1e-3f);
    }

    @Test
    void shouldKeepMouseFactorsForEmptyWindow() {
        scaling.reset(1f);
        scaling.update(1280, 720, 640, 360);

        scaling.update(0, 0, 0, 0);

        Assertions.assertEquals(50f, scaling.toUiX(100f), 1e-6f);
        Assertions.assertEquals(50f, scaling.toUiY(100f), 1e-6f);
    }

    @Test
    void shouldRequestKnownMousePositionAgainWhenFactorsChange() {
        scaling.reset(1f);
        scaling.update(1280, 720, 1280, 720);
        scaling.trackMouse(200f, 100f);

        boolean resend = scaling.update(1280, 720, 640, 360);

        Assertions.assertTrue(resend);
        Assertions.assertEquals(100f, scaling.getUiMouseX(), 1e-6f);
        Assertions.assertEquals(50f, scaling.getUiMouseY(), 1e-6f);
    }

    @Test
    void shouldNotRequestMousePositionAgainWhenFactorsStayTheSame() {
        scaling.reset(2f);
        scaling.update(1280, 720, 640, 360);
        scaling.trackMouse(200f, 100f);

        Assertions.assertFalse(scaling.update(1280, 720, 640, 360));
    }

    @Test
    void shouldNotRequestUnknownMousePositionWhenFactorsChange() {
        scaling.reset(1f);
        scaling.update(1280, 720, 1280, 720);

        Assertions.assertFalse(scaling.update(1280, 720, 640, 360));
    }

    @Test
    void shouldForgetMousePositionWhenMouseLeavesWindow() {
        scaling.reset(1f);
        scaling.update(1280, 720, 1280, 720);
        scaling.trackMouse(200f, 100f);

        scaling.forgetMouse();

        Assertions.assertFalse(scaling.isMouseKnown());
        Assertions.assertFalse(scaling.update(1280, 720, 640, 360));
    }

    @Test
    void shouldForgetMousePositionOnReset() {
        scaling.trackMouse(200f, 100f);

        scaling.reset(1f);

        Assertions.assertFalse(scaling.isMouseKnown());
    }
}
