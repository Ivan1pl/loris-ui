/**
 * Provides the components that make up a LorisUI screen: panels, buttons, popups, tabbed panels, text, images,
 * inputs and other widgets.
 *
 * <p>Every component implements the {@link com.ivan1pl.lorisui.api.component.Component} marker interface and is
 * created through a builder obtained from a static factory on its class, for example
 * {@link com.ivan1pl.lorisui.api.component.Panel#panelBuilder(String)} or
 * {@link com.ivan1pl.lorisui.api.component.Spacer#builder()}; the built-in components cannot be constructed
 * directly. A screen's component tree is a list of top-level components, usually panels; a panel arranges its
 * content horizontally, vertically or on top of each other ({@link com.ivan1pl.lorisui.api.component.Layout}).
 *
 * <p>Properties that may change while the UI is shown (text, colors, sizes, positions, visibility, content) can be
 * given either as constants or as functions, such as {@link java.util.function.Supplier}s or functions of the
 * screen size. Functions are evaluated each time the component is drawn, so a component tree built once can follow
 * changing game state.
 *
 * <p>Sizes and positions, including the screen size, are in UI pixels. One UI pixel spans as many logical window
 * pixels, the units of the window coordinates the host measures the window in, as the backend's display scale
 * ({@link com.ivan1pl.lorisui.api.backend.Backend#setDisplayScale(float)}), so at the default display scale of 1 the
 * two are the same. The screen size is the window size divided by the display scale, rounded to whole UI pixels.
 * Where the windowing system measures windows in points, as on macOS and Wayland, a logical window pixel spans as
 * many physical pixels as the display's scale factor; elsewhere it is one physical pixel. Texture and image-file
 * dimensions stay in image pixels; the drawn size of an
 * {@link com.ivan1pl.lorisui.api.component.Image} is in UI pixels. Panel and tabbed panel size functions
 * ({@link java.util.function.IntBinaryOperator}) and panel content functions
 * ({@link com.ivan1pl.lorisui.api.core.IntBiFunction}) receive the screen width and height, also for panels nested
 * in other panels, and so do the position functions of top-level panels and popups (a nested panel is placed by
 * its parent's layout). The tab-label functions of a {@link com.ivan1pl.lorisui.api.component.TabbedPanel} are the
 * exception: they receive the tab button's width and height and are called only when that width has changed.
 *
 * <p>A {@link com.ivan1pl.lorisui.api.component.Canvas} shows a pixel image that the application edits, from any
 * thread, and reports mouse clicks, drags and wheel motion in image-pixel coordinates through its
 * {@link com.ivan1pl.lorisui.api.component.Canvas.ClickAction},
 * {@link com.ivan1pl.lorisui.api.component.Canvas.DragAction} and
 * {@link com.ivan1pl.lorisui.api.component.Canvas.WheelAction} callbacks, with the pressed
 * {@link com.ivan1pl.lorisui.api.component.MouseButton}.
 *
 * <p>A {@link com.ivan1pl.lorisui.api.component.Line} and an {@link com.ivan1pl.lorisui.api.component.Arrow} connect
 * points with straight segments, for example between the components of a panel with
 * {@link com.ivan1pl.lorisui.api.component.Layout#NONE}.
 *
 * <p>{@link com.ivan1pl.lorisui.api.component.Button}, {@link com.ivan1pl.lorisui.api.component.TextInput},
 * {@link com.ivan1pl.lorisui.api.component.NumberInput} and {@link com.ivan1pl.lorisui.api.component.ComboBox} can be
 * disabled, and then ignore the user and are skipped by keyboard navigation. Disabled inputs and combo boxes are
 * drawn dimmed; a disabled button is drawn with its disabled background when one is set. They are
 * {@link com.ivan1pl.lorisui.api.component.Focusable}: an application reads whether one has the keyboard focus with
 * {@link com.ivan1pl.lorisui.api.component.Focusable#isFocused()} and requests the focus for it with
 * {@link com.ivan1pl.lorisui.api.component.Focusable#setRequestsFocus(boolean)}, from any thread. Text and number
 * inputs report Enter that ends their editing through their submit action, set with
 * {@link com.ivan1pl.lorisui.api.component.TextInput.Builder#submitAction(Runnable)} and
 * {@link com.ivan1pl.lorisui.api.component.NumberInput.Builder#submitAction(Runnable)}. A canvas never takes the
 * focus.
 *
 * <p>Panels, and so buttons and popups, scroll content that does not fit in the directions of their
 * {@link com.ivan1pl.lorisui.api.component.ScrollDirection}. They report how far their content is scrolled and
 * accept a requested scroll position from any thread, vertically with
 * {@link com.ivan1pl.lorisui.api.component.Panel#getVerticalScrollPosition()} and
 * {@link com.ivan1pl.lorisui.api.component.Panel#setVerticalScrollPosition(float)} and horizontally with
 * {@link com.ivan1pl.lorisui.api.component.Panel#getHorizontalScrollPosition()} and
 * {@link com.ivan1pl.lorisui.api.component.Panel#setHorizontalScrollPosition(float)}.
 *
 * <p>Null handling is uniform across builders: required arguments must not be null and are checked when the setter
 * is called, or in {@code build()} for required properties that have no default; setters taking a
 * {@code Supplier} reject {@code null}; constant overloads of optional properties accept {@code null} to keep the
 * toolkit default or, for backgrounds, to draw no background.
 */
package com.ivan1pl.lorisui.api.component;
