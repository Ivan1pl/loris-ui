package com.ivan1pl.lorisui.imgui;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ImGuiFontTest {
    @Test
    void shouldKeepRangesAboveU7fff() {
        short[] cjk = { 0x4E00, (short) 0x9FAF, 0 };
        short[] top = { (short) 0xFF00, (short) 0xFFFF, 0 };

        Assertions.assertArrayEquals(new short[] { 0x0020, 0x00FF, 0x4E00, (short) 0x9FAF, 0 },
                ImGuiFont.buildGlyphRanges(cjk));
        Assertions.assertArrayEquals(new short[] { 0x0020, 0x00FF, (short) 0xFF00, (short) 0xFFFF, 0 },
                ImGuiFont.buildGlyphRanges(top));
    }

    @Test
    void shouldKeepRangeCrossingU8000AndMergeAdjacentRanges() {
        short[] ranges = { 0x0100, 0x017F, 0x7F00, (short) 0x80FF, (short) 0x8100, (short) 0x81FF, 0 };

        Assertions.assertArrayEquals(new short[] { 0x0020, 0x017F, 0x7F00, (short) 0x81FF, 0 },
                ImGuiFont.buildGlyphRanges(ranges));
    }

    @Test
    void shouldAlwaysIncludeBasicLatinAndLatin1Supplement() {
        Assertions.assertArrayEquals(new short[] { 0x0020, 0x00FF, 0 }, ImGuiFont.DEFAULT_GLYPH_RANGES);
        Assertions.assertArrayEquals(new short[] { 0x0020, 0x00FF, 0 },
                ImGuiFont.buildGlyphRanges(new short[] { 0x0041, 0x005A, 0 }));
        Assertions.assertArrayEquals(new short[] { 0x0020, 0x00FF, 0x0400, 0x04FF, 0 },
                ImGuiFont.buildGlyphRanges(new short[] { 0x0400, 0x04FF, 0 }));
    }

    @Test
    void shouldRejectRangesWithoutLastCodePointOrTerminator() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ImGuiFont.buildGlyphRanges(new short[] { 0x0020 }));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ImGuiFont.buildGlyphRanges(new short[] { 0x0020, 0x007F, 0x0100 }));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ImGuiFont.buildGlyphRanges(new short[] { 0x0020, 0x007F }));
    }

    @Test
    void shouldRejectEmptyAndReversedRanges() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> ImGuiFont.buildGlyphRanges(new short[] {}));
        Assertions.assertThrows(IllegalArgumentException.class, () -> ImGuiFont.buildGlyphRanges(new short[] { 0 }));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ImGuiFont.buildGlyphRanges(new short[] { 0x007F, 0x0020, 0 }));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> ImGuiFont.buildGlyphRanges(new short[] { (short) 0x9FAF, 0x4E00, 0 }));
    }

    @Test
    void shouldRejectNullTextWhenMeasuring() {
        ImGuiFont font = unboundFont();

        Assertions.assertThrows(NullPointerException.class, () -> font.measureX(null));
        Assertions.assertThrows(NullPointerException.class, () -> font.measureY(null));
        Assertions.assertThrows(NullPointerException.class, () -> font.measure(null, new float[2]));
        Assertions.assertThrows(NullPointerException.class, () -> font.measure(null, null));
    }

    @Test
    void shouldRejectOutputShorterThanTwo() {
        ImGuiFont font = unboundFont();

        IllegalArgumentException empty = Assertions.assertThrows(IllegalArgumentException.class,
                () -> font.measure("text", new float[0]));
        IllegalArgumentException single = Assertions.assertThrows(IllegalArgumentException.class,
                () -> font.measure("text", new float[1]));

        Assertions.assertEquals("Output array must have a length of at least 2: 0", empty.getMessage());
        Assertions.assertEquals("Output array must have a length of at least 2: 1", single.getMessage());
    }

    @Test
    void shouldRejectMeasuringBeforeFirstInitialization() {
        ImGuiFont font = unboundFont();
        float[] output = { 1f, 2f };

        Assertions.assertThrows(IllegalStateException.class, () -> font.measureX("text"));
        Assertions.assertThrows(IllegalStateException.class, () -> font.measureY("text"));
        Assertions.assertThrows(IllegalStateException.class, () -> font.measure("text", output));
        Assertions.assertThrows(IllegalStateException.class, () -> font.measure("text", null));
        Assertions.assertArrayEquals(new float[] { 1f, 2f }, output);
    }

    private static ImGuiFont unboundFont() {
        return new ImGuiFont(new byte[0], "test-font", 16, new short[] { 0x0020, 0x00FF, 0 });
    }
}
