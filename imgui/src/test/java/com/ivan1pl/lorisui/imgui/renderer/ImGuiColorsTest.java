package com.ivan1pl.lorisui.imgui.renderer;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ImGuiColorsTest {
    @Test
    void shouldKeepBlackAndWhite() {
        Assertions.assertEquals(0f, ImGuiColors.toLinear(0f), 1e-6f);
        Assertions.assertEquals(1f, ImGuiColors.toLinear(1f), 1e-6f);
    }

    @Test
    void shouldConvertMidGrayToItsLinearValue() {
        Assertions.assertEquals(0.214041f, ImGuiColors.toLinear(0.5f), 1e-6f);
    }

    @Test
    void shouldScaleDarkChannelsLinearly() {
        Assertions.assertEquals(0.02f / 12.92f, ImGuiColors.toLinear(0.02f), 1e-6f);
    }

    @Test
    void shouldBeContinuousWhereTheLinearSegmentEnds() {
        Assertions.assertEquals(ImGuiColors.toLinear(0.04045f), ImGuiColors.toLinear(0.040451f), 1e-6f);
    }

    @Test
    void shouldRejectNullColorBeforeCallingDearImGui() {
        NullPointerException failure = Assertions.assertThrows(NullPointerException.class,
                () -> ImGuiColors.pushStyleColor(0, null));

        Assertions.assertEquals("color", failure.getMessage());
    }
}
