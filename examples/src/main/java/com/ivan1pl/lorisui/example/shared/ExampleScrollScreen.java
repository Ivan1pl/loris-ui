package com.ivan1pl.lorisui.example.shared;

import com.ivan1pl.lorisui.api.component.*;
import com.ivan1pl.lorisui.api.font.Font;
import com.ivan1pl.lorisui.api.screen.LorisScreen;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ExampleScrollScreen extends LorisScreen {
    private static final int LINE_COUNT = 30;
    private static final int CELL_COUNT = 12;
    private static final int WIDE_ROW_COUNT = 6;
    private static final float MIN_SCROLL_SPEED = 0.25f;
    private static final float MAX_SCROLL_SPEED = 4f;
    private final Panel scrollPanel;
    private final Panel stripPanel;
    private final Panel bothPanel;
    private final Panel nonePanel;
    private final ModalPopup modalPopup;
    private final Panel panel;
    private boolean modalOpen;
    private float verticalScrollSpeed = 1f;
    private float stripScrollSpeed = 1f;

    public ExampleScrollScreen(Font font, Runnable backAction) {
        Objects.requireNonNull(backAction, "backAction");
        // Scrolls only horizontally inside the panel that scrolls vertically, so it shows which of the two the wheel
        // scrolls
        Panel.Builder stripPanelBuilder = Panel.panelBuilder("scroll_strip")
                .size(540, 50)
                .layout(Layout.HORIZONTAL)
                .scrollDirection(ScrollDirection.HORIZONTAL)
                .scrollSpeed(() -> stripScrollSpeed);
        for (int cell = 1; cell <= CELL_COUNT; cell++) {
            stripPanelBuilder.addContent(Text.builder()
                    .width(90)
                    .font(font)
                    .text("Cell " + cell)
                    .build());
        }
        this.stripPanel = stripPanelBuilder.build();
        Panel.Builder scrollPanelBuilder = Panel.panelBuilder("scroll_content")
                .size(570, 200)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_TAB_CONTENT)
                .padding(10)
                .paddingRight(0)
                .scrollSpeed(() -> verticalScrollSpeed)
                .addStyle(ExampleScreen.SCROLLBAR_STYLE)
                .addContent(stripPanel);
        for (int line = 1; line <= LINE_COUNT; line++) {
            scrollPanelBuilder.addContent(Text.builder()
                    .width(560)
                    .font(font)
                    .text("Line " + line)
                    .build());
        }
        this.scrollPanel = scrollPanelBuilder.build();
        this.bothPanel = createWidePanel("scroll_both", ScrollDirection.BOTH, font);
        this.nonePanel = createWidePanel("scroll_none", ScrollDirection.NONE, font);
        // Unpadded, so it shows that the background stays in place while the content scrolls
        ModalPopup.Builder modalPopupBuilder = ModalPopup.popupBuilder("scroll_modal")
                .size(300, 200)
                .position((w, _) -> w / 2 - 150, (_, h) -> h / 2 - 100)
                .layout(Layout.VERTICAL)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_PANEL_BG)
                .addStyle(ExampleScreen.SCROLLBAR_STYLE)
                .open(() -> modalOpen);
        for (int line = 1; line <= LINE_COUNT; line++) {
            modalPopupBuilder.addContent(Text.builder()
                    .width(285)
                    .font(font)
                    .text("Modal line " + line)
                    .build());
        }
        this.modalPopup = modalPopupBuilder
                .addContent(ExampleFocusScreen.createTextButton("scroll_modal_close", 90, "global.closeModal",
                        () -> modalOpen = false, font))
                .build();
        this.panel = Panel.panelBuilder("scroll_panel")
                .size(600, 510)
                .position((w, _) -> w / 2 - 300, (_, h) -> h / 2 - 255)
                .layout(Layout.VERTICAL)
                .padding(15)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_PANEL_BG)
                .addContent(Panel.panelBuilder("scroll_buttons")
                        .size(570, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(ExampleFocusScreen.createTextButton("scroll_top", 90, "global.scrollTop",
                                () -> scrollPanel.setVerticalScrollPosition(0f), font))
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(ExampleFocusScreen.createTextButton("scroll_middle", 90, "global.scrollMiddle",
                                () -> scrollPanel.setVerticalScrollPosition(0.5f), font))
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(ExampleFocusScreen.createTextButton("scroll_bottom", 90, "global.scrollBottom",
                                () -> scrollPanel.setVerticalScrollPosition(1f), font))
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(ExampleFocusScreen.createTextButton("scroll_bottom_delayed", 140,
                                "global.scrollBottomDelayed", this::scheduleBottomRequest, font))
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(ExampleFocusScreen.createTextButton("scroll_back", 90, "global.back", backAction,
                                font))
                        .build())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(scrollPanel)
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(Panel.panelBuilder("scroll_speeds")
                        .size(570, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(createSpeedControl("scroll_vertical_speed", "global.scrollVerticalSpeed",
                                () -> verticalScrollSpeed, speed -> verticalScrollSpeed = speed, font))
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(createSpeedControl("scroll_strip_speed", "global.scrollStripSpeed",
                                () -> stripScrollSpeed, speed -> stripScrollSpeed = speed, font))
                        .build())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(Panel.panelBuilder("scroll_directions")
                        .size(570, 110)
                        .layout(Layout.HORIZONTAL)
                        .addContent(bothPanel)
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(nonePanel)
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(Panel.panelBuilder("scroll_direction_buttons")
                                .size(90, 110)
                                .addContent(ExampleFocusScreen.createTextButton("scroll_start", 90,
                                        "global.scrollStart", () -> requestCorner(0f), font))
                                .addContent(Spacer.builder()
                                        .height(10)
                                        .build())
                                .addContent(ExampleFocusScreen.createTextButton("scroll_end", 90, "global.scrollEnd",
                                        () -> requestCorner(1f), font))
                                .build())
                        .build())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                // The status rows are below the panels they report, so their positions are the ones reported in this
                // frame. The modal is drawn after this panel, so its position lags one frame
                .addContent(Text.builder()
                        .width(570)
                        .font(font)
                        .localizedText("global.scrollStripPosition")
                        .append(" ")
                        .append(() -> formatNumber(stripPanel.getHorizontalScrollPosition()))
                        .append("   ")
                        .appendLocalized("global.scrollBothPosition")
                        .append(" ")
                        .append(() -> formatPositions(bothPanel))
                        .append("   ")
                        .appendLocalized("global.scrollNonePosition")
                        .append(" ")
                        .append(() -> formatPositions(nonePanel))
                        .build())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(Panel.panelBuilder("scroll_status")
                        .size(570, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(Text.builder()
                                .width(470)
                                .font(font)
                                .localizedText("global.scrollPosition")
                                .append(" ")
                                .append(() -> formatNumber(scrollPanel.getVerticalScrollPosition()))
                                .append("   ")
                                .appendLocalized("global.scrollModalPosition")
                                .append(" ")
                                .append(() -> formatNumber(modalPopup.getVerticalScrollPosition()))
                                .build())
                        .addContent(Spacer.builder()
                                .width(10)
                                .build())
                        .addContent(ExampleFocusScreen.createTextButton("scroll_modal_open", 90, "global.scrollModal",
                                this::openModal, font))
                        .build())
                .build();
    }

    @Override
    public void onStartScreen() {
        scrollPanel.setVerticalScrollPosition(1f);
    }

    @Override
    public void onEndScreen() {
    }

    @Override
    protected List<Component> layout() {
        return List.of(panel, modalPopup);
    }

    private void openModal() {
        modalOpen = true;
        modalPopup.setVerticalScrollPosition(1f);
    }

    // Requests both directions of every panel of the directions row, also of the one that does not scroll, and the
    // only direction of the strip
    private void requestCorner(float position) {
        stripPanel.setHorizontalScrollPosition(position);
        for (Panel widePanel : List.of(bothPanel, nonePanel)) {
            widePanel.setHorizontalScrollPosition(position);
            widePanel.setVerticalScrollPosition(position);
        }
    }

    // A label with the current speed and two buttons that halve and double it, so the normal speed is met exactly
    private static Panel createSpeedControl(String id, String textKey, Supplier<Float> speed,
                                            Consumer<Float> speedSetter, Font font) {
        return Panel.panelBuilder(id)
                .size(280, 30)
                .layout(Layout.HORIZONTAL)
                .addContent(Text.builder()
                        .width(210)
                        .font(font)
                        .localizedText(textKey)
                        .append(" ")
                        .append(() -> formatNumber(speed.get()))
                        .build())
                .addContent(createSpeedButton(id + "_minus", "-", () -> speed.get() > MIN_SCROLL_SPEED,
                        () -> speedSetter.accept(speed.get() / 2), font))
                .addContent(Spacer.builder()
                        .width(10)
                        .build())
                .addContent(createSpeedButton(id + "_plus", "+", () -> speed.get() < MAX_SCROLL_SPEED,
                        () -> speedSetter.accept(speed.get() * 2), font))
                .build();
    }

    private static Button createSpeedButton(String id, String text, Supplier<Boolean> enabled, Runnable action,
                                            Font font) {
        return Button.buttonBuilder(id)
                .size(30, 30)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON)
                .hoveredBackgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON_H)
                .activeBackgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON_A)
                .disabledBackgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON_D)
                .enabled(enabled)
                .action(action)
                .addContent(Text.builder()
                        .width(30)
                        .align(Text.Align.CENTER)
                        .font(font)
                        .text(text)
                        .build())
                .build();
    }

    // Wider and taller than its panel, with a marker at each end of every row
    private static Panel createWidePanel(String id, ScrollDirection scrollDirection, Font font) {
        Panel.Builder builder = Panel.panelBuilder(id)
                .size(230, 110)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_TAB_CONTENT)
                .addStyle(ExampleScreen.SCROLLBAR_STYLE)
                .scrollDirection(scrollDirection);
        for (int row = 1; row <= WIDE_ROW_COUNT; row++) {
            builder.addContent(Panel.panelBuilder(id + "_row_" + row)
                    .size(400, 30)
                    .layout(Layout.HORIZONTAL)
                    .addContent(Text.builder()
                            .width(200)
                            .font(font)
                            .text("Row " + row + " start")
                            .build())
                    .addContent(Text.builder()
                            .width(200)
                            .align(Text.Align.RIGHT)
                            .font(font)
                            .text("end " + row)
                            .build())
                    .build());
        }
        return builder.build();
    }

    private static String formatPositions(Panel panel) {
        return formatNumber(panel.getHorizontalScrollPosition()) + ", "
                + formatNumber(panel.getVerticalScrollPosition());
    }

    private static String formatNumber(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    // Sent from a timer thread rather than the UI thread, to exercise the any-thread contract of the request
    private void scheduleBottomRequest() {
        CompletableFuture.delayedExecutor(3, TimeUnit.SECONDS).execute(() -> scrollPanel.setVerticalScrollPosition(1f));
    }
}
