package com.ivan1pl.lorisui.example.shared;

import com.ivan1pl.lorisui.api.component.*;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.font.Font;
import com.ivan1pl.lorisui.api.screen.LorisScreen;

import java.util.List;
import java.util.Objects;

public class ExampleImageScreen extends LorisScreen {
    private static final int DRAWING_WIDTH = 570;
    private static final int DRAWING_HEIGHT = 230;
    private static final int ROTATION_STEP = 5;
    private static final List<Tint> TINTS = List.of(
            new Tint("none", null),
            new Tint("red", Color.RED),
            new Tint("green", Color.GREEN),
            new Tint("blue", Color.BLUE),
            new Tint("half-transparent white", Color.WHITE.withA(0.5f)));
    private final Panel panel;
    private int rotation;
    private Tint tint = TINTS.getFirst();

    public ExampleImageScreen(Font font, Runnable backAction) {
        Objects.requireNonNull(backAction, "backAction");
        this.panel = Panel.panelBuilder("image_panel")
                .size(600, 380)
                .position((w, _) -> w / 2 - 300, (_, h) -> h / 2 - 190)
                .layout(Layout.VERTICAL)
                .padding(15)
                .backgroundImage("/textures/textures.png", ExampleScreen.IMAGE_MODE_PANEL_BG)
                .addContent(Panel.panelBuilder("image_buttons")
                        .size(DRAWING_WIDTH, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(ExampleFocusScreen.createTextButton("image_rotate_left", 130,
                                "global.imageRotateLeft", () -> rotate(-ROTATION_STEP), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("image_rotate_right", 130,
                                "global.imageRotateRight", () -> rotate(ROTATION_STEP), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("image_tint", 90, "global.imageTint",
                                () -> tint = TINTS.get((TINTS.indexOf(tint) + 1) % TINTS.size()), font))
                        .addContent(createGap())
                        .addContent(ExampleFocusScreen.createTextButton("image_reset", 90, "global.reset",
                                this::reset, font))
                        .build())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(createDrawing())
                .addContent(Spacer.builder()
                        .height(10)
                        .build())
                .addContent(Text.builder()
                        .width(DRAWING_WIDTH)
                        .font(font)
                        .localizedText("global.imageRotation")
                        .append(" ")
                        .append(() -> rotation + "°, ")
                        .appendLocalized("global.imageTintName")
                        .append(" ")
                        .append(() -> tint.name())
                        .build())
                .addContent(Spacer.builder()
                        .height(5)
                        .build())
                .addContent(Panel.panelBuilder("image_bottom")
                        .size(DRAWING_WIDTH, 30)
                        .layout(Layout.HORIZONTAL)
                        .addContent(ExampleFocusScreen.createTextButton("image_back", 90, "global.back", backAction,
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

    // The offsets leave the images room to turn: at no angle does one leave the drawing or reach the other
    private Panel createDrawing() {
        return Panel.panelBuilder("image_drawing")
                .size(DRAWING_WIDTH, DRAWING_HEIGHT)
                .layout(Layout.HORIZONTAL)
                .scrollDirection(ScrollDirection.NONE)
                .backgroundColor(new Color(0.12f, 0.12f, 0.12f, 1f))
                // Its top and bottom edges differ, so its direction shows after quarter turns too
                .addContent(styledImage()
                        .size(100, 100)
                        .image("/textures/textures.png", ImageMode.sprite(40, 40, 6))
                        .offset(50, 65)
                        .build())
                .addContent(styledImage()
                        .size(200, 100)
                        .image("/textures/textures.png", ExampleScreen.IMAGE_MODE_PANEL_BG)
                        .offset(135, 65)
                        .build())
                .build();
    }

    private Image.Builder styledImage() {
        return Image.builder()
                // The white mask lightens the dark texture, so that the tints show
                .mask(null, null, Color.WHITE)
                .rotation(() -> (float) rotation)
                .tint(() -> tint.color());
    }

    private void rotate(int degrees) {
        rotation = Math.floorMod(rotation + degrees, 360);
    }

    private void reset() {
        rotation = 0;
        tint = TINTS.getFirst();
    }

    private static Spacer createGap() {
        return Spacer.builder()
                .width(10)
                .build();
    }

    // A null color for no tint
    private record Tint(String name, Color color) {
    }
}
