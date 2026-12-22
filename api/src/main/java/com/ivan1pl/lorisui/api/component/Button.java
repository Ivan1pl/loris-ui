package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.component.style.Style;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.core.IntBiFunction;

import java.util.List;
import java.util.Objects;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;

/**
 * A panel that runs an action when the user clicks it.
 *
 * <p>A button is a {@link Panel}: its content, for example a {@link Text} label, is laid out like a panel's, and it
 * supports the same position, size, padding, background, opacity, tooltip and style settings. In addition, a button can
 * show a different background while the pointer is over it (hovered), while it is being pressed (active) and while it
 * is disabled; each of these falls back to the base background when unset. A disabled button ignores clicks. While
 * another control holds the pointer, for example while a scroll bar is being dragged, the button does not accept the
 * press that begins a click.
 *
 * <p>A button runs its hover action as described for {@link Panel}, also while it is disabled. Besides while the
 * pointer is over it, a button counts as hovered while it is drawn with keyboard focus, which only an enabled button
 * is, and while a press that began on it is held, even with the pointer off the button. Its hover action
 * therefore also runs with {@code true} when it gains keyboard focus or is enabled again while it keeps keyboard
 * focus, and with {@code false} when it loses keyboard focus or is disabled while it has it, unless the pointer
 * still hovers it. When the hover action throws, a click completed in the same frame is not run.
 *
 * <p>With {@linkplain com.ivan1pl.lorisui.api.backend.Backend keyboard navigation}, an enabled button that has
 * keyboard focus is drawn with its hovered background, and the activation key clicks it. A button is
 * {@link Focusable}: an application can read whether it has the focus, request the focus for it and run an action
 * when the focus changes.
 *
 * <p>Create a button with {@link #buttonBuilder(String)} or {@link #buttonBuilder(Supplier)}. Its ID follows the
 * same rules as a {@link Panel} ID.
 */
public class Button extends Panel implements Focusable {
    private final Supplier<Background> activeBackground;
    private final Supplier<Background> hoveredBackground;
    private final Supplier<Background> disabledBackground;
    private final Supplier<Boolean> enabled;
    private final Runnable action;
    private final FocusAction focusAction;
    private final FocusState focusState = new FocusState();

    private Button(Supplier<String> id, IntBinaryOperator x, IntBinaryOperator y, IntBinaryOperator width,
                   IntBinaryOperator height, Layout layout, Supplier<Background> background, Supplier<Float> opacity,
                   Supplier<Boolean> open, List<IntBiFunction<Component>> content, List<Style> styles,
                   Supplier<Panel> tooltip,
                   ScrollDirection scrollDirection, boolean grabsMouseWheel, Supplier<Float> scrollSpeed,
                   boolean ignoreMouseInput, int paddingTop, int paddingBottom, int paddingLeft,
                   int paddingRight, HoverAction hoverAction,
                   Supplier<Background> activeBackground, Supplier<Background> hoveredBackground,
                   Supplier<Background> disabledBackground, Supplier<Boolean> enabled, Runnable action,
                   FocusAction focusAction) {
        super(id, x, y, width, height, layout, background, opacity, open, content, styles, tooltip, scrollDirection,
                grabsMouseWheel, scrollSpeed, ignoreMouseInput, paddingTop, paddingBottom, paddingLeft, paddingRight,
                hoverAction);
        this.activeBackground = activeBackground;
        this.hoveredBackground = hoveredBackground;
        this.disabledBackground = disabledBackground;
        this.enabled = enabled;
        this.action = action;
        this.focusAction = focusAction;
    }

    /**
     * Returns the background shown while the button is being pressed, evaluated on each call.
     *
     * @return the active background, or {@code null} when unset, in which case the hovered or base background is
     *         used
     */
    public Background getActiveBackground() {
        return activeBackground.get();
    }

    /**
     * Returns the background shown while the pointer is over the button, evaluated on each call.
     *
     * @return the hovered background, or {@code null} when unset, in which case the base background is used
     */
    public Background getHoveredBackground() {
        return hoveredBackground.get();
    }

    /**
     * Returns the background shown while the button is disabled, evaluated on each call.
     *
     * @return the disabled background, or {@code null} when unset, in which case the base background is used
     */
    public Background getDisabledBackground() {
        return disabledBackground.get();
    }

    /**
     * Returns whether the button currently accepts clicks and can take the focus, evaluated on each call.
     *
     * @return {@code true} when the button is enabled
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
     * Runs the button's action if the button is currently {@link #isEnabled() enabled}; does nothing otherwise.
     * Backends call this when the user clicks the button or presses the activation key while the button has keyboard
     * focus. Applications may call it on the host's UI thread to trigger the action as if the button had been clicked.
     */
    public void click() {
        if (isEnabled()) {
            action.run();
        }
    }

    /**
     * Resolves the background to draw for the given interaction state, evaluated on each call. When the button is
     * disabled, the disabled background is used; otherwise the active background takes priority over the hovered one.
     * Any state background that is unset falls back to the base {@link #getBackground() background}.
     *
     * @param hovered whether the pointer is over the button
     * @param active  whether the button is being pressed
     * @return the background for the state, or {@code null} when neither the state nor the base background is set
     */
    public Background getBackground(boolean hovered, boolean active) {
        if (!isEnabled()) {
            Background disabled = getDisabledBackground();
            return disabled == null ? getBackground() : disabled;
        }
        Background background = null;
        if (active) {
            background = getActiveBackground();
        }
        if (hovered && background == null) {
            background = getHoveredBackground();
        }
        return background == null ? getBackground() : background;
    }

    /**
     * Returns a new builder for a button with a fixed ID.
     *
     * @param id the button ID, a stable key unique among the button's siblings; must not be null
     * @return a new button builder
     * @throws NullPointerException if {@code id} is {@code null}
     */
    public static Builder buttonBuilder(String id) {
        Objects.requireNonNull(id, "id");
        return new Builder(() -> id);
    }

    /**
     * Returns a new builder for a button whose ID is supplied by a function, evaluated each time the ID is read.
     *
     * @param id supplies the button ID, which must stay stable and unique among the button's siblings; must not be
     *           null
     * @return a new button builder
     * @throws NullPointerException if {@code id} is {@code null}
     */
    public static Builder buttonBuilder(Supplier<String> id) {
        return new Builder(id);
    }

    /**
     * Builds a {@link Button}. Obtain one with {@link Button#buttonBuilder(String)} or
     * {@link Button#buttonBuilder(Supplier)}.
     *
     * <p>{@link #size(int, int) size(...)} is required and is checked by {@link #build()}. All other properties are
     * optional and default as for a {@link Panel.Builder}; in addition the button has no hovered, active or disabled
     * background, is enabled and does nothing when clicked or when its focus changes.
     */
    public static class Builder extends BaseBuilder<Button, Builder> {
        private Supplier<Background> activeBackground = () -> null;
        private Supplier<Background> hoveredBackground = () -> null;
        private Supplier<Background> disabledBackground = () -> null;
        private Supplier<Boolean> enabled = () -> true;
        private Runnable action = () -> {};
        private FocusAction focusAction = _ -> {};

        private Builder(Supplier<String> id) {
            super(id);
        }

        /**
         * Sets the active background, shown while the button is being pressed, to an image.
         *
         * @param image     class-path resource name of the image, located as described in
         *                  {@link Background#image(String, ImageMode)}; must not be null
         * @param imageMode how the image is fitted to the button; must not be null
         * @return this builder
         * @throws NullPointerException if {@code image} or {@code imageMode} is {@code null}
         */
        public Builder activeBackgroundImage(String image, ImageMode imageMode) {
            return activeBackground(Background.image(image, imageMode));
        }

        /**
         * Sets the active background, shown while the button is being pressed, to a solid color.
         *
         * @param color the fill color, or {@code null} to use the hovered or base background
         * @return this builder
         */
        public Builder activeBackgroundColor(Color color) {
            return activeBackgroundColor(() -> color);
        }

        /**
         * Sets the active background to a solid color from a supplier, evaluated each time the button is drawn.
         *
         * @param color supplies the fill color, or {@code null} to use the hovered or base background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code color} is {@code null}
         */
        public Builder activeBackgroundColor(Supplier<Color> color) {
            return activeBackground(colorBackground(Objects.requireNonNull(color, "color")));
        }

        /**
         * Sets the active background, shown while the button is being pressed.
         *
         * @param background the background, or {@code null} to use the hovered or base background
         * @return this builder
         */
        public Builder activeBackground(Background background) {
            return activeBackground(() -> background);
        }

        /**
         * Sets the active background from a supplier, evaluated each time the button is drawn.
         *
         * @param background supplies the background, or {@code null} to use the hovered or base background; must not
         *                   be null
         * @return this builder
         * @throws NullPointerException if {@code background} is {@code null}
         */
        public Builder activeBackground(Supplier<Background> background) {
            this.activeBackground = Objects.requireNonNull(background, "background");
            return this;
        }

        /**
         * Sets the hovered background, shown while the pointer is over the button, to an image.
         *
         * @param image     class-path resource name of the image, located as described in
         *                  {@link Background#image(String, ImageMode)}; must not be null
         * @param imageMode how the image is fitted to the button; must not be null
         * @return this builder
         * @throws NullPointerException if {@code image} or {@code imageMode} is {@code null}
         */
        public Builder hoveredBackgroundImage(String image, ImageMode imageMode) {
            return hoveredBackground(Background.image(image, imageMode));
        }

        /**
         * Sets the hovered background, shown while the pointer is over the button, to a solid color.
         *
         * @param color the fill color, or {@code null} to use the base background
         * @return this builder
         */
        public Builder hoveredBackgroundColor(Color color) {
            return hoveredBackgroundColor(() -> color);
        }

        /**
         * Sets the hovered background to a solid color from a supplier, evaluated each time the button is drawn.
         *
         * @param color supplies the fill color, or {@code null} to use the base background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code color} is {@code null}
         */
        public Builder hoveredBackgroundColor(Supplier<Color> color) {
            return hoveredBackground(colorBackground(Objects.requireNonNull(color, "color")));
        }

        /**
         * Sets the hovered background, shown while the pointer is over the button.
         *
         * @param background the background, or {@code null} to use the base background
         * @return this builder
         */
        public Builder hoveredBackground(Background background) {
            return hoveredBackground(() -> background);
        }

        /**
         * Sets the hovered background from a supplier, evaluated each time the button is drawn.
         *
         * @param background supplies the background, or {@code null} to use the base background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code background} is {@code null}
         */
        public Builder hoveredBackground(Supplier<Background> background) {
            this.hoveredBackground = Objects.requireNonNull(background, "background");
            return this;
        }

        /**
         * Sets the disabled background, shown while the button is disabled, to an image.
         *
         * @param image     class-path resource name of the image, located as described in
         *                  {@link Background#image(String, ImageMode)}; must not be null
         * @param imageMode how the image is fitted to the button; must not be null
         * @return this builder
         * @throws NullPointerException if {@code image} or {@code imageMode} is {@code null}
         */
        public Builder disabledBackgroundImage(String image, ImageMode imageMode) {
            return disabledBackground(Background.image(image, imageMode));
        }

        /**
         * Sets the disabled background, shown while the button is disabled, to a solid color.
         *
         * @param color the fill color, or {@code null} to use the base background
         * @return this builder
         */
        public Builder disabledBackgroundColor(Color color) {
            return disabledBackgroundColor(() -> color);
        }

        /**
         * Sets the disabled background to a solid color from a supplier, evaluated each time the button is drawn.
         *
         * @param color supplies the fill color, or {@code null} to use the base background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code color} is {@code null}
         */
        public Builder disabledBackgroundColor(Supplier<Color> color) {
            return disabledBackground(colorBackground(Objects.requireNonNull(color, "color")));
        }

        /**
         * Sets the disabled background, shown while the button is disabled.
         *
         * @param background the background, or {@code null} to use the base background
         * @return this builder
         */
        public Builder disabledBackground(Background background) {
            return disabledBackground(() -> background);
        }

        /**
         * Sets the disabled background from a supplier, evaluated each time the button is drawn.
         *
         * @param background supplies the background, or {@code null} to use the base background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code background} is {@code null}
         */
        public Builder disabledBackground(Supplier<Background> background) {
            this.disabledBackground = Objects.requireNonNull(background, "background");
            return this;
        }

        /**
         * Sets whether the button accepts clicks. Defaults to {@code true}.
         *
         * @param enabled {@code true} to enable the button
         * @return this builder
         */
        public Builder enabled(boolean enabled) {
            return enabled(() -> enabled);
        }

        /**
         * Sets whether the button accepts clicks from a supplier, evaluated each time the button is drawn or
         * clicked.
         *
         * @param enabled supplies whether the button is enabled; must not be null and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code enabled} is {@code null}
         */
        public Builder enabled(Supplier<Boolean> enabled) {
            this.enabled = Objects.requireNonNull(enabled, "enabled");
            return this;
        }

        /**
         * Sets the action run when the user clicks the enabled button or presses the activation key while the button
         * has keyboard focus. It runs on the host's UI thread. An exception thrown by the action propagates to the
         * caller of the host's render call. By default clicking does nothing.
         *
         * @param action the action; must not be null
         * @return this builder
         * @throws NullPointerException if {@code action} is {@code null}
         */
        public Builder action(Runnable action) {
            this.action = Objects.requireNonNull(action, "action");
            return this;
        }

        /**
         * Sets the action run with {@code true} when the button gains the focus and with {@code false} when it loses
         * it, as described for {@link Focusable}. It runs on the host's UI thread. An exception thrown by the focus
         * action propagates to the caller of the host's render call. By default a change of the focus does nothing.
         *
         * @param focusAction the focus action; must not be null
         * @return this builder
         * @throws NullPointerException if {@code focusAction} is {@code null}
         */
        public Builder focusAction(FocusAction focusAction) {
            this.focusAction = Objects.requireNonNull(focusAction, "focusAction");
            return this;
        }

        @Override
        public Button build() {
            return doBuild((id, x, y, width, height, layout, background, opacity, open, content, styles, tooltip,
                            scrollDirection, grabsMouseWheel, scrollSpeed, ignoreMouseInput, paddingTop,
                            paddingBottom, paddingLeft, paddingRight, hoverAction) ->
                    new Button(id, x, y, width, height, layout, background, opacity, open, content, styles, tooltip,
                            scrollDirection, grabsMouseWheel, scrollSpeed, ignoreMouseInput, paddingTop,
                            paddingBottom, paddingLeft, paddingRight, hoverAction, activeBackground, hoveredBackground,
                            disabledBackground, enabled, action, focusAction));
        }
    }
}
