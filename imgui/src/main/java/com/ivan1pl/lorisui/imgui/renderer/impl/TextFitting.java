package com.ivan1pl.lorisui.imgui.renderer.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

// Fits text into a width, given a function that measures the width of a string. Line breaks in the text are kept:
// both methods return the lines to draw, at least one.
final class TextFitting {
    private static final String ELLIPSIS = "...";

    private TextFitting() {}

    static List<String> ellipsize(String text, float width, ToDoubleFunction<String> textWidth) {
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            lines.add(ellipsizeLine(line, width, textWidth));
        }
        return lines;
    }

    static List<String> wrap(String text, float width, ToDoubleFunction<String> textWidth) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            wrapParagraph(paragraph, width, textWidth, lines);
        }
        return lines;
    }

    private static String ellipsizeLine(String line, float width, ToDoubleFunction<String> textWidth) {
        if (textWidth.applyAsDouble(line) <= width) {
            return line;
        }
        int end = fittingEnd(line, 0, ELLIPSIS, width, textWidth);
        return line.substring(0, end).stripTrailing() + ELLIPSIS;
    }

    private static void wrapParagraph(String paragraph, float width, ToDoubleFunction<String> textWidth,
                                      List<String> lines) {
        if (textWidth.applyAsDouble(paragraph) <= width) {
            lines.add(paragraph);
            return;
        }
        int start = 0;
        while (start < paragraph.length()) {
            int end = lineEnd(paragraph, start, fittingEnd(paragraph, start, "", width, textWidth));
            lines.add(paragraph.substring(start, end));
            start = end;
            while (start < paragraph.length() && Character.isWhitespace(paragraph.charAt(start))) {
                start++;
            }
        }
    }

    // The end of the line that starts at start, where paragraph[start, fitEnd) is the longest part that fits.
    private static int lineEnd(String paragraph, int start, int fitEnd) {
        if (fitEnd == paragraph.length()) {
            return fitEnd;
        }
        int wordEnd = fitEnd;
        while (wordEnd > start && !Character.isWhitespace(paragraph.charAt(wordEnd))) {
            wordEnd--;
        }
        while (wordEnd > start && Character.isWhitespace(paragraph.charAt(wordEnd - 1))) {
            wordEnd--;
        }
        if (wordEnd > start) {
            return wordEnd;
        }
        // Not even the first word fits, so it is broken; a line takes at least one character, so the text advances.
        return Math.max(fitEnd, paragraph.offsetByCodePoints(start, 1));
    }

    // The largest end for which text[start, end) followed by the suffix fits the width, or start when nothing fits.
    private static int fittingEnd(String text, int start, String suffix, float width,
                                  ToDoubleFunction<String> textWidth) {
        // The length is doubled until it no longer fits and the end is then searched for between the last two
        // lengths, so only strings of about the length of one line are measured, however long the text is.
        int step = 1;
        while (start + step < text.length() &&
                textWidth.applyAsDouble(text.substring(start, start + step) + suffix) <= width) {
            step *= 2;
        }
        int low = start + step / 2;
        int high = Math.min(start + step, text.length());
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (textWidth.applyAsDouble(text.substring(start, middle) + suffix) <= width) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        boolean splitsSurrogatePair = low > start && low < text.length() &&
                Character.isSurrogatePair(text.charAt(low - 1), text.charAt(low));
        return splitsSurrogatePair ? low - 1 : low;
    }
}
