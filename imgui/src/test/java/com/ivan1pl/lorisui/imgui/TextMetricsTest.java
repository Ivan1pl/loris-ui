package com.ivan1pl.lorisui.imgui;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class TextMetricsTest {
    private static final float LINE_HEIGHT = 16f;
    private static final float FALLBACK_ADVANCE = 5f;
    private static final short[] RANGES = { 0x0020, 0x007E, 0 };

    // Advances in quarter pixels, so sums are exact: 'a' is 2.25, 'b' is 3.5, other characters are 1.25
    private static float advance(char c) {
        return switch (c) {
            case 'a' -> 2.25f;
            case 'b' -> 3.5f;
            case '�' -> 7f;
            default -> 1.25f;
        };
    }

    private static TextMetrics metrics(char... extraChars) {
        return new TextMetrics(LINE_HEIGHT, FALLBACK_ADVANCE, RANGES, extraChars, TextMetricsTest::advance);
    }

    @Test
    void shouldRoundWidthUpToWholePixel() {
        TextMetrics metrics = metrics();

        Assertions.assertEquals(6f, metrics.width("ab"), 1e-6f);
        Assertions.assertEquals(9f, metrics.width("aaaa"), 1e-6f);
        Assertions.assertEquals(LINE_HEIGHT, metrics.height("ab"), 1e-6f);
    }

    @Test
    void shouldMeasureEmptyTextAsOneEmptyLine() {
        TextMetrics metrics = metrics();

        Assertions.assertEquals(0f, metrics.width(""), 1e-6f);
        Assertions.assertEquals(LINE_HEIGHT, metrics.height(""), 1e-6f);
    }

    @Test
    void shouldMeasureWidestLineAndAllLines() {
        TextMetrics metrics = metrics();

        Assertions.assertEquals(11f, metrics.width("a\nbbb\nab"), 1e-6f);
        Assertions.assertEquals(3 * LINE_HEIGHT, metrics.height("a\nbbb\nab"), 1e-6f);
    }

    @Test
    void shouldNotCountEmptyLineAfterTrailingLineBreak() {
        TextMetrics metrics = metrics();

        Assertions.assertEquals(LINE_HEIGHT, metrics.height("ab\n"), 1e-6f);
        Assertions.assertEquals(2 * LINE_HEIGHT, metrics.height("ab\n\n"), 1e-6f);
        Assertions.assertEquals(LINE_HEIGHT, metrics.height("\n"), 1e-6f);
        Assertions.assertEquals(2 * LINE_HEIGHT, metrics.height("\nab"), 1e-6f);
    }

    @Test
    void shouldSkipCarriageReturns() {
        TextMetrics metrics = metrics();

        Assertions.assertEquals(metrics.width("ab"), metrics.width("a\rb\r"), 1e-6f);
        Assertions.assertEquals(2 * LINE_HEIGHT, metrics.height("a\r\nb"), 1e-6f);
    }

    @Test
    void shouldUseFallbackAdvanceOutsideRangesAndExtraChars() {
        TextMetrics metrics = metrics('\t');

        Assertions.assertEquals(5f, metrics.width("é"), 1e-6f);
        Assertions.assertEquals(5f, metrics.width("一"), 1e-6f);
        Assertions.assertEquals(2f, metrics.width("\t"), 1e-6f);
    }

    @Test
    void shouldMeasureNulAndEverySurrogateAsReplacementCharacter() {
        TextMetrics withReplacement = metrics('�');
        TextMetrics withoutReplacement = metrics();

        Assertions.assertEquals(7f, withReplacement.width("\0"), 1e-6f);
        Assertions.assertEquals(14f, withReplacement.width("😀"), 1e-6f);
        Assertions.assertEquals(7f, withReplacement.width("\uDE00"), 1e-6f);
        Assertions.assertEquals(10f, withoutReplacement.width("😀"), 1e-6f);
    }

    @Test
    void shouldReadEachCharacterOfRangesAndExtraCharsAndSkipZero() {
        List<Character> read = new ArrayList<>();

        short[] ranges = { 0x0041, 0x0043, (short) 0xFF01, (short) 0xFF02, 0 };

        new TextMetrics(LINE_HEIGHT, FALLBACK_ADVANCE, ranges, new char[] { '\t', 0 }, c -> {
            read.add(c);
            return 1f;
        });

        Assertions.assertEquals(List.of('A', 'B', 'C', '！', '＂', '\t'), read);
    }
}
