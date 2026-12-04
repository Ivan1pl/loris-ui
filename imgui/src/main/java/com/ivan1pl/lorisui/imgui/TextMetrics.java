package com.ivan1pl.lorisui.imgui;

import java.util.Arrays;

// An immutable copy of one font's character advances that measures text without Dear ImGui, so from any thread. It
// repeats ImGui::CalcTextSize for a font drawn at its load size: imgui-java passes strings as modified UTF-8, so every
// UTF-16 char is one character and a NUL or a surrogate becomes U+FFFD; '\n' ends a line and '\r' is skipped; a line
// that ends the text counts only when it has width or is the only line; the width is rounded up to a whole pixel.
final class TextMetrics {
    private static final int PAGE_BITS = 8;
    private static final int PAGE_SIZE = 1 << PAGE_BITS;
    private static final int PAGE_MASK = PAGE_SIZE - 1;
    private static final char INVALID_CHAR = '�';

    private final float lineHeight;
    private final float fallbackAdvance;
    // Pages of 256 characters; a page without a read character is null, and its characters have the fallback advance
    private final float[][] pages = new float[PAGE_SIZE][];

    // Reads the advance of every character in the zero-terminated glyph ranges and of the extra characters, where 0
    // stands for none; every other character has the fallback advance
    TextMetrics(float lineHeight, float fallbackAdvance, short[] glyphRanges, char[] extraChars, Advance advance) {
        this.lineHeight = lineHeight;
        this.fallbackAdvance = fallbackAdvance;
        for (int index = 0; glyphRanges[index] != 0; index += 2) {
            int last = Short.toUnsignedInt(glyphRanges[index + 1]);
            for (int c = Short.toUnsignedInt(glyphRanges[index]); c <= last; c++) {
                read((char) c, advance);
            }
        }
        for (char c : extraChars) {
            if (c != 0) {
                read(c, advance);
            }
        }
    }

    float width(String text) {
        return measure(text, false);
    }

    float height(String text) {
        return measure(text, true);
    }

    private void read(char c, Advance advance) {
        float[] page = pages[c >>> PAGE_BITS];
        if (page == null) {
            page = new float[PAGE_SIZE];
            Arrays.fill(page, fallbackAdvance);
            pages[c >>> PAGE_BITS] = page;
        }
        page[c & PAGE_MASK] = advance.of(c);
    }

    private float measure(String text, boolean height) {
        float width = 0f;
        float totalHeight = 0f;
        float lineWidth = 0f;
        for (int index = 0; index < text.length(); index++) {
            char c = text.charAt(index);
            if (c == '\n') {
                width = Math.max(width, lineWidth);
                totalHeight += lineHeight;
                lineWidth = 0f;
            } else if (c != '\r') {
                lineWidth += advance(c);
            }
        }
        width = Math.max(width, lineWidth);
        if (lineWidth > 0f || totalHeight == 0f) {
            totalHeight += lineHeight;
        }
        return height ? totalHeight : (int) (width + 0.99999f);
    }

    private float advance(char c) {
        char shown = c == 0 || Character.isSurrogate(c) ? INVALID_CHAR : c;
        float[] page = pages[shown >>> PAGE_BITS];
        return page != null ? page[shown & PAGE_MASK] : fallbackAdvance;
    }

    @FunctionalInterface
    interface Advance {
        float of(char c);
    }
}
