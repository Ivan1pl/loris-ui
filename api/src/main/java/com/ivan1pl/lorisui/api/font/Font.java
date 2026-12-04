package com.ivan1pl.lorisui.api.font;

/**
 * A handle to a font that components and styles can use for their text, and that measures text as its backend draws
 * it.
 * <p>
 * Instances are created by the host or backend, typically when the application registers a font file with it, and
 * work only with that backend. Applications do not implement this interface.
 * <p>
 * Measuring: the measuring methods return the size of a text drawn with this font, in the units of component sizes
 * and positions: the width of its widest line and the height of all its lines, where each line break ({@code \n})
 * starts a new line. The text is measured as given, without the wrapping or shortening of a
 * {@link com.ivan1pl.lorisui.api.component.Text.WrapMode Text wrap mode}. They may be called from any thread, also
 * from {@link com.ivan1pl.lorisui.api.screen.LorisScreen#layout() LorisScreen.layout()}, once the backend that created
 * the font has loaded it; when that happens is described by the backend's font type.
 */
public interface Font {
    /**
     * Returns the width of the given text drawn with this font, as described for {@linkplain Font measuring}.
     *
     * @param text the text to measure; must not be null
     * @return the width of the text's widest line
     * @throws NullPointerException  if {@code text} is {@code null}
     * @throws IllegalStateException if the backend that created this font has not loaded it yet
     */
    float measureX(String text);

    /**
     * Returns the height of the given text drawn with this font, as described for {@linkplain Font measuring}.
     *
     * @param text the text to measure; must not be null
     * @return the height of all the text's lines
     * @throws NullPointerException  if {@code text} is {@code null}
     * @throws IllegalStateException if the backend that created this font has not loaded it yet
     */
    float measureY(String text);

    /**
     * Returns the width and the height of the given text drawn with this font, as described for
     * {@linkplain Font measuring}, in one call. The result is written to {@code output} when it is given, so repeated
     * measuring does not allocate an array each time.
     *
     * @param text   the text to measure; must not be null
     * @param output the array to write the width (index {@code 0}) and the height (index {@code 1}) to, with a length
     *               of at least {@code 2}, or {@code null} to return a new array; elements after index {@code 1} are
     *               left unchanged
     * @return {@code output} when it is given, otherwise a new array of length {@code 2}, holding the width at index
     *         {@code 0} and the height at index {@code 1}
     * @throws NullPointerException     if {@code text} is {@code null}
     * @throws IllegalArgumentException if {@code output} is shorter than {@code 2}
     * @throws IllegalStateException    if the backend that created this font has not loaded it yet; {@code output} is
     *                                  left unchanged then
     */
    float[] measure(String text, float[] output);
}
