package com.ivan1pl.lorisui.imgui.renderer.impl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

class TextEffectsTest {
    private static final TextEffects.Area ALLOWED = new TextEffects.Area(0f, 0f, 100f, 100f);

    @Test
    void shouldRoundThicknessToWholePixelsWithMinimumOfOne() {
        Assertions.assertEquals(1, TextEffects.outlineThickness(0.1f, 10, false));
        Assertions.assertEquals(1, TextEffects.outlineThickness(1.4f, 10, false));
        Assertions.assertEquals(2, TextEffects.outlineThickness(1.5f, 10, false));
        Assertions.assertEquals(3, TextEffects.outlineThickness(3f, 10, true));
    }

    @Test
    void shouldPlaceOutlineCopyAtEveryOffsetWithinReach() {
        int[] expectedCopies = {8, 20, 36, 68};
        for (int thickness = 1; thickness <= expectedCopies.length; thickness++) {
            List<TextEffects.Offset> offsets = TextEffects.outlineOffsets(thickness);
            Set<TextEffects.Offset> distinct = new HashSet<>(offsets);

            Assertions.assertEquals(expectedCopies[thickness - 1], offsets.size());
            Assertions.assertEquals(offsets.size(), distinct.size());
            for (int x = -thickness - 1; x <= thickness + 1; x++) {
                for (int y = -thickness - 1; y <= thickness + 1; y++) {
                    boolean copied = (x != 0 || y != 0) && x * x + y * y <= thickness * (thickness + 1);
                    Assertions.assertEquals(copied, distinct.contains(new TextEffects.Offset(x, y)),
                            "thickness " + thickness + ", offset " + x + ", " + y);
                }
            }
        }
    }

    @Test
    void shouldGiveShadowTheOutlinedShape() {
        Set<TextEffects.Offset> outlined = new HashSet<>(TextEffects.outlineOffsets(2));
        outlined.add(new TextEffects.Offset(0, 0));

        Assertions.assertEquals(List.of(new TextEffects.Offset(0, 0)), TextEffects.shadowOffsets(0));
        Assertions.assertEquals(21, TextEffects.shadowOffsets(2).size());
        Assertions.assertEquals(outlined, new HashSet<>(TextEffects.shadowOffsets(2)));
    }

    @Test
    void shouldReduceThicknessThenDropOutlineThenShadowWhenCopiesExceedLimit() {
        // With the text itself, thickness 2 draws a glyph 21 times and thickness 1 draws it 9 times
        Assertions.assertEquals(2, TextEffects.outlineThickness(2f, 16383 / 21, false));
        Assertions.assertEquals(1, TextEffects.outlineThickness(2f, 16383 / 21 + 1, false));
        Assertions.assertEquals(1, TextEffects.outlineThickness(2f, 16383 / 9, false));
        Assertions.assertEquals(0, TextEffects.outlineThickness(2f, 16383 / 9 + 1, false));
        // A shadow doubles the number of copies
        Assertions.assertEquals(1, TextEffects.outlineThickness(1f, 16383 / 18, true));
        Assertions.assertEquals(0, TextEffects.outlineThickness(1f, 16383 / 18 + 1, true));
        Assertions.assertTrue(TextEffects.fitsShadow(16383 / 2));
        Assertions.assertFalse(TextEffects.fitsShadow(16383 / 2 + 1));
    }

    @Test
    void shouldCountCharactersAndOneUnderlineForEachLine() {
        Assertions.assertEquals(1, TextEffects.glyphCount(List.of("")));
        Assertions.assertEquals(9, TextEffects.glyphCount(List.of("ab\ncd", "ef")));
        Assertions.assertEquals(3, TextEffects.glyphCount(List.of("\uD83D\uDE00")));
    }

    @Test
    void shouldReturnLargestThicknessThatFitsForExtremeThickness() {
        // A glyph is drawn 137 times with thickness 6 and 177 times with thickness 7
        int thickness = Assertions.assertTimeoutPreemptively(Duration.ofSeconds(1),
                () -> TextEffects.outlineThickness(Float.MAX_VALUE, 100, false));

        Assertions.assertEquals(6, thickness);
        Assertions.assertEquals(0, TextEffects.outlineThickness(Float.MAX_VALUE, Long.MAX_VALUE, true));
    }

    @Test
    void shouldGrowAndMoveClipAreaWithinAllowedArea() {
        TextEffects.Area text = new TextEffects.Area(10f, 20f, 60f, 40f);

        Assertions.assertEquals(new TextEffects.Area(8f, 18f, 62f, 42f),
                TextEffects.clipArea(text, 2, 0, 0, ALLOWED));
        Assertions.assertEquals(new TextEffects.Area(13f, 25f, 65f, 47f),
                TextEffects.clipArea(text, 1, 4, 6, ALLOWED));
        Assertions.assertEquals(new TextEffects.Area(0f, 0f, 41f, 17f),
                TextEffects.clipArea(text, 1, -20, -24, ALLOWED));
        Assertions.assertNull(TextEffects.clipArea(text, 1, 100, 0, ALLOWED));
        Assertions.assertNull(TextEffects.clipArea(text, 1, 0, Integer.MIN_VALUE, ALLOWED));
        Assertions.assertNull(TextEffects.clipArea(text, 1, Integer.MAX_VALUE, Integer.MAX_VALUE, ALLOWED));
    }

    @Test
    void shouldKeepPartOfShadowInsideAllowedAreaWhenTextIsPartlyOutside() {
        TextEffects.Area text = new TextEffects.Area(-40f, 90f, 10f, 110f);

        Assertions.assertEquals(new TextEffects.Area(0f, 60f, 40f, 80f),
                TextEffects.clipArea(text, 0, 30, -30, ALLOWED));
    }
}
