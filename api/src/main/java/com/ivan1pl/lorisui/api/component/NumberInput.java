package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.component.style.TextInputStyle;
import com.ivan1pl.lorisui.api.font.Font;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * An input field for an integer value.
 * <p>
 * The field is bound to the application state through a getter and a setter. It displays the value returned by the
 * getter, and passes edited text to {@link #validateInput(String)}, which parses it, clamps it to the minimum and
 * maximum values and hands the result to the setter. Each change the user makes to the text is reported to the edit
 * action before the text is committed, as described for {@link Builder#editAction(EditAction)}. Ending the editing
 * with Enter submits the input field, as described for {@link Builder#submitAction(Runnable)}.
 * <p>
 * A disabled input field is drawn dimmed, with its {@linkplain #getDisabledStyle() disabled style} when one is
 * set. It ignores pointer and keyboard input and is skipped by keyboard navigation; an input field that is
 * disabled while it is being edited stops being edited at once. Programmatic changes are not affected:
 * {@link #validateInput(String)} and the bound getter and setter keep working while the input field is disabled.
 * <p>
 * An input field is {@link Focusable}: an application can read whether it has the focus, request the focus for it
 * and run an action when the focus changes. Create instances with {@link #builder()}.
 */
public class NumberInput implements Focusable {
    private final Supplier<Integer> minValue;
    private final Supplier<Integer> maxValue;
    private final Supplier<Integer> valueGetter;
    private final Consumer<Integer> valueSetter;
    private final int width;
    private final Font font;
    private final TextInputStyle style;
    private final Supplier<Boolean> enabled;
    private final TextInputStyle disabledStyle;
    private final EditAction editAction;
    private final Runnable submitAction;
    private final FocusAction focusAction;
    private final FocusState focusState = new FocusState();

    private NumberInput(Supplier<Integer> minValue, Supplier<Integer> maxValue, Supplier<Integer> valueGetter,
                        Consumer<Integer> valueSetter, int width, Font font, TextInputStyle style,
                        Supplier<Boolean> enabled, TextInputStyle disabledStyle, EditAction editAction,
                        Runnable submitAction, FocusAction focusAction) {
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.valueGetter = valueGetter;
        this.valueSetter = valueSetter;
        this.width = width;
        this.font = font;
        this.style = style;
        this.enabled = enabled;
        this.disabledStyle = disabledStyle;
        this.editAction = editAction;
        this.submitAction = submitAction;
        this.focusAction = focusAction;
    }

    /**
     * Returns the bound value as text to display, evaluated on each call.
     *
     * @return the decimal representation of the bound value, or {@code ""} when the bound getter yields {@code null}
     */
    public String getValue() {
        Integer value = valueGetter.get();
        return value == null ? "" : Integer.toString(value);
    }

    /**
     * Returns the width of the input field.
     *
     * @return the width in pixels, or 0 to keep the toolkit default
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the font used to draw the input field.
     *
     * @return the font, or {@code null} to keep the toolkit default
     */
    public Font getFont() {
        return font;
    }

    /**
     * Returns the style of the input field.
     *
     * @return the style; never {@code null}
     */
    public TextInputStyle getStyle() {
        return style;
    }

    /**
     * Returns the style used while the input field is disabled.
     *
     * @return the disabled style, or {@code null} when unset, in which case the style is used
     */
    public TextInputStyle getDisabledStyle() {
        return disabledStyle;
    }

    /**
     * Returns whether the input field currently accepts pointer and keyboard input and can take the focus,
     * evaluated on each call.
     *
     * @return {@code true} when the input field is enabled
     */
    @Override
    public boolean isEnabled() {
        return enabled.get();
    }

    @Override
    public boolean isFocused() {
        return focusState.isFocused();
    }

    @Override
    public void setFocused(boolean focused) {
        focusState.setFocused(focused);
    }

    @Override
    public boolean requestsFocus() {
        return focusState.requestsFocus();
    }

    @Override
    public void setRequestsFocus(boolean requestsFocus) {
        focusState.setRequestsFocus(requestsFocus);
    }

    @Override
    public long getFocusRequestTime() {
        return focusState.getFocusRequestTime();
    }

    @Override
    public void focusChanged(boolean focused) {
        focusAction.focusChanged(focused);
    }

    /**
     * Runs the input field's edit action if the input field is currently {@link #isEnabled() enabled}; does nothing
     * otherwise. Backends call this when the text shown in the input field changes as described for
     * {@link Builder#editAction(EditAction)}. Applications may call it on the host's UI thread to run the edit action;
     * it changes neither the text shown in the input field nor the bound value.
     *
     * @param text the text the input field shows, neither parsed nor committed; must not be null
     * @throws NullPointerException if {@code text} is {@code null}
     */
    public void edit(String text) {
        Objects.requireNonNull(text, "text");
        if (isEnabled()) {
            editAction.edit(text);
        }
    }

    /**
     * Runs the input field's submit action if the input field is currently {@link #isEnabled() enabled}; does nothing
     * otherwise. Backends call this when the user submits the input field as described for
     * {@link Builder#submitAction(Runnable)}, after committing the edited text. Applications may call it on the host's
     * UI thread to run the submit action; it does not commit text that is being edited.
     */
    public void submit() {
        if (isEnabled()) {
            submitAction.run();
        }
    }

    /**
     * Commits edited text to the bound setter. The text is parsed as a decimal integer and clamped to the current
     * minimum and maximum values; text that is not a valid integer is ignored and the setter is not invoked.
     *
     * @param value the edited text; must not be null
     */
    public void validateInput(String value) {
        try {
            int numericValue = Integer.parseInt(value);
            if (numericValue < minValue.get()) {
                numericValue = minValue.get();
            }
            if (numericValue > maxValue.get()) {
                numericValue = maxValue.get();
            }
            valueSetter.accept(numericValue);
        } catch (NumberFormatException ignored) {
        }
    }

    /**
     * Creates a builder for a number input.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Action run when the user changes the text of an enabled number input. Set it with
     * {@link Builder#editAction(EditAction)}.
     */
    @FunctionalInterface
    public interface EditAction {
        /**
         * Handles a change of the text shown in the input field.
         *
         * @param text the text the input field shows, neither parsed nor committed, so it may be empty, not a valid
         *             integer or outside the minimum and maximum values; never {@code null}
         */
        void edit(String text);
    }

    /**
     * Builder for {@link NumberInput}, obtained from {@link NumberInput#builder()}.
     * <p>
     * The value bindings are required: call {@link #value(Supplier, Consumer)} before {@link #build()}. Unless set,
     * the minimum value is 0, the maximum value is {@link Integer#MAX_VALUE}, the width, font and style keep the
     * toolkit defaults, the input field is enabled and has no disabled style, and editing, submitting or a change of
     * the focus does nothing.
     */
    public static class Builder {
        private Supplier<Integer> minValue = () -> 0;
        private Supplier<Integer> maxValue = () -> Integer.MAX_VALUE;
        private Supplier<Integer> valueGetter;
        private Consumer<Integer> valueSetter;
        private int width;
        private Font font;
        private TextInputStyle style = TextInputStyle.builder().build();
        private Supplier<Boolean> enabled = () -> true;
        private TextInputStyle disabledStyle = null;
        private EditAction editAction = _ -> {};
        private Runnable submitAction = () -> {};
        private FocusAction focusAction = _ -> {};

        private Builder() {}

        /**
         * Sets a constant minimum value. The default is 0.
         *
         * @param minValue the smallest value passed to the setter
         * @return this builder
         */
        public Builder minValue(int minValue) {
            return minValue(() -> minValue);
        }

        /**
         * Sets a dynamic minimum value, evaluated each time edited text is committed.
         *
         * @param minValue supplier of the smallest value passed to the setter; must not be null and must not return
         *                 {@code null}
         * @return this builder
         * @throws NullPointerException if {@code minValue} is null
         */
        public Builder minValue(Supplier<Integer> minValue) {
            this.minValue = Objects.requireNonNull(minValue, "minValue");
            return this;
        }

        /**
         * Sets a constant maximum value. The default is {@link Integer#MAX_VALUE}.
         *
         * @param maxValue the largest value passed to the setter
         * @return this builder
         */
        public Builder maxValue(int maxValue) {
            return maxValue(() -> maxValue);
        }

        /**
         * Sets a dynamic maximum value, evaluated each time edited text is committed.
         *
         * @param maxValue supplier of the largest value passed to the setter; must not be null and must not return
         *                 {@code null}
         * @return this builder
         * @throws NullPointerException if {@code maxValue} is null
         */
        public Builder maxValue(Supplier<Integer> maxValue) {
            this.maxValue = Objects.requireNonNull(maxValue, "maxValue");
            return this;
        }

        /**
         * Binds the input field to a value. Required.
         *
         * @param getter supplier of the displayed value, evaluated each time the field is drawn; must not be null.
         *               A {@code null} result is displayed as an empty field.
         * @param setter receiver of each committed value, already clamped to the minimum and maximum values; must not
         *               be null
         * @return this builder
         * @throws NullPointerException if {@code getter} or {@code setter} is null
         */
        public Builder value(Supplier<Integer> getter, Consumer<Integer> setter) {
            this.valueGetter = Objects.requireNonNull(getter, "getter");
            this.valueSetter = Objects.requireNonNull(setter, "setter");
            return this;
        }

        /**
         * Sets the width of the input field. The default is 0, which keeps the toolkit default.
         *
         * @param width the width in pixels, or 0 to keep the toolkit default
         * @return this builder
         */
        public Builder width(int width) {
            this.width = width;
            return this;
        }

        /**
         * Sets the font used to draw the input field.
         *
         * @param font the font, or {@code null} to keep the toolkit default
         * @return this builder
         */
        public Builder font(Font font) {
            this.font = font;
            return this;
        }

        /**
         * Sets the style of the input field. The default style keeps the toolkit defaults.
         *
         * @param style the style; must not be null
         * @return this builder
         * @throws NullPointerException if {@code style} is null
         */
        public Builder style(TextInputStyle style) {
            this.style = Objects.requireNonNull(style, "style");
            return this;
        }

        /**
         * Sets whether the input field accepts pointer and keyboard input and can take the focus. Defaults to
         * {@code true}.
         *
         * @param enabled {@code true} to enable the input field
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            return enabled(() -> enabled);
        }

        /**
         * Sets whether the input field accepts pointer and keyboard input and can take the focus from a supplier,
         * evaluated each time the input field is drawn.
         *
         * @param enabled supplies whether the input field is enabled; must not be null and must not return
         *                {@code null}
         * @return this builder
         * @throws NullPointerException if {@code enabled} is {@code null}
         */
        public Builder enabled(Supplier<Boolean> enabled) {
            this.enabled = Objects.requireNonNull(enabled, "enabled");
            return this;
        }

        /**
         * Sets the style used while the input field is disabled. By default no disabled style is set and the style
         * is used.
         *
         * @param disabledStyle the disabled style, or {@code null} to use the style
         * @return this builder
         */
        public Builder disabledStyle(TextInputStyle disabledStyle) {
            this.disabledStyle = disabledStyle;
            return this;
        }

        /**
         * Sets the action run with the text shown in the enabled input field each time the user changes that text.
         * The text is passed as the user entered it: it is not parsed or clamped to the minimum and maximum values,
         * and it is not committed, which {@link NumberInput#validateInput(String)} does when the editing ends. The
         * action also runs, with the text the input field shows then, when the editing is canceled and when committing
         * clamps the value or ignores text that is not a valid integer. It does not run when only the bound value
         * changes. It runs on the host's UI thread. An exception thrown by the action propagates to the caller of the
         * host's render call. By default editing does nothing.
         *
         * @param editAction the edit action; must not be null
         * @return this builder
         * @throws NullPointerException if {@code editAction} is {@code null}
         */
        public Builder editAction(EditAction editAction) {
            this.editAction = Objects.requireNonNull(editAction, "editAction");
            return this;
        }

        /**
         * Sets the action run when the user ends the editing of the enabled input field with Enter, or Enter on the
         * numeric keypad, also while holding Shift or Ctrl, and also when the key repeats while held. Enter with Alt or
         * Super never submits the input field, and neither does Space. The action also runs when the text was not
         * changed or is not a valid integer, and while keyboard navigation is disabled. Before it runs, the edited text
         * is committed through the bound setter as for {@link NumberInput#validateInput(String)}, so text that is not a
         * valid integer leaves the bound value unchanged, and the input field is no longer being edited. It runs on the
         * host's UI thread. An exception thrown by the action propagates to the caller of the host's render call. By
         * default submitting does nothing.
         *
         * @param submitAction the submit action; must not be null
         * @return this builder
         * @throws NullPointerException if {@code submitAction} is {@code null}
         */
        public Builder submitAction(Runnable submitAction) {
            this.submitAction = Objects.requireNonNull(submitAction, "submitAction");
            return this;
        }

        /**
         * Sets the action run with {@code true} when the input field gains the focus and with {@code false} when it
         * loses it, as described for {@link Focusable}. It runs on the host's UI thread. An exception thrown by the
         * focus action propagates to the caller of the host's render call. By default a change of the focus does
         * nothing.
         *
         * @param focusAction the focus action; must not be null
         * @return this builder
         * @throws NullPointerException if {@code focusAction} is {@code null}
         */
        public Builder focusAction(FocusAction focusAction) {
            this.focusAction = Objects.requireNonNull(focusAction, "focusAction");
            return this;
        }

        /**
         * Builds the number input. Unless set, the minimum value is 0 and the maximum value is
         * {@link Integer#MAX_VALUE}.
         *
         * @return a new {@link NumberInput}
         * @throws NullPointerException if {@code value(...)} was never called
         */
        public NumberInput build() {
            return new NumberInput(minValue, maxValue, Objects.requireNonNull(valueGetter, "valueGetter"),
                    Objects.requireNonNull(valueSetter, "valueSetter"), width, font, style, enabled, disabledStyle,
                    editAction, submitAction, focusAction);
        }
    }
}
