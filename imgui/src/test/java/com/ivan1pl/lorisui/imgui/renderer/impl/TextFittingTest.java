package com.ivan1pl.lorisui.imgui.renderer.impl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.ToDoubleFunction;

class TextFittingTest {
    private static final ToDoubleFunction<String> TEN_PER_CHAR = text -> text.length() * 10.0;

    @Test
    void shouldKeepTextOnOneLineWhenItFitsWhileWrapping() {
        Assertions.assertEquals(List.of("aaa bbb"), TextFitting.wrap("aaa bbb", 70f, TEN_PER_CHAR));
    }

    @Test
    void shouldBreakAfterLastWordThatFits() {
        Assertions.assertEquals(List.of("aaa bbb", "ccc dd", "eee"),
                TextFitting.wrap("aaa bbb ccc dd eee", 75f, TEN_PER_CHAR));
    }

    @Test
    void shouldBreakInsideWordWhenFirstWordOfLineDoesNotFit() {
        Assertions.assertEquals(List.of("abcd", "efgh", "ij"), TextFitting.wrap("abcdefghij", 40f, TEN_PER_CHAR));
    }

    @Test
    void shouldMoveTooLongWordToNextLineBeforeBreakingIt() {
        Assertions.assertEquals(List.of("aa", "bbbbbb", "bb cc"),
                TextFitting.wrap("aa bbbbbbbb cc", 60f, TEN_PER_CHAR));
    }

    @Test
    void shouldDropWhitespaceAtBreakAndKeepItInsideLine() {
        Assertions.assertEquals(List.of("a  b", "ccc"), TextFitting.wrap("a  b   ccc  ", 40f, TEN_PER_CHAR));
    }

    @Test
    void shouldKeepIndentationWhenBreakingIndentedWord() {
        Assertions.assertEquals(List.of("  ab", "cdef"), TextFitting.wrap("  abcdef", 40f, TEN_PER_CHAR));
    }

    @Test
    void shouldKeepLineBreaksOfTextWhileWrapping() {
        Assertions.assertEquals(List.of("aaa", "", "bbb", "ccc", ""),
                TextFitting.wrap("aaa\n\nbbb ccc\n", 50f, TEN_PER_CHAR));
    }

    @Test
    void shouldPutOneCharacterOnEachLineWhenNoCharacterFits() {
        Assertions.assertEquals(List.of("a", "b", "c"), TextFitting.wrap("abc", 5f, TEN_PER_CHAR));
    }

    @Test
    void shouldNotSplitSurrogatePairWhileWrapping() {
        String emoji = "\uD83D\uDE00";

        Assertions.assertEquals(List.of(emoji, emoji), TextFitting.wrap(emoji + emoji, 30f, TEN_PER_CHAR));
    }

    @Test
    void shouldWrapLongTextIntoLinesThatFit() {
        String text = "word ".repeat(200).stripTrailing();

        List<String> lines = TextFitting.wrap(text, 240f, TEN_PER_CHAR);

        Assertions.assertEquals(40, lines.size());
        Assertions.assertEquals(text, String.join(" ", lines));
        for (String line : lines) {
            Assertions.assertEquals("word word word word word", line);
        }
    }

    @Test
    void shouldKeepLineWhenItFitsWhileEllipsizing() {
        Assertions.assertEquals(List.of("abcdefg"), TextFitting.ellipsize("abcdefg", 70f, TEN_PER_CHAR));
    }

    @Test
    void shouldEndTooLongLineWithThreeDots() {
        Assertions.assertEquals(List.of("abcd..."), TextFitting.ellipsize("abcdefghij", 70f, TEN_PER_CHAR));
    }

    @Test
    void shouldDropWhitespaceBeforeThreeDots() {
        Assertions.assertEquals(List.of("abc..."), TextFitting.ellipsize("abc defgh", 70f, TEN_PER_CHAR));
    }

    @Test
    void shouldEllipsizeEachLineOfTextSeparately() {
        Assertions.assertEquals(List.of("abcd...", "", "abc"),
                TextFitting.ellipsize("abcdefghij\n\nabc", 70f, TEN_PER_CHAR));
    }

    @Test
    void shouldReturnOnlyThreeDotsWhenNoCharacterFitsBeforeThem() {
        Assertions.assertEquals(List.of("..."), TextFitting.ellipsize("abcdefghij", 20f, TEN_PER_CHAR));
    }

    @Test
    void shouldNotSplitSurrogatePairWhileEllipsizing() {
        String emoji = "\uD83D\uDE00";

        Assertions.assertEquals(List.of(emoji + "..."),
                TextFitting.ellipsize(emoji.repeat(4), 60f, TEN_PER_CHAR));
    }
}
