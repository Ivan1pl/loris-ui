package com.ivan1pl.lorisui.example.shared;

import com.ivan1pl.lorisui.api.component.*;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.font.Font;
import com.ivan1pl.lorisui.api.screen.LorisScreen;

import java.util.List;
import java.util.Objects;

public class ExampleLineScreen extends LorisScreen {
    private static final int DRAWING_WIDTH = 570;
    private static final int DRAWING_HEIGHT = 320;
    private static final Color TREE_COLOR = new Color(0xFFC0894A);
    private static final List<Float> THICKNESSES = List.of(1f, 2f, 3f, 5f, 8f);
    // The translucent color shows whether pieces of a line overlap
    private static final List<Color> COLORS = List.of(Color.YELLOW, Color.WHITE, new Color(0xFF4FC3F7),
            new Color(0x80FF5252));
    private static final List<Float> HEAD_SIZES = List.of(10f, 20f, 40f);
    private static final int MOVE_STEP = 20;
    private static final int MOVE_RANGE = 100;
    private static final List<Float> OPACITIES = List.of(1f, 0.5f, 0f);
    private final Panel panel;
    private LineStyle lineStyle = LineStyle.SOLID;
    private ArrowStyle arrowStyle = ArrowStyle.FILLED;
    private float thickness = 2f;
    private Color color = COLORS.getFirst();
    // Null for the default size of the arrow style
    private Float headSize;
    private int offset;
    private int clicks;
    private float opacity = OPACITIES.getFirst();

    public ExampleLineScreen(Font font, Runnable backAction) {
        Objects.requireNonNull(backAction, "backAction");
        this.panel = Panel.panelBuilder("line_panel")
                .size(600, 470)
                .position((w, _) -> w / 2 - 300, (_, h) -> h / 2 - 235)
                .layout(Layout.VERTICAL)
                .padding(15)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_PANEL_BG)
                .addContent(Panel.panelBuilder("line_buttons")
                        .size(DRAWING_WIDTH, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(ExampleFocusScreen.createTextButton("line_style", 90, "global.lineStyle",
                                () -> lineStyle = next(List.of(LineStyle.values()), lineStyle), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("line_thickness", 110, "global.lineThickness",
                                () -> thickness = next(THICKNESSES, thickness), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("line_color", 90, "global.lineColor",
                                () -> color = next(COLORS, color), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("line_arrow_style", 90,
                                "global.lineArrowStyle",
                                () -> arrowStyle = next(List.of(ArrowStyle.values()), arrowStyle), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("line_head_size", 90, "global.lineHeadSize",
                                this::changeHeadSize, font))
                        .build())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(createDrawing(font))
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(Text.builder()
                        .width(DRAWING_WIDTH)
                        .font(font)
                        .text(this::describeStyle)
                        .build())
                .addContent(Spacer.builder()
                        .height(5)
                        .build())
                .addContent(Panel.panelBuilder("line_bottom")
                        .size(DRAWING_WIDTH, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(ExampleFocusScreen.createTextButton("line_move", 90, "global.lineMove",
                                () -> offset = (offset + MOVE_STEP) % (MOVE_RANGE + MOVE_STEP), font))
                        .addContent(createGap())
                        // Outside the drawing, which takes no input at opacity 0
                        .addContent(ExampleFocusScreen.createTextButton("line_opacity", 90, "global.lineOpacity",
                                () -> opacity = next(OPACITIES, opacity), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("line_back", 90, "global.back", backAction,
                                font))
                        .build())
                .build();
    }

    @Override
    public void onStartScreen() {
    }

    @Override
    public void onEndScreen() {
    }

    @Override
    protected List<Component> layout() {
        return List.of(panel);
    }

    private Panel createDrawing(Font font) {
        return Panel.panelBuilder("line_drawing")
                .size(DRAWING_WIDTH, DRAWING_HEIGHT)
                .layout(Layout.NONE)
                .scrollDirection(ScrollDirection.NONE)
                .backgroundColor(new Color(0.12f, 0.12f, 0.12f, 1f))
                .opacity(() -> opacity)
                // The button is below the arrow that crosses it and still takes the mouse
                .addContent(createClickArea(font))
                .addContent(styledLine()
                        .anchor(20, 20)
                        .addSegment(180, 20)
                        .build())
                .addContent(styledLine()
                        .anchor(20, 40)
                        .addSegment(70, 90)
                        .addSegment(120, 40)
                        .addSegment(180, 90)
                        .build())
                // Turns back sharply
                .addContent(styledLine()
                        .anchor(20, 120)
                        .addSegment(170, 120)
                        .addSegment(20, 150)
                        .build())
                .addContent(styledArrow()
                        .anchor(20, 190)
                        .addSegment(100, 190)
                        .addSegment(100, 280)
                        .addSegment(180, 280)
                        .build())
                .addContent(styledArrow()
                        .anchor(390, 60)
                        .addSegment(540, 60)
                        .build())
                .addContent(styledArrow()
                        .anchor(540, 100)
                        .addSegment(400, 160)
                        .build())
                // Crosses the button
                .addContent(styledArrow()
                        .anchor(290, 180)
                        .addSegment(290, 25)
                        .build())
                // Its end is moved by the "Move" button
                .addContent(styledArrow()
                        .anchor(290, 210)
                        .addSegment(() -> 240 + offset, () -> 290)
                        .build())
                // Its end follows the window size
                .addContent(styledArrow()
                        .anchor(420, 200)
                        .addSegment((w, _) -> Math.clamp(w * 5 / 8, 440, 550),
                                (_, h) -> Math.clamp(h * 2 / 5, 200, 240))
                        .build())
                // A prerequisite arrow of Cradle of Mankind's technology tree, which the buttons do not change
                .addContent(Arrow.arrowBuilder()
                        .anchor(420, 270)
                        .addSegment(480, 270)
                        .addSegment(480, 300)
                        .addSegment(540, 300)
                        .thickness(2f)
                        .headSize(6f)
                        .color(TREE_COLOR)
                        .build())
                .build();
    }

    private Component createClickArea(Font font) {
        return Panel.panelBuilder("line_click_area")
                .size(370, 170)
                .paddingLeft(220)
                .paddingTop(130)
                .scrollDirection(ScrollDirection.NONE)
                .addContent(Button.buttonBuilder("line_click")
                        .size(140, 30)
                        .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON)
                        .hoveredBackgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON_H)
                        .activeBackgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_BUTTON_A)
                        .action(() -> ++clicks)
                        .addContent(Text.builder()
                                .width(140)
                                .align(Text.Align.CENTER)
                                .font(font)
                                .localizedText("global.lineClicks")
                                .append(" ")
                                .append(() -> Integer.toString(clicks))
                                .build())
                        .build())
                .build();
    }

    private Line.Builder styledLine() {
        return Line.lineBuilder()
                .lineStyle(() -> lineStyle)
                .thickness(() -> thickness)
                .color(() -> color);
    }

    private Arrow.Builder styledArrow() {
        return Arrow.arrowBuilder()
                .lineStyle(() -> lineStyle)
                .thickness(() -> thickness)
                .color(() -> color)
                .arrowStyle(() -> arrowStyle)
                .headSize(() -> headSize);
    }

    // The default size, then every fixed one
    private void changeHeadSize() {
        if (headSize == null) {
            headSize = HEAD_SIZES.getFirst();
        } else if (headSize.equals(HEAD_SIZES.getLast())) {
            headSize = null;
        } else {
            headSize = next(HEAD_SIZES, headSize);
        }
    }

    private String describeStyle() {
        return lineStyle + ", " + thickness + " px, " + arrowStyle + ", head: "
                + (headSize == null ? "default" : headSize + " px");
    }

    private static Spacer createGap() {
        return Spacer.builder()
                .width(10)
                .build();
    }

    private static <ValueType> ValueType next(List<ValueType> values, ValueType current) {
        return values.get((values.indexOf(current) + 1) % values.size());
    }
}
