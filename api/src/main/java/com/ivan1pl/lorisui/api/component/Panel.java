package com.ivan1pl.lorisui.api.component;

import com.ivan1pl.lorisui.api.component.style.Style;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.core.IntBiFunction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.IntBinaryOperator;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A rectangular container that arranges other components horizontally, vertically or on top of each other, in the
 * order they were added.
 *
 * <p>A panel listed directly in a screen's component tree, and every popup, is placed at its own position on the
 * screen. A panel nested in another panel is placed by its parent's {@link Layout}, and its position is not used.
 * The size and content functions of every panel, nested ones included, and the position functions of top-level
 * panels and popups receive the screen width and height, not the parent's size. A panel can also have a background,
 * a tooltip and styles that apply to the panel and everything inside it.
 *
 * <p>A panel's padding insets its content from each edge by that side's padding: top, bottom, left and right.
 * Children are not resized, and their size and content functions still receive the screen size. Content that does
 * not fit is clipped, or scrolls inside the padded area. When the left and right padding together reach the panel's
 * width, or the top and bottom padding together reach its height, the content is not shown, or only partly.
 *
 * <p>Content that does not fit in the panel's content area scrolls in the panel's {@link ScrollDirection}, set with
 * the builder's {@code scrollDirection(...)}: vertically by default. An application reads how far the content is
 * scrolled with {@link #getVerticalScrollPosition()} and {@link #getHorizontalScrollPosition()} and requests a
 * position with {@link #setVerticalScrollPosition(float)} and {@link #setHorizontalScrollPosition(float)}. The two
 * directions are independent: each has its own position and its own pending request. All scroll position methods may
 * be called from any thread, and none of them blocks. The following cases are accepted, in each direction:
 * <ul>
 *     <li>A user who drags or clicks the scrollbar of a direction while a request for that direction is being
 *     applied overrides the request, which is then dropped. The mouse wheel and keyboard scrolling of the panel have
 *     no effect in that direction while a request is being applied, which normally lasts one to three frames.</li>
 *     <li>A request that is never reached, because the content or the panel changes size in every frame, stays
 *     pending. It is applied each time the panel is drawn until a newer request replaces it or the user drags the
 *     scrollbar. A request renewed in every frame, for example by calling {@code setVerticalScrollPosition(1f)} in
 *     each frame to keep a log at the bottom, is never cleared either, because each renewal is a new request that is
 *     judged afresh. The panel then stays pinned at the requested position, and the mouse wheel and keyboard
 *     scrolling of it have no effect in that direction. Request the position once per content change instead.</li>
 *     <li>The backend clears a request once it is reached or dropped. A request made from another thread at that
 *     moment may be lost. The backend clears requests on the host's UI thread, so a request made on that thread is
 *     not lost this way.</li>
 *     <li>The position reported after a request may differ from the requested one by up to half a pixel of scroll
 *     offset, because the panel scrolls by whole pixels. On a very small scroll range the difference in position can
 *     be large: content that overflows the panel by less than half a pixel may report 0.0 for a request of 1.0.</li>
 * </ul>
 *
 * <p>Scroll position limitations:
 * <ul>
 *     <li>Draw a panel on one display only. A panel drawn by two displays receives conflicting scroll position
 *     reports.</li>
 *     <li>A panel that is created anew for every layout never sees a request made on an older instance. Request the
 *     position on the instance that is drawn.</li>
 *     <li>When the same instance is drawn more than once in a frame, the last draw is reported, and the first draw
 *     that can apply a request consumes it.</li>
 * </ul>
 *
 * <p>A panel runs its hover action, set with the builder's {@code hoverAction(...)}, with {@code true} when the pointer
 * starts hovering it and with {@code false} when the hover ends, so the two alternate, starting with {@code true}. The
 * hover ends when the pointer leaves the panel, and also when the panel is no longer drawn, for example because it was
 * closed or its screen was hidden; the action then runs with {@code false} in a later frame, once the backend draws a
 * panel again. The pointer over a nested panel hovers its parent too. While a control holds the pointer, for example
 * while a scroll bar is being dragged, no panel is hovered, so the hover of the panel under the pointer ends and starts
 * again once the control lets go. Hover is tracked by the panel's ID, so a panel created anew for every layout keeps
 * its hover, and the hover action of its most recently drawn instance runs.
 *
 * <p>A panel that ignores mouse input, set with the builder's {@code ignoreMouseInput(true)}, lets the mouse through
 * to whatever is drawn below it, such as other panels or the game, as if the panel were not there. The setting of a
 * panel applies to the panel and to the components inside it that are not panels: none of them is clicked or hovered
 * with the mouse, and the panel's content is not scrolled with the mouse wheel or the scroll bar. A nested panel,
 * such as a button, takes mouse input unless it ignores mouse input itself. The pointer over such a nested panel
 * hovers the panel that ignores mouse input too, which then runs its hover action and shows its tooltip; over the rest
 * of the panel it hovers what is below. Keyboard input is not affected: the components inside the panel still take
 * the keyboard focus and are activated with the keyboard, and a requested scroll position still scrolls it. A
 * {@link ModalPopup} that ignores mouse input still blocks the input to everything behind it, and a click that
 * passes through a {@link Popup} counts as a click outside it, so the popup closes.
 *
 * <p>A panel has an opacity from 0.0 (invisible) to 1.0 (opaque, the default), set with the builder's
 * {@code opacity(...)}, that fades the panel and everything inside it. The opacities of nested panels multiply. Parts
 * that overlap are faded one by one, so a background shows through what is drawn on it. Popups, combo box lists and
 * tooltips fade too, a tooltip with its own opacity multiplied by that of the panel that shows it, but the dark layer
 * behind a {@link ModalPopup} does not. A panel with any opacity above 0 takes input as an opaque one does. Backends
 * that lack the feature may ignore this setting.
 *
 * <p>While the opacity of a panel, multiplied by that of the panels around it, is 0, the panel and everything inside
 * it are invisible and take no mouse or keyboard input:
 * <ul>
 *     <li>Nothing in the panel is hovered, clicked or scrolled with the mouse, the hover of the panel ends, and its
 *     tooltip is not shown.</li>
 *     <li>A component in the panel that has the keyboard focus loses it and does not get it back by itself when the
 *     panel reappears. The editing of an input ends, and an open combo box list closes. A scroll bar that is being
 *     dragged is let go.</li>
 *     <li>A focus request made for a component in the panel can be dropped, as for a component that is not drawn, as
 *     described for {@link Focusable}. Start a fade above 0 when an input in the panel is to get the focus.</li>
 *     <li>The panel keeps its place in the layout, and its size, scroll positions and requested scroll positions work
 *     as when it is visible.</li>
 *     <li>An open popup stays open. A modal popup still blocks the input to everything behind it, and a click where an
 *     invisible {@link Popup} is counts as a click outside it, so the popup closes.</li>
 * </ul>
 *
 * <p>Every panel has an ID. Panel IDs are stable keys that must be unique among siblings, that is among the panels
 * of the same parent or among the top-level panels of a screen. Backends use the ID to recognize the same panel
 * from one frame to the next, so it should not change while the panel is shown.
 *
 * <p>Create a panel with {@link #panelBuilder(String)} or {@link #panelBuilder(Supplier)}.
 */
public class Panel implements Component {
    private final Supplier<String> id;
    private final IntBinaryOperator x;
    private final IntBinaryOperator y;
    private final IntBinaryOperator width;
    private final IntBinaryOperator height;
    private final Layout layout;
    private final Supplier<Background> background;
    private final Supplier<Float> opacity;
    private final Supplier<Boolean> open;
    private final List<IntBiFunction<Component>> content;
    private final List<Style> styles;
    private final Supplier<Panel> tooltip;
    private final ScrollDirection scrollDirection;
    private final boolean grabsMouseWheel;
    private final Supplier<Float> scrollSpeed;
    private final boolean ignoreMouseInput;
    private final int paddingTop;
    private final int paddingBottom;
    private final int paddingLeft;
    private final int paddingRight;
    private final HoverAction hoverAction;
    private final ScrollState verticalScrollState = new ScrollState();
    private final ScrollState horizontalScrollState = new ScrollState();

    Panel(Supplier<String> id, IntBinaryOperator x, IntBinaryOperator y, IntBinaryOperator width,
          IntBinaryOperator height, Layout layout, Supplier<Background> background, Supplier<Float> opacity,
          Supplier<Boolean> open, List<IntBiFunction<Component>> content, List<Style> styles, Supplier<Panel> tooltip,
          ScrollDirection scrollDirection, boolean grabsMouseWheel, Supplier<Float> scrollSpeed,
          boolean ignoreMouseInput, int paddingTop, int paddingBottom, int paddingLeft, int paddingRight,
          HoverAction hoverAction) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.layout = layout;
        this.background = background;
        this.opacity = opacity;
        this.open = open;
        this.content = Collections.unmodifiableList(content);
        this.styles = Collections.unmodifiableList(styles);
        this.tooltip = tooltip;
        this.scrollDirection = scrollDirection;
        this.grabsMouseWheel = grabsMouseWheel;
        this.scrollSpeed = scrollSpeed;
        this.ignoreMouseInput = ignoreMouseInput;
        this.paddingTop = paddingTop;
        this.paddingBottom = paddingBottom;
        this.paddingLeft = paddingLeft;
        this.paddingRight = paddingRight;
        this.hoverAction = hoverAction;
    }

    /**
     * Returns the panel's ID, evaluated on each call. The ID is a stable key that is unique among the panel's
     * siblings.
     *
     * @return the panel ID
     */
    public String getId() {
        return id.get();
    }

    /**
     * Returns the horizontal position for the given screen size, evaluated on each call.
     *
     * @param w screen width
     * @param h screen height
     * @return the x coordinate, or 0 when no position was set
     */
    public int getX(int w, int h) {
        return x.applyAsInt(w, h);
    }

    /**
     * Returns the vertical position for the given screen size, evaluated on each call.
     *
     * @param w screen width
     * @param h screen height
     * @return the y coordinate, or 0 when no position was set
     */
    public int getY(int w, int h) {
        return y.applyAsInt(w, h);
    }

    /**
     * Returns the width for the given screen size, evaluated on each call.
     *
     * @param w screen width
     * @param h screen height
     * @return the panel width, in pixels
     */
    public int getWidth(int w, int h) {
        return width.applyAsInt(w, h);
    }

    /**
     * Returns the height for the given screen size, evaluated on each call.
     *
     * @param w screen width
     * @param h screen height
     * @return the panel height, in pixels
     */
    public int getHeight(int w, int h) {
        return height.applyAsInt(w, h);
    }

    /**
     * Returns how the panel arranges its content.
     *
     * @return the layout; never {@code null}
     */
    public Layout getLayout() {
        return layout;
    }

    /**
     * Returns the panel's background, evaluated on each call.
     *
     * @return the background, or {@code null} when the panel has no background
     */
    public Background getBackground() {
        return background.get();
    }

    /**
     * Returns the panel's own opacity, evaluated on each call, as described in the
     * {@linkplain Panel class description}. It is not multiplied by the opacity of the panels around this one.
     *
     * @return the opacity, from 0.0 (invisible) to 1.0 (opaque)
     * @throws IllegalArgumentException if the supplied opacity is NaN or not in the range 0.0 to 1.0
     */
    public float getOpacity() {
        float opacity = this.opacity.get();
        checkOpacity(opacity);
        return opacity;
    }

    /**
     * Returns the panel's content in the order it was added. Each entry is a function that receives the screen width
     * and height and returns the component to draw; it is evaluated each time the panel is drawn.
     *
     * @return an unmodifiable list of content functions
     */
    public List<IntBiFunction<Component>> getContent() {
        return content;
    }

    /**
     * Returns the styles that apply to the panel and everything inside it, in the order they were added.
     *
     * @return an unmodifiable list of styles
     */
    public List<Style> getStyles() {
        return styles;
    }

    /**
     * Returns whether the panel is currently shown, evaluated on each call.
     *
     * @return {@code true} when the panel is shown
     */
    public boolean isOpen() {
        return open.get();
    }

    /**
     * Returns the panel shown as a tooltip while the pointer is over this panel, evaluated on each call.
     *
     * @return the tooltip panel, or {@code null} when the panel has no tooltip
     */
    public Panel getTooltip() {
        return tooltip.get();
    }

    /**
     * Returns the directions in which the panel scrolls content that does not fit in its content area. Backends that
     * lack the feature may ignore this setting.
     *
     * @return the scroll direction; never {@code null}
     */
    public ScrollDirection getScrollDirection() {
        return scrollDirection;
    }

    /**
     * Returns whether the panel grabs the mouse wheel while the pointer is over it. A panel that grabs the mouse
     * wheel is scrolled with it, in its {@linkplain #getScrollDirection() scroll direction}, and the host keeps
     * mouse wheel motion over the panel from whatever is below the UI, such as the game. A panel that does not grab
     * it is not scrolled with the mouse wheel, and that motion reaches the game instead, for example to zoom its
     * camera; its scrollbars and requested scroll positions still scroll it.
     *
     * <p>Only the setting of a panel listed directly in a screen's component tree is used, and it applies to that
     * panel and to every panel inside it; the setting of a nested panel has no effect. An enabled {@link Canvas}
     * takes the mouse wheel itself, whatever the setting of the panel that contains it. A panel that
     * {@linkplain #isIgnoreMouseInput() ignores mouse input} never grabs the mouse wheel. Backends that lack the
     * feature may ignore this setting.
     *
     * @return {@code true} when the panel grabs the mouse wheel
     */
    public boolean isGrabsMouseWheel() {
        return grabsMouseWheel;
    }

    /**
     * Returns whether the panel grabs the mouse wheel while the pointer is over it.
     *
     * @return {@code true} when the panel grabs the mouse wheel
     * @deprecated use {@link #isGrabsMouseWheel()} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public boolean isScrollable() {
        return isGrabsMouseWheel();
    }

    /**
     * Returns how fast the mouse wheel scrolls the panel, evaluated on each call, as a multiple of the backend's
     * normal speed: 2.0 scrolls twice as far for the same wheel motion, and 0.5 half as far. It applies in every
     * direction in which the mouse wheel scrolls the panel, and to nothing else: the scrollbars and requested scroll
     * positions are not affected.
     *
     * <p>The setting applies only to the panel's own content. A panel nested in it scrolls with its own scroll speed,
     * and while the panel does not {@linkplain #isGrabsMouseWheel() grab the mouse wheel}, the setting has no effect.
     * Backends that lack the feature may ignore this setting.
     *
     * @return the scroll speed; always finite and greater than 0
     * @throws IllegalArgumentException if the supplied scroll speed is not finite or not greater than 0
     */
    public float getScrollSpeed() {
        float scrollSpeed = this.scrollSpeed.get();
        requireScrollSpeed(scrollSpeed);
        return scrollSpeed;
    }

    /**
     * Returns whether the panel ignores mouse input and lets it through to whatever is drawn below it, as described in
     * the {@linkplain Panel class description}.
     *
     * @return {@code true} when the panel ignores mouse input
     */
    public boolean isIgnoreMouseInput() {
        return ignoreMouseInput;
    }

    /**
     * Returns how far the panel's content is scrolled vertically: the scroll offset divided by the scroll range, from
     * 0.0 at the top to 1.0 at the bottom.
     *
     * <p>The value is updated each time the panel is drawn and is that of its most recent draw. It is 0.0 before the
     * panel is first drawn, while its content fits in the panel and while the panel does not
     * {@linkplain #getScrollDirection() scroll} vertically. While the panel is not drawn, for example while it is
     * closed, in a tab that is not selected or a popup that is not open, and after the host releases the UI, it
     * keeps its last value until the panel is drawn again.
     *
     * @return the vertical scroll position, from 0.0 (top) to 1.0 (bottom)
     */
    public float getVerticalScrollPosition() {
        return verticalScrollState.getPosition();
    }

    /**
     * Requests that the panel's content be scrolled vertically to the given position, from 0.0 at the top to 1.0 at
     * the bottom. The request is stamped with {@link System#nanoTime()} and replaces a pending vertical one.
     *
     * <p><b>When a request is applied.</b> A request is applied the first time the panel is drawn after it was drawn
     * in each of the two frames before, because only then is the size of its content known. A panel that is already
     * shown therefore applies it the next time it is drawn, while a panel that appears, for example on a screen's
     * first visit or when its tab is selected, applies it in the third frame in which it is drawn. A frame that fails
     * before it reaches the panel keeps the request pending.
     *
     * <p><b>When a request is cleared.</b> The request stays pending, and is applied again each time the panel is
     * drawn, until the panel has reached the requested position for its content as drawn after the request. Content
     * changed before the request is therefore taken into account, and a panel whose content grows, or that gets
     * smaller, while the request is pending still ends at the requested position once its size settles. A request
     * made while the content fits in the panel, while the panel does not {@linkplain #getScrollDirection() scroll}
     * vertically, or for the position the panel is already at, is dropped without effect once the panel has been
     * drawn in two consecutive frames after it. {@link #getVerticalScrollPosition()} reports the result from the
     * frame in which the request is applied.
     *
     * <p>The backend clears a request only while its stamp is unchanged, so a request renewed in the meantime is
     * kept, apart from the race that the {@linkplain Panel class description} explains. The class description also
     * covers user scrolling while a request is applied, requests that are never reached and the whole-pixel rounding
     * of the result.
     *
     * @param position the position to scroll to, from 0.0 (top) to 1.0 (bottom)
     * @throws IllegalArgumentException if {@code position} is NaN or not in the range 0.0 to 1.0
     */
    public void setVerticalScrollPosition(float position) {
        checkScrollPosition(position);
        verticalScrollState.request(position);
    }

    /**
     * Returns whether a request made with {@link #setVerticalScrollPosition(float)} is pending. Backends call this to
     * apply and clear requests; applications normally do not.
     *
     * @return {@code true} while a vertical request is pending
     */
    public boolean requestsVerticalScrollPosition() {
        return verticalScrollState.isRequested();
    }

    /**
     * Returns the position of the most recent {@link #setVerticalScrollPosition(float)} call. The value is meaningful
     * while {@link #requestsVerticalScrollPosition()} is {@code true}, and is 0.0 before the first request. Backends
     * call this to apply a pending request, after reading {@link #getVerticalScrollPositionRequestTime()}, so that
     * the value belongs to the request with that stamp or to a later one; applications normally do not.
     *
     * @return the requested vertical position, from 0.0 (top) to 1.0 (bottom)
     */
    public float getRequestedVerticalScrollPosition() {
        return verticalScrollState.getRequestedPosition();
    }

    /**
     * Returns the {@link System#nanoTime()} value of the most recent {@link #setVerticalScrollPosition(float)} call.
     * The value is meaningful while {@link #requestsVerticalScrollPosition()} is {@code true}, and is {@code 0}
     * before the first request. Backends call this to drop stale requests; applications normally do not.
     *
     * @return the time stamp of the most recent vertical scroll position request, or {@code 0} if none was made
     */
    public long getVerticalScrollPositionRequestTime() {
        return verticalScrollState.getRequestTime();
    }

    /**
     * Clears a pending vertical scroll position request, keeping its position and stamp. Backends call this once a
     * request is reached or dropped; applications normally do not.
     */
    public void clearVerticalScrollPositionRequest() {
        verticalScrollState.clear();
    }

    /**
     * Records the panel's current vertical scroll position. Backends call this each time the panel is drawn.
     *
     * <p>Applications normally do not call it: it does not scroll the panel, which
     * {@link #setVerticalScrollPosition(float)} does. A value set by an application is reported by
     * {@link #getVerticalScrollPosition()} until the panel is next drawn.
     *
     * @param position the vertical scroll position, from 0.0 (top) to 1.0 (bottom)
     * @throws IllegalArgumentException if {@code position} is NaN or not in the range 0.0 to 1.0
     */
    public void reportVerticalScrollPosition(float position) {
        checkScrollPosition(position);
        verticalScrollState.report(position);
    }

    /**
     * Returns how far the panel's content is scrolled horizontally: the scroll offset divided by the scroll range,
     * from 0.0 at the left to 1.0 at the right. The value is updated and kept like the
     * {@linkplain #getVerticalScrollPosition() vertical scroll position}, and is 0.0 in the same cases, here while
     * the panel does not scroll horizontally.
     *
     * @return the horizontal scroll position, from 0.0 (left) to 1.0 (right)
     */
    public float getHorizontalScrollPosition() {
        return horizontalScrollState.getPosition();
    }

    /**
     * Requests that the panel's content be scrolled horizontally to the given position, from 0.0 at the left to 1.0
     * at the right. The request is stamped with {@link System#nanoTime()} and replaces a pending horizontal one; a
     * vertical request is not affected. It is applied and cleared as described for
     * {@link #setVerticalScrollPosition(float)}, in the horizontal direction, and
     * {@link #getHorizontalScrollPosition()} reports the result.
     *
     * @param position the position to scroll to, from 0.0 (left) to 1.0 (right)
     * @throws IllegalArgumentException if {@code position} is NaN or not in the range 0.0 to 1.0
     */
    public void setHorizontalScrollPosition(float position) {
        checkScrollPosition(position);
        horizontalScrollState.request(position);
    }

    /**
     * Returns whether a request made with {@link #setHorizontalScrollPosition(float)} is pending. Backends call this
     * to apply and clear requests; applications normally do not.
     *
     * @return {@code true} while a horizontal request is pending
     */
    public boolean requestsHorizontalScrollPosition() {
        return horizontalScrollState.isRequested();
    }

    /**
     * Returns the position of the most recent {@link #setHorizontalScrollPosition(float)} call. The value is
     * meaningful while {@link #requestsHorizontalScrollPosition()} is {@code true}, and is 0.0 before the first
     * request. Backends call this to apply a pending request, after reading
     * {@link #getHorizontalScrollPositionRequestTime()}, so that the value belongs to the request with that stamp or
     * to a later one; applications normally do not.
     *
     * @return the requested horizontal position, from 0.0 (left) to 1.0 (right)
     */
    public float getRequestedHorizontalScrollPosition() {
        return horizontalScrollState.getRequestedPosition();
    }

    /**
     * Returns the {@link System#nanoTime()} value of the most recent {@link #setHorizontalScrollPosition(float)}
     * call. The value is meaningful while {@link #requestsHorizontalScrollPosition()} is {@code true}, and is
     * {@code 0} before the first request. Backends call this to drop stale requests; applications normally do not.
     *
     * @return the time stamp of the most recent horizontal scroll position request, or {@code 0} if none was made
     */
    public long getHorizontalScrollPositionRequestTime() {
        return horizontalScrollState.getRequestTime();
    }

    /**
     * Clears a pending horizontal scroll position request, keeping its position and stamp. Backends call this once a
     * request is reached or dropped; applications normally do not.
     */
    public void clearHorizontalScrollPositionRequest() {
        horizontalScrollState.clear();
    }

    /**
     * Records the panel's current horizontal scroll position. Backends call this each time the panel is drawn.
     *
     * <p>Applications normally do not call it: it does not scroll the panel, which
     * {@link #setHorizontalScrollPosition(float)} does. A value set by an application is reported by
     * {@link #getHorizontalScrollPosition()} until the panel is next drawn.
     *
     * @param position the horizontal scroll position, from 0.0 (left) to 1.0 (right)
     * @throws IllegalArgumentException if {@code position} is NaN or not in the range 0.0 to 1.0
     */
    public void reportHorizontalScrollPosition(float position) {
        checkScrollPosition(position);
        horizontalScrollState.report(position);
    }

    /**
     * Returns how far the panel's content is scrolled vertically.
     *
     * @return the vertical scroll position, from 0.0 (top) to 1.0 (bottom)
     * @deprecated use {@link #getVerticalScrollPosition()} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public float getScrollPosition() {
        return getVerticalScrollPosition();
    }

    /**
     * Requests that the panel's content be scrolled vertically to the given position.
     *
     * @param position the position to scroll to, from 0.0 (top) to 1.0 (bottom)
     * @throws IllegalArgumentException if {@code position} is NaN or not in the range 0.0 to 1.0
     * @deprecated use {@link #setVerticalScrollPosition(float)} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public void setScrollPosition(float position) {
        setVerticalScrollPosition(position);
    }

    /**
     * Returns whether a vertical scroll position request is pending.
     *
     * @return {@code true} while a vertical request is pending
     * @deprecated use {@link #requestsVerticalScrollPosition()} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public boolean requestsScrollPosition() {
        return requestsVerticalScrollPosition();
    }

    /**
     * Returns the position of the most recent vertical scroll position request.
     *
     * @return the requested vertical position, from 0.0 (top) to 1.0 (bottom)
     * @deprecated use {@link #getRequestedVerticalScrollPosition()} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public float getRequestedScrollPosition() {
        return getRequestedVerticalScrollPosition();
    }

    /**
     * Returns the time stamp of the most recent vertical scroll position request.
     *
     * @return the time stamp of the most recent vertical scroll position request, or {@code 0} if none was made
     * @deprecated use {@link #getVerticalScrollPositionRequestTime()} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public long getScrollPositionRequestTime() {
        return getVerticalScrollPositionRequestTime();
    }

    /**
     * Clears a pending vertical scroll position request.
     *
     * @deprecated use {@link #clearVerticalScrollPositionRequest()} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public void clearScrollPositionRequest() {
        clearVerticalScrollPositionRequest();
    }

    /**
     * Records the panel's current vertical scroll position.
     *
     * @param position the vertical scroll position, from 0.0 (top) to 1.0 (bottom)
     * @throws IllegalArgumentException if {@code position} is NaN or not in the range 0.0 to 1.0
     * @deprecated use {@link #reportVerticalScrollPosition(float)} instead
     */
    @Deprecated(since = "1.1", forRemoval = true)
    public void reportScrollPosition(float position) {
        reportVerticalScrollPosition(position);
    }

    /**
     * Returns the padding between the panel's top edge and its content, in logical pixels.
     *
     * @return the top padding; 0 when no padding was set
     */
    public int getPaddingTop() {
        return paddingTop;
    }

    /**
     * Returns the padding between the panel's bottom edge and its content, in logical pixels.
     *
     * @return the bottom padding; 0 when no padding was set
     */
    public int getPaddingBottom() {
        return paddingBottom;
    }

    /**
     * Returns the padding between the panel's left edge and its content, in logical pixels.
     *
     * @return the left padding; 0 when no padding was set
     */
    public int getPaddingLeft() {
        return paddingLeft;
    }

    /**
     * Returns the padding between the panel's right edge and its content, in logical pixels.
     *
     * @return the right padding; 0 when no padding was set
     */
    public int getPaddingRight() {
        return paddingRight;
    }

    /**
     * Runs the panel's hover action with the given state. Backends call this with {@code true} when the hover of the
     * panel starts and with {@code false} when it ends, as described in the {@linkplain Panel class description}.
     * Applications may call it on the host's UI thread to run the hover action as if the hover had started or ended;
     * this does not change the hover state that the backend tracks.
     *
     * @param hovered {@code true} when the hover starts, {@code false} when it ends
     */
    public void hover(boolean hovered) {
        hoverAction.hover(hovered);
    }

    private static void checkScrollPosition(float position) {
        if (!(position >= 0f && position <= 1f)) {
            throw new IllegalArgumentException("Scroll position " + position + " is not in the range 0.0 to 1.0");
        }
    }

    private static void checkOpacity(float opacity) {
        if (!(opacity >= 0f && opacity <= 1f)) {
            throw new IllegalArgumentException("Opacity " + opacity + " is not in the range 0.0 to 1.0");
        }
    }

    static Supplier<Background> colorBackground(Supplier<Color> color) {
        return () -> {
            Color value = color.get();
            return value == null ? null : Background.color(value);
        };
    }

    /**
     * Returns a new builder for a panel with a fixed ID.
     *
     * @param id the panel ID, a stable key unique among the panel's siblings; must not be null
     * @return a new panel builder
     * @throws NullPointerException if {@code id} is {@code null}
     */
    public static Builder panelBuilder(String id) {
        Objects.requireNonNull(id, "id");
        return new Builder(() -> id);
    }

    /**
     * Returns a new builder for a panel whose ID is supplied by a function, evaluated each time the ID is read.
     *
     * @param id supplies the panel ID, which must stay stable and unique among the panel's siblings; must not be null
     * @return a new panel builder
     * @throws NullPointerException if {@code id} is {@code null}
     */
    public static Builder panelBuilder(Supplier<String> id) {
        return new Builder(id);
    }

    private static void requireScrollSpeed(float scrollSpeed) {
        if (!Float.isFinite(scrollSpeed) || scrollSpeed <= 0) {
            throw new IllegalArgumentException("Scroll speed must be finite and greater than 0: " + scrollSpeed);
        }
    }

    /**
     * An action run when the hover of a panel starts or ends, as described in the
     * {@linkplain Panel class description}.
     */
    @FunctionalInterface
    public interface HoverAction {
        /**
         * Runs the action.
         *
         * @param hovered {@code true} when the hover of the panel starts, {@code false} when it ends
         */
        void hover(boolean hovered);
    }

    abstract static class BaseBuilder<PanelType extends Panel,
            BuilderType extends BaseBuilder<PanelType, BuilderType>> {
        private final Supplier<String> id;
        private IntBinaryOperator x = (_, _) -> 0;
        private IntBinaryOperator y = (_, _) -> 0;
        private IntBinaryOperator width;
        private IntBinaryOperator height;
        private Layout layout = Layout.VERTICAL;
        private Supplier<Background> background = () -> null;
        private Supplier<Float> opacity = () -> 1f;
        private Supplier<Boolean> open = () -> true;
        private final List<IntBiFunction<Component>> content = new ArrayList<>();
        private final List<Style> styles = new ArrayList<>();
        private Supplier<Panel> tooltip = () -> null;
        private ScrollDirection scrollDirection = ScrollDirection.VERTICAL;
        private boolean grabsMouseWheel = true;
        private Supplier<Float> scrollSpeed = () -> 1f;
        private boolean ignoreMouseInput = false;
        private int paddingTop = 0;
        private int paddingBottom = 0;
        private int paddingLeft = 0;
        private int paddingRight = 0;
        private HoverAction hoverAction = _ -> {};

        BaseBuilder(Supplier<String> id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        /**
         * Sets a fixed position of the panel's top-left corner on the screen. The position is used for panels listed
         * directly in a screen's component tree and for popups; it defaults to (0, 0).
         *
         * @param x the horizontal position, in pixels from the left edge of the screen
         * @param y the vertical position, in pixels from the top edge of the screen
         * @return this builder
         */
        public BuilderType position(int x, int y) {
            return position((_, _) -> x, (_, _) -> y);
        }

        /**
         * Sets the position of the panel's top-left corner from suppliers, evaluated each time the panel is drawn.
         *
         * @param x supplies the horizontal position, in pixels from the left edge of the screen; must not be null
         * @param y supplies the vertical position, in pixels from the top edge of the screen; must not be null
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}
         * @see #position(int, int)
         */
        public BuilderType position(IntSupplier x, IntSupplier y) {
            Objects.requireNonNull(x, "x");
            Objects.requireNonNull(y, "y");
            return position((_, _) -> x.getAsInt(), (_, _) -> y.getAsInt());
        }

        /**
         * Sets the position of the panel's top-left corner as functions of the screen width and height, evaluated
         * each time the panel is drawn.
         *
         * @param x computes the horizontal position, in pixels from the left edge of the screen, from the screen
         *          width and height; must not be null
         * @param y computes the vertical position, in pixels from the top edge of the screen, from the screen width
         *          and height; must not be null
         * @return this builder
         * @throws NullPointerException if {@code x} or {@code y} is {@code null}
         * @see #position(int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType position(IntBinaryOperator x, IntBinaryOperator y) {
            this.x = Objects.requireNonNull(x, "x");
            this.y = Objects.requireNonNull(y, "y");
            return (BuilderType) this;
        }

        /**
         * Sets a fixed size of the panel. The size is required.
         *
         * @param width  the width, in pixels
         * @param height the height, in pixels
         * @return this builder
         */
        public BuilderType size(int width, int height) {
            return size((_, _) -> width, (_, _) -> height);
        }

        /**
         * Sets the size of the panel from suppliers, evaluated each time the panel is drawn. The size is required.
         *
         * @param width  supplies the width, in pixels; must not be null
         * @param height supplies the height, in pixels; must not be null
         * @return this builder
         * @throws NullPointerException if {@code width} or {@code height} is {@code null}
         */
        public BuilderType size(IntSupplier width, IntSupplier height) {
            Objects.requireNonNull(width, "width");
            Objects.requireNonNull(height, "height");
            return size((_, _) -> width.getAsInt(), (_, _) -> height.getAsInt());
        }

        /**
         * Sets the size of the panel as functions of the screen width and height, evaluated each time the panel is
         * drawn. The size is required.
         *
         * @param width  computes the width, in pixels, from the screen width and height; must not be null
         * @param height computes the height, in pixels, from the screen width and height; must not be null
         * @return this builder
         * @throws NullPointerException if {@code width} or {@code height} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType size(IntBinaryOperator width, IntBinaryOperator height) {
            this.width = Objects.requireNonNull(width, "width");
            this.height = Objects.requireNonNull(height, "height");
            return (BuilderType) this;
        }

        /**
         * Sets how the panel arranges its content. Defaults to {@link Layout#VERTICAL}.
         *
         * @param layout the layout; must not be null
         * @return this builder
         * @throws NullPointerException if {@code layout} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType layout(Layout layout) {
            this.layout = Objects.requireNonNull(layout, "layout");
            return (BuilderType) this;
        }

        /**
         * Sets an image background, replacing any background set before. By default a panel has no background.
         *
         * @param image     class-path resource name of the image, located as described in
         *                  {@link Background#image(String, ImageMode)}; must not be null
         * @param imageMode how the image is fitted to the panel; must not be null
         * @return this builder
         * @throws NullPointerException if {@code image} or {@code imageMode} is {@code null}
         */
        public BuilderType backgroundImage(String image, ImageMode imageMode) {
            return background(Background.image(image, imageMode));
        }

        /**
         * Sets a solid color background, replacing any background set before. By default a panel has no background.
         *
         * @param backgroundColor the fill color, or {@code null} for no background
         * @return this builder
         */
        public BuilderType backgroundColor(Color backgroundColor) {
            return backgroundColor(() -> backgroundColor);
        }

        /**
         * Sets a solid color background from a supplier, evaluated each time the panel is drawn, replacing any
         * background set before.
         *
         * @param backgroundColor supplies the fill color, or {@code null} for no background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code backgroundColor} is {@code null}
         */
        public BuilderType backgroundColor(Supplier<Color> backgroundColor) {
            return background(colorBackground(Objects.requireNonNull(backgroundColor, "backgroundColor")));
        }

        /**
         * Sets the background, replacing any background set before. By default a panel has no background.
         *
         * @param background the background, or {@code null} for no background
         * @return this builder
         */
        public BuilderType background(Background background) {
            return background(() -> background);
        }

        /**
         * Sets the background from a supplier, evaluated each time the panel is drawn, replacing any background set
         * before.
         *
         * @param background supplies the background, or {@code null} for no background; must not be null
         * @return this builder
         * @throws NullPointerException if {@code background} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType background(Supplier<Background> background) {
            this.background = Objects.requireNonNull(background, "background");
            return (BuilderType) this;
        }

        /**
         * Sets a fixed opacity of the panel, as described in the {@linkplain Panel class description}. Defaults to
         * 1.0, fully opaque. Backends that lack the feature may ignore this setting.
         *
         * @param opacity the opacity, from 0.0 (invisible) to 1.0 (opaque)
         * @return this builder
         * @throws IllegalArgumentException if {@code opacity} is NaN or not in the range 0.0 to 1.0
         */
        public BuilderType opacity(float opacity) {
            checkOpacity(opacity);
            return opacity(() -> opacity);
        }

        /**
         * Sets a dynamic opacity of the panel, as described in the {@linkplain Panel class description}, evaluated
         * each time the panel is drawn and on each call to {@link Panel#getOpacity()}.
         *
         * @param opacity supplies the opacity, from 0.0 (invisible) to 1.0 (opaque); must not be null and must not
         *                return {@code null}, NaN or a value outside that range
         * @return this builder
         * @throws NullPointerException if {@code opacity} is {@code null}
         * @see #opacity(float)
         */
        @SuppressWarnings("unchecked")
        public BuilderType opacity(Supplier<Float> opacity) {
            this.opacity = Objects.requireNonNull(opacity, "opacity");
            return (BuilderType) this;
        }

        /**
         * Sets whether the panel is shown, evaluated each time the panel is drawn. While the supplier returns
         * {@code false}, the panel and its content are hidden.
         *
         * <p>Panels and buttons are shown by default; a {@link ModalPopup} is shown while this supplier returns
         * {@code true} and defaults to hidden. A {@link Popup} is shown with {@link Popup#open()} instead and
         * reports its open state through {@link Popup.Builder#open(java.util.function.Consumer)}.
         *
         * @param open supplies whether the panel is shown; must not be null and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code open} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType open(Supplier<Boolean> open) {
            this.open = Objects.requireNonNull(open, "open");
            return (BuilderType) this;
        }

        /**
         * Adds a component to the panel's content, after any content added before.
         *
         * @param component the component; must not be null
         * @return this builder
         * @throws NullPointerException if {@code component} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType addContent(Component component) {
            Objects.requireNonNull(component, "component");
            this.content.add((_, _) -> component);
            return (BuilderType) this;
        }

        /**
         * Adds a component supplied by a function to the panel's content, after any content added before. The
         * supplier is evaluated each time the panel is drawn, so the component can be replaced while the panel is
         * shown.
         *
         * @param component supplies the component; must not be null and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code component} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType addContent(Supplier<Component> component) {
            Objects.requireNonNull(component, "component");
            this.content.add((_, _) -> component.get());
            return (BuilderType) this;
        }

        /**
         * Adds a component computed from the screen width and height to the panel's content, after any content
         * added before. The function is evaluated each time the panel is drawn.
         *
         * @param component computes the component from the screen width and height; must not be null and must not
         *                  return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code component} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType addContent(IntBiFunction<Component> component) {
            this.content.add(Objects.requireNonNull(component, "component"));
            return (BuilderType) this;
        }

        /**
         * Adds a style that applies to the panel and everything inside it. Styles are applied in the order they were
         * added. Style properties may be ignored by backends that lack the corresponding feature.
         *
         * @param style the style; must not be null
         * @return this builder
         * @throws NullPointerException if {@code style} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType addStyle(Style style) {
            this.styles.add(Objects.requireNonNull(style, "style"));
            return (BuilderType) this;
        }

        /**
         * Sets the panel shown as a tooltip while the pointer is over this panel. By default a panel has no tooltip.
         *
         * @param tooltip the tooltip panel, or {@code null} for no tooltip
         * @return this builder
         */
        public BuilderType tooltip(Panel tooltip) {
            return tooltip(() -> tooltip);
        }

        /**
         * Sets the tooltip panel from a supplier, evaluated each time the panel is drawn.
         *
         * @param tooltip supplies the tooltip panel, or {@code null} for no tooltip; must not be null
         * @return this builder
         * @throws NullPointerException if {@code tooltip} is {@code null}
         * @see #tooltip(Panel)
         */
        @SuppressWarnings("unchecked")
        public BuilderType tooltip(Supplier<Panel> tooltip) {
            this.tooltip = Objects.requireNonNull(tooltip, "tooltip");
            return (BuilderType) this;
        }

        /**
         * Sets the action run with {@code true} when the hover of the panel starts and with {@code false} when it
         * ends, as described in the {@linkplain Panel class description}. It runs on the host's UI thread. An
         * exception thrown by the hover action propagates to the caller of the host's render call. By default
         * hovering does nothing.
         *
         * @param hoverAction the hover action; must not be null
         * @return this builder
         * @throws NullPointerException if {@code hoverAction} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType hoverAction(HoverAction hoverAction) {
            this.hoverAction = Objects.requireNonNull(hoverAction, "hoverAction");
            return (BuilderType) this;
        }

        /**
         * Sets the directions in which the panel scrolls content that does not fit in its content area. Defaults to
         * {@link ScrollDirection#VERTICAL}. Backends that lack the feature may ignore this setting.
         *
         * @param scrollDirection the scroll direction; must not be null
         * @return this builder
         * @throws NullPointerException if {@code scrollDirection} is {@code null}
         */
        @SuppressWarnings("unchecked")
        public BuilderType scrollDirection(ScrollDirection scrollDirection) {
            this.scrollDirection = Objects.requireNonNull(scrollDirection, "scrollDirection");
            return (BuilderType) this;
        }

        /**
         * Sets whether the panel grabs the mouse wheel while the pointer is over it, as described for
         * {@link Panel#isGrabsMouseWheel()}. Defaults to {@code true}. Backends that lack the feature may ignore
         * this setting.
         *
         * @param grabsMouseWheel {@code true} to make the panel grab the mouse wheel
         * @return this builder
         */
        @SuppressWarnings("unchecked")
        public BuilderType grabsMouseWheel(boolean grabsMouseWheel) {
            this.grabsMouseWheel = grabsMouseWheel;
            return (BuilderType) this;
        }

        /**
         * Sets whether the panel grabs the mouse wheel while the pointer is over it.
         *
         * @param scrollable {@code true} to make the panel grab the mouse wheel
         * @return this builder
         * @deprecated use {@link #grabsMouseWheel(boolean)} instead
         */
        @Deprecated(since = "1.1", forRemoval = true)
        public BuilderType scrollable(boolean scrollable) {
            return grabsMouseWheel(scrollable);
        }

        /**
         * Sets a fixed speed at which the mouse wheel scrolls the panel, as described for
         * {@link Panel#getScrollSpeed()}: the higher the value, the faster. Defaults to 1.0, the backend's normal
         * speed. Backends that lack the feature may ignore this setting.
         *
         * @param scrollSpeed the scroll speed, as a multiple of the normal speed; must be finite and greater than 0
         * @return this builder
         * @throws IllegalArgumentException if {@code scrollSpeed} is not finite or not greater than 0
         */
        public BuilderType scrollSpeed(float scrollSpeed) {
            requireScrollSpeed(scrollSpeed);
            return scrollSpeed(() -> scrollSpeed);
        }

        /**
         * Sets a dynamic speed at which the mouse wheel scrolls the panel, evaluated each time the panel is drawn and
         * on each call to {@link Panel#getScrollSpeed()}.
         *
         * @param scrollSpeed supplies the scroll speed, as a multiple of the normal speed; must not be null and must
         *                    not return {@code null} or a value that is not finite or not greater than 0
         * @return this builder
         * @throws NullPointerException if {@code scrollSpeed} is {@code null}
         * @see #scrollSpeed(float)
         */
        @SuppressWarnings("unchecked")
        public BuilderType scrollSpeed(Supplier<Float> scrollSpeed) {
            this.scrollSpeed = Objects.requireNonNull(scrollSpeed, "scrollSpeed");
            return (BuilderType) this;
        }

        /**
         * Sets whether the panel ignores mouse input and lets it through to whatever is drawn below it, as described
         * in the {@linkplain Panel class description}. Defaults to {@code false}. Backends that lack the feature may
         * ignore this setting.
         *
         * @param ignoreMouseInput {@code true} to make the panel ignore mouse input
         * @return this builder
         */
        @SuppressWarnings("unchecked")
        public BuilderType ignoreMouseInput(boolean ignoreMouseInput) {
            this.ignoreMouseInput = ignoreMouseInput;
            return (BuilderType) this;
        }

        /**
         * Sets the padding between the panel's edges and its content, in logical pixels, on all four sides. Each
         * side defaults to 0. Padding setters apply in the order they are called: this setter replaces the padding
         * of every side set before, and a later per-side setter such as {@link #paddingLeft(int)} replaces only its
         * own side.
         *
         * @param padding the padding of every side, in logical pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if {@code padding} is negative
         * @see #padding(int, int, int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType padding(int padding) {
            requireNonNegative(padding, "Padding");
            this.paddingTop = padding;
            this.paddingBottom = padding;
            this.paddingLeft = padding;
            this.paddingRight = padding;
            return (BuilderType) this;
        }

        /**
         * Sets the padding between the panel's edges and its content, in logical pixels, for each side separately,
         * in clockwise order starting at the top, like {@link #paddingTop(int)}, {@link #paddingRight(int)},
         * {@link #paddingBottom(int)} and {@link #paddingLeft(int)} called in that order. Each side defaults to 0.
         * This setter replaces the padding of every side set before. All four values are checked before any is
         * stored, so a rejected call changes no side.
         *
         * @param paddingTop the top padding, in logical pixels; must not be negative
         * @param paddingRight the right padding, in logical pixels; must not be negative
         * @param paddingBottom the bottom padding, in logical pixels; must not be negative
         * @param paddingLeft the left padding, in logical pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if any of the values is negative; the first negative value in clockwise
         *         order from the top is reported
         */
        public BuilderType padding(int paddingTop, int paddingRight, int paddingBottom, int paddingLeft) {
            requireNonNegative(paddingTop, "Top padding");
            requireNonNegative(paddingRight, "Right padding");
            requireNonNegative(paddingBottom, "Bottom padding");
            requireNonNegative(paddingLeft, "Left padding");
            paddingTop(paddingTop);
            paddingRight(paddingRight);
            paddingBottom(paddingBottom);
            return paddingLeft(paddingLeft);
        }

        /**
         * Sets the padding between the panel's top edge and its content, in logical pixels. Defaults to 0. This
         * setter replaces only the top padding; a later {@link #padding(int)} or
         * {@link #padding(int, int, int, int)} call replaces it again.
         *
         * @param paddingTop the top padding, in logical pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if {@code paddingTop} is negative
         * @see #padding(int)
         * @see #padding(int, int, int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType paddingTop(int paddingTop) {
            requireNonNegative(paddingTop, "Top padding");
            this.paddingTop = paddingTop;
            return (BuilderType) this;
        }

        /**
         * Sets the padding between the panel's bottom edge and its content, in logical pixels. Defaults to 0. This
         * setter replaces only the bottom padding; a later {@link #padding(int)} or
         * {@link #padding(int, int, int, int)} call replaces it again.
         *
         * @param paddingBottom the bottom padding, in logical pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if {@code paddingBottom} is negative
         * @see #padding(int)
         * @see #padding(int, int, int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType paddingBottom(int paddingBottom) {
            requireNonNegative(paddingBottom, "Bottom padding");
            this.paddingBottom = paddingBottom;
            return (BuilderType) this;
        }

        /**
         * Sets the padding between the panel's left edge and its content, in logical pixels. Defaults to 0. This
         * setter replaces only the left padding; a later {@link #padding(int)} or
         * {@link #padding(int, int, int, int)} call replaces it again.
         *
         * @param paddingLeft the left padding, in logical pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if {@code paddingLeft} is negative
         * @see #padding(int)
         * @see #padding(int, int, int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType paddingLeft(int paddingLeft) {
            requireNonNegative(paddingLeft, "Left padding");
            this.paddingLeft = paddingLeft;
            return (BuilderType) this;
        }

        /**
         * Sets the padding between the panel's right edge and its content, in logical pixels. Defaults to 0. This
         * setter replaces only the right padding; a later {@link #padding(int)} or
         * {@link #padding(int, int, int, int)} call replaces it again.
         *
         * @param paddingRight the right padding, in logical pixels; must not be negative
         * @return this builder
         * @throws IllegalArgumentException if {@code paddingRight} is negative
         * @see #padding(int)
         * @see #padding(int, int, int, int)
         */
        @SuppressWarnings("unchecked")
        public BuilderType paddingRight(int paddingRight) {
            requireNonNegative(paddingRight, "Right padding");
            this.paddingRight = paddingRight;
            return (BuilderType) this;
        }

        /**
         * Builds the panel.
         *
         * @return a new panel
         * @throws NullPointerException if {@code size(...)} was never called
         */
        public abstract PanelType build();

        PanelType doBuild(PanelFactory<PanelType> factory) {
            Objects.requireNonNull(width, "width");
            Objects.requireNonNull(height, "height");
            return factory.createNew(id, x, y, width, height, layout, background, opacity, open, content, styles,
                    tooltip, scrollDirection, grabsMouseWheel, scrollSpeed, ignoreMouseInput, paddingTop,
                    paddingBottom, paddingLeft, paddingRight, hoverAction);
        }

        private static void requireNonNegative(int value, String label) {
            if (value < 0) {
                throw new IllegalArgumentException(label + " must not be negative: " + value);
            }
        }

        interface PanelFactory<PanelType extends Panel> {
            PanelType createNew(Supplier<String> id, IntBinaryOperator x, IntBinaryOperator y, IntBinaryOperator width,
                                IntBinaryOperator height, Layout layout, Supplier<Background> background,
                                Supplier<Float> opacity, Supplier<Boolean> open,
                                List<IntBiFunction<Component>> content, List<Style> styles,
                                Supplier<Panel> tooltip, ScrollDirection scrollDirection,
                                boolean grabsMouseWheel, Supplier<Float> scrollSpeed,
                                boolean ignoreMouseInput, int paddingTop, int paddingBottom, int paddingLeft,
                                int paddingRight, HoverAction hoverAction);
        }
    }

    /**
     * Builds a {@link Panel}. Obtain one with {@link Panel#panelBuilder(String)} or
     * {@link Panel#panelBuilder(Supplier)}.
     *
     * <p>{@link #size(int, int) size(...)} is required and is checked by {@link #build()}. All other properties are
     * optional: the panel is placed at (0, 0), arranges its content vertically, has no background, no tooltip and
     * no styles, is fully opaque, has no padding, is shown, scrolls vertically, grabs the mouse wheel, scrolls with it
     * at the normal speed, takes mouse input and does nothing when hovered.
     */
    public static class Builder extends BaseBuilder<Panel, Builder> {
        private Builder(Supplier<String> id) {
            super(id);
        }

        @Override
        public Panel build() {
            return doBuild(Panel::new);
        }
    }
}
