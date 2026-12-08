package com.ivan1pl.lorisui.api.component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.IntBinaryOperator;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * A component that shows one of several tabs, selected with a bar of tab buttons along its top edge.
 *
 * <p>The tab bar spans the full width of the tabbed panel and splits it equally among the tab buttons, in the order
 * the tabs were added. When the width is not divisible by the number of tabs, the first tabs are one pixel wider,
 * so the buttons fill the whole width. The content of the selected tab is shown below the tab bar. The first tab is
 * selected initially; clicking another tab's button, or calling {@link #setTabIndex(int)}, selects that tab.
 *
 * <p>The size of the tabbed panel may change while it is shown, and the tab buttons follow its width. The label of a
 * tab is created from the width and height of the tab's button when the tab bar is first drawn, and again each time
 * the button's width has changed; between these calls the same label is shown.
 *
 * <p>Create a tabbed panel with {@link #builder()}.
 */
public class TabbedPanel implements Component {
    private final IntBinaryOperator width;
    private final IntBinaryOperator height;
    private final int tabBarHeight;
    private final Panel tabsPanel;
    private final List<Supplier<Component>> tabsContents;
    private volatile int tabIndex = 0;

    private TabbedPanel(IntBinaryOperator width, IntBinaryOperator height, int tabBarHeight,
                        List<BiFunction<Integer, Integer, Component>> tabs, List<Background> tabsBackgrounds,
                        List<Background> tabsHoveredBackgrounds, List<Background> tabsActiveBackgrounds,
                        List<Background> tabsSelectedBackground, List<Supplier<Component>> tabsContents) {
        this.width = width;
        this.height = height;
        this.tabBarHeight = tabBarHeight;
        this.tabsContents = tabsContents;

        var builder = Panel.panelBuilder(this::toString)
                .size(width, (_, _) -> tabBarHeight)
                .layout(Layout.HORIZONTAL);
        for (int i = 0; i < tabs.size(); ++i) {
            int tabIndex = i;
            TabLabel tabLabel = new TabLabel(tabs.get(i), tabBarHeight);
            builder.addContent(Button.buttonBuilder(() -> "btn_" + this + "_" + tabIndex)
                    .size((w, h) -> getTabWidth(tabIndex, w, h), (_, _) -> tabBarHeight)
                    .background(tabsBackgrounds.get(i))
                    .hoveredBackground(tabsHoveredBackgrounds.get(i))
                    .activeBackground(tabsActiveBackgrounds.get(i))
                    .disabledBackground(tabsSelectedBackground.get(i))
                    .addContent((w, h) -> tabLabel.forWidth(getTabWidth(tabIndex, w, h)))
                    .enabled(() -> this.tabIndex != tabIndex)
                    .action(() -> setTabIndex(tabIndex))
                    .build());
        }
        this.tabsPanel = builder.build();
    }

    /**
     * Returns the width of the tabbed panel for the given screen size, evaluated on each call.
     *
     * @param w screen width
     * @param h screen height
     * @return the width, in pixels
     */
    public int getWidth(int w, int h) {
        return width.applyAsInt(w, h);
    }

    /**
     * Returns the total height of the tabbed panel, including the tab bar, for the given screen size, evaluated on
     * each call.
     *
     * @param w screen width
     * @param h screen height
     * @return the height, in pixels
     */
    public int getHeight(int w, int h) {
        return height.applyAsInt(w, h);
    }

    /**
     * Returns the height of the tab bar.
     *
     * @return the tab bar height, in pixels
     */
    public int getTabBarHeight() {
        return tabBarHeight;
    }

    /**
     * Returns the panel that forms the tab bar, holding one button per tab.
     *
     * @return the tab bar panel
     */
    public Panel getTabsPanel() {
        return tabsPanel;
    }

    /**
     * Returns the content suppliers of the tabs, in the order the tabs were added. Each supplier is evaluated each
     * time its tab is drawn. Callers must not modify the list.
     *
     * @return the tab content suppliers
     */
    public List<Supplier<Component>> getTabsContents() {
        return tabsContents;
    }

    /**
     * Returns the index of the selected tab. May be called from any thread.
     *
     * @return the zero-based index of the selected tab
     */
    public int getTabIndex() {
        return tabIndex;
    }

    /**
     * Selects the tab at the given index, exactly as clicking its tab button does. May be called from any thread; the
     * selected tab is shown the next time the tabbed panel is drawn. Selecting the tab that is already selected
     * changes nothing.
     *
     * @param tabIndex the zero-based index of the tab to select, from 0 to the number of tabs minus 1
     * @throws IllegalArgumentException if {@code tabIndex} is negative or not less than the number of tabs
     */
    public void setTabIndex(int tabIndex) {
        if (tabIndex < 0 || tabIndex >= tabsContents.size()) {
            throw new IllegalArgumentException("Tab index " + tabIndex + " is outside the range 0 to "
                    + (tabsContents.size() - 1));
        }
        this.tabIndex = tabIndex;
    }

    private int getTabWidth(int index, int w, int h) {
        int tabCount = tabsContents.size();
        int panelWidth = getWidth(w, h);
        int baseTabWidth = panelWidth / tabCount;
        return index < panelWidth % tabCount ? baseTabWidth + 1 : baseTabWidth;
    }

    /**
     * Returns a new builder for a tabbed panel.
     *
     * @return a new tabbed panel builder
     */
    public static Builder builder() {
        return new Builder();
    }

    // Keeps the label between draws: backends recognize a component by its instance, so a label created anew for
    // every draw would never be recognized as the one drawn before.
    private static final class TabLabel {
        private final BiFunction<Integer, Integer, Component> factory;
        private final int height;
        private Component label;
        private int width;

        private TabLabel(BiFunction<Integer, Integer, Component> factory, int height) {
            this.factory = factory;
            this.height = height;
        }

        private Component forWidth(int width) {
            if (label == null || width != this.width) {
                label = factory.apply(width, height);
                this.width = width;
            }
            return label;
        }
    }

    /**
     * Builds a {@link TabbedPanel}. Obtain one with {@link TabbedPanel#builder()}.
     *
     * <p>At least one tab must be added with {@code addTab(...)}; {@link #build()} checks this. Set the size with
     * {@link #size(int, int) size(...)}: the width defaults to 0 and the height to 30 pixels. The tab bar is 30
     * pixels high unless set with {@link #tabBarHeight(int)}.
     */
    public static class Builder {
        private IntBinaryOperator width = (_, _) -> 0;
        private IntBinaryOperator height = (_, _) -> 30;
        private int tabBarHeight = 30;
        private final List<BiFunction<Integer, Integer, Component>> tabs = new ArrayList<>();
        private final List<Background> tabsBackgrounds = new ArrayList<>();
        private final List<Background> tabsHoveredBackgrounds = new ArrayList<>();
        private final List<Background> tabsActiveBackgrounds = new ArrayList<>();
        private final List<Background> tabsSelectedBackground = new ArrayList<>();
        private final List<Supplier<Component>> tabsContents = new ArrayList<>();

        private Builder() {}

        /**
         * Sets a fixed size of the tabbed panel.
         *
         * @param width  the width, in pixels
         * @param height the total height, including the tab bar, in pixels
         * @return this builder
         */
        public Builder size(int width, int height) {
            return size((_, _) -> width, (_, _) -> height);
        }

        /**
         * Sets the size of the tabbed panel from suppliers, evaluated each time the tabbed panel is drawn.
         *
         * @param width  supplies the width, in pixels; must not be null
         * @param height supplies the total height, including the tab bar, in pixels; must not be null
         * @return this builder
         * @throws NullPointerException if {@code width} or {@code height} is {@code null}
         */
        public Builder size(IntSupplier width, IntSupplier height) {
            Objects.requireNonNull(width, "width");
            Objects.requireNonNull(height, "height");
            return size((_, _) -> width.getAsInt(), (_, _) -> height.getAsInt());
        }

        /**
         * Sets the size of the tabbed panel as functions of the screen width and height, evaluated each time the
         * tabbed panel is drawn.
         *
         * @param width  computes the width, in pixels, from the screen width and height; must not be null
         * @param height computes the total height, including the tab bar, in pixels, from the screen width and
         *               height; must not be null
         * @return this builder
         * @throws NullPointerException if {@code width} or {@code height} is {@code null}
         */
        public Builder size(IntBinaryOperator width, IntBinaryOperator height) {
            this.width = Objects.requireNonNull(width, "width");
            this.height = Objects.requireNonNull(height, "height");
            return this;
        }

        /**
         * Sets the height of the tab bar. Defaults to 30 pixels.
         *
         * @param tabBarHeight the tab bar height, in pixels
         * @return this builder
         */
        public Builder tabBarHeight(int tabBarHeight) {
            this.tabBarHeight = tabBarHeight;
            return this;
        }

        /**
         * Adds a tab with fixed content, after any tabs added before.
         *
         * @param tabLabel                   creates the content of the tab's button, such as a {@link Text} label,
         *                                   from the button's width and height in pixels, as described in the
         *                                   {@linkplain TabbedPanel class description}; must not be null and must
         *                                   not return {@code null}
         * @param tabLabelBackground         background of the tab's button, or {@code null} for no background
         * @param tabLabelHoveredBackground  background of the button while the pointer is over it, or {@code null}
         *                                   to use {@code tabLabelBackground}
         * @param tabLabelActiveBackground   background of the button while it is being pressed, or {@code null} to
         *                                   use the hovered or base background
         * @param tabLabelSelectedBackground background of the button while its tab is selected, or {@code null} to
         *                                   use {@code tabLabelBackground}
         * @param tabContents                the content shown while the tab is selected; must not be null
         * @return this builder
         * @throws NullPointerException if {@code tabLabel} or {@code tabContents} is {@code null}
         */
        public Builder addTab(BiFunction<Integer, Integer, Component> tabLabel, Background tabLabelBackground,
                              Background tabLabelHoveredBackground, Background tabLabelActiveBackground,
                              Background tabLabelSelectedBackground, Component tabContents) {
            Objects.requireNonNull(tabContents, "tabContents");
            return addTab(tabLabel, tabLabelBackground, tabLabelHoveredBackground, tabLabelActiveBackground,
                    tabLabelSelectedBackground, () -> tabContents);
        }

        /**
         * Adds a tab whose content is supplied by a function, after any tabs added before. The supplier is evaluated
         * each time the tab is drawn.
         *
         * @param tabLabel                   creates the content of the tab's button, such as a {@link Text} label,
         *                                   from the button's width and height in pixels, as described in the
         *                                   {@linkplain TabbedPanel class description}; must not be null and must
         *                                   not return {@code null}
         * @param tabLabelBackground         background of the tab's button, or {@code null} for no background
         * @param tabLabelHoveredBackground  background of the button while the pointer is over it, or {@code null}
         *                                   to use {@code tabLabelBackground}
         * @param tabLabelActiveBackground   background of the button while it is being pressed, or {@code null} to
         *                                   use the hovered or base background
         * @param tabLabelSelectedBackground background of the button while its tab is selected, or {@code null} to
         *                                   use {@code tabLabelBackground}
         * @param tabContents                supplies the content shown while the tab is selected; must not be null
         *                                   and must not return {@code null}
         * @return this builder
         * @throws NullPointerException if {@code tabLabel} or {@code tabContents} is {@code null}
         */
        public Builder addTab(BiFunction<Integer, Integer, Component> tabLabel, Background tabLabelBackground,
                              Background tabLabelHoveredBackground, Background tabLabelActiveBackground,
                              Background tabLabelSelectedBackground, Supplier<Component> tabContents) {
            Objects.requireNonNull(tabLabel, "tabLabel");
            Objects.requireNonNull(tabContents, "tabContents");
            this.tabs.add(tabLabel);
            this.tabsBackgrounds.add(tabLabelBackground);
            this.tabsHoveredBackgrounds.add(tabLabelHoveredBackground);
            this.tabsActiveBackgrounds.add(tabLabelActiveBackground);
            this.tabsSelectedBackground.add(tabLabelSelectedBackground);
            this.tabsContents.add(tabContents);
            return this;
        }

        /**
         * Builds the tabbed panel. The first tab is selected initially.
         *
         * @return a new {@link TabbedPanel}
         * @throws IllegalStateException if no tab was added
         */
        public TabbedPanel build() {
            if (tabs.isEmpty()) {
                throw new IllegalStateException("TabbedPanel requires at least one tab");
            }
            return new TabbedPanel(width, height, tabBarHeight, tabs, tabsBackgrounds, tabsHoveredBackgrounds,
                    tabsActiveBackgrounds, tabsSelectedBackground, tabsContents);
        }
    }
}
