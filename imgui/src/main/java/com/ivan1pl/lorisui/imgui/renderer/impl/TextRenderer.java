package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Text;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.ImGuiFont;
import com.ivan1pl.lorisui.imgui.renderer.ImGuiColors;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiWindowFlags;

import java.util.ArrayList;
import java.util.List;

public class TextRenderer extends Renderer<Text> {
    // Without NoScrollWithMouse a text wider than its window takes the sideways wheel instead of the panel around it
    private static final int FLAGS_CHILD =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoScrollWithMouse |
            ImGuiWindowFlags.NoBackground;
    private static final float MIN_CHILD_WIDTH = 4f;
    // The underline's thickness and the gap between it and the bottom of its line of text, as parts of the font size.
    // The font's own baseline and underline metrics cannot be read through imgui-java, so the underline is placed
    // where fonts usually have it, a little below the baseline.
    private static final float UNDERLINE_THICKNESS = 0.06f;
    private static final float UNDERLINE_GAP = 0.1f;

    private final ImVec2 textSize = new ImVec2();

    @Override
    public void render(Text component, int w, int h, RendererProvider rendererProvider,
                       BundleKeyResolver bundleKeyResolver, boolean topLevel, boolean enableInput,
                       boolean ignoreMouseInput) {
        if (component.getFont() != null) {
            ((ImGuiFont) component.getFont()).useFont(
                    () -> doRender(component, w, bundleKeyResolver, enableInput, ignoreMouseInput));
        } else {
            doRender(component, w, bundleKeyResolver, enableInput, ignoreMouseInput);
        }
    }

    private void doRender(Text component, int w, BundleKeyResolver bundleKeyResolver, boolean enableInput,
                          boolean ignoreMouseInput) {
        int flags = FLAGS_CHILD | WindowInputFlags.of(enableInput, ignoreMouseInput);
        int width = component.getWidth(w);
        // The text is drawn below a vertical frame padding, like text aligned to a framed widget, and the same
        // padding follows it.
        float padding = ImGui.getStyle().getFramePaddingY();
        float y = padding;
        float height = 2f * padding;
        List<String> texts = fitText(component.getText(bundleKeyResolver), component.getWrapMode(), width);
        List<Block> blocks = new ArrayList<>();
        for (String text : texts) {
            ImVec2 size = measure(text);
            blocks.add(new Block(text, alignOffset(component.getAlign(), width, size.x), y));
            y += size.y;
            height += size.y;
        }
        boolean underline = component.isUnderline();
        // Rejects invalid supplied values, so it is called before the window begins
        Effects effects = readEffects(component);
        // The effects may leave the text's own window, but not the visible part of the window it is drawn in
        TextEffects.Area allowedArea = clipArea(ImGui.getWindowDrawList());
        boolean visible = ImGui.beginChild(component + "_text", width, height, false, flags);
        if (visible) {
            drawEffects(effects, blocks, TextEffects.glyphCount(texts), underline, allowedArea);
        }
        Color color = component.getColor();
        if (color != null) {
            ImGuiColors.pushStyleColor(ImGuiCol.Text, color);
        }
        for (Block block : blocks) {
            ImGui.setCursorPos(block.x(), block.y());
            ImGui.textUnformatted(block.text());
            if (underline) {
                underline(block.text(), truncate(ImGui.getItemRectMinX()), truncate(ImGui.getItemRectMinY()),
                        ImGui.getColorU32(ImGuiCol.Text));
            }
        }
        if (color != null) {
            ImGui.popStyleColor();
        }
        ImGui.endChild();
    }

    private static Effects readEffects(Text component) {
        return new Effects(component.getOutlineColor(), component.getOutlineThickness(), component.getShadowColor(),
                Math.round(component.getShadowOffsetX()), Math.round(component.getShadowOffsetY()));
    }

    // Draws all of the shadow before the outline, and both before any letters, so the effects of one line never cover
    // the letters of another.
    private void drawEffects(Effects effects, List<Block> blocks, long glyphCount, boolean underline,
                             TextEffects.Area allowedArea) {
        boolean shadow = effects.shadowColor() != null;
        int thickness = effects.outlineColor() == null ? 0
                : TextEffects.outlineThickness(effects.outlineThickness(), glyphCount, shadow);
        if (shadow && (thickness > 0 || TextEffects.fitsShadow(glyphCount))) {
            int shiftX = effects.shadowOffsetX();
            int shiftY = effects.shadowOffsetY();
            drawEffect(blocks, underline, TextEffects.shadowOffsets(thickness), shiftX, shiftY, effects.shadowColor(),
                    TextEffects.clipArea(windowArea(), thickness, shiftX, shiftY, allowedArea));
        }
        if (thickness > 0) {
            drawEffect(blocks, underline, TextEffects.outlineOffsets(thickness), 0, 0, effects.outlineColor(),
                    TextEffects.clipArea(windowArea(), thickness, 0, 0, allowedArea));
        }
    }

    // Draws a copy of the text at every offset, moved by the shift, with the draw list only, so the copies take no
    // room in the layout. The clip area is null when nothing of the effect is visible.
    private void drawEffect(List<Block> blocks, boolean underline, List<TextEffects.Offset> offsets, int shiftX,
                            int shiftY, Color color, TextEffects.Area clipArea) {
        if (clipArea == null) {
            return;
        }
        int packedColor = ImGui.getColorU32(ImGuiColors.toLinear(color.getR()), ImGuiColors.toLinear(color.getG()),
                ImGuiColors.toLinear(color.getB()), color.getA());
        float windowX = ImGui.getWindowPosX();
        float windowY = ImGui.getWindowPosY();
        ImDrawList drawList = ImGui.getWindowDrawList();
        drawList.pushClipRect(clipArea.minX(), clipArea.minY(), clipArea.maxX(), clipArea.maxY(), false);
        for (Block block : blocks) {
            // Dear ImGui truncates the position of the letters too
            float x = truncate(windowX + block.x()) + shiftX;
            float y = truncate(windowY + block.y()) + shiftY;
            for (TextEffects.Offset offset : offsets) {
                drawList.addText(x + offset.x(), y + offset.y(), packedColor, block.text());
                if (underline) {
                    underline(block.text(), x + offset.x(), y + offset.y(), packedColor);
                }
            }
        }
        drawList.popClipRect();
    }

    private static TextEffects.Area clipArea(ImDrawList drawList) {
        return new TextEffects.Area(drawList.getClipRectMinX(), drawList.getClipRectMinY(),
                drawList.getClipRectMaxX(), drawList.getClipRectMaxY());
    }

    private static TextEffects.Area windowArea() {
        float x = ImGui.getWindowPosX();
        float y = ImGui.getWindowPosY();
        return new TextEffects.Area(x, y, x + ImGui.getWindowWidth(), y + ImGui.getWindowHeight());
    }

    // The blocks of text to draw below each other, each aligned on its own: the whole text when it is not wrapped,
    // otherwise its fitted lines.
    private List<String> fitText(String text, Text.WrapMode wrapMode, int width) {
        return switch (wrapMode) {
            case NO_WRAP -> List.of(text);
            case ELLIPSIS -> TextFitting.ellipsize(text, areaWidth(width), line -> measure(line).x);
            case WORD_WRAP -> TextFitting.wrap(text, areaWidth(width), line -> measure(line).x);
        };
    }

    // The width Dear ImGui gives the child window: a width of 0 or less is relative to the available width.
    private static float areaWidth(int width) {
        return width > 0 ? width : Math.max(ImGui.getContentRegionAvailX() + width, MIN_CHILD_WIDTH);
    }

    private static float alignOffset(Text.Align align, int width, float textWidth) {
        if (width <= 0) {
            return 0f;
        }
        return switch (align) {
            case LEFT -> 0f;
            case RIGHT -> width - textWidth;
            case CENTER -> (width - textWidth) / 2f;
        };
    }

    // Underlines every line of a block drawn at the given position, in whole pixels. Dear ImGui draws the lines of a
    // block one font size apart, left-aligned.
    private void underline(String block, float left, float blockTop, int color) {
        float lineHeight = ImGui.getTextLineHeight();
        float thickness = Math.max(1f, Math.round(lineHeight * UNDERLINE_THICKNESS));
        float top = blockTop + lineHeight - Math.round(lineHeight * UNDERLINE_GAP) - thickness;
        ImDrawList drawList = ImGui.getWindowDrawList();
        for (String line : block.split("\n", -1)) {
            float lineWidth = measure(line).x;
            if (lineWidth > 0f) {
                drawList.addRectFilled(left, top, left + lineWidth, top + thickness, color);
            }
            top += lineHeight;
        }
    }

    private static float truncate(float value) {
        return (int) value;
    }

    private ImVec2 measure(String text) {
        ImGui.calcTextSize(textSize, text, false, Float.POSITIVE_INFINITY);
        return textSize;
    }

    // Text to draw in one piece, at a position in the text's window.
    private record Block(String text, float x, float y) {}

    // The effect properties of a text, read once per draw. A null color means that there is no such effect.
    private record Effects(Color outlineColor, float outlineThickness, Color shadowColor, int shadowOffsetX,
                           int shadowOffsetY) {}
}
