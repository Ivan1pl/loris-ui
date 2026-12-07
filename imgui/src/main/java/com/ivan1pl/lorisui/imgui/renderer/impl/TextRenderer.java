package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Text;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.ImGuiFont;
import com.ivan1pl.lorisui.imgui.renderer.ImGuiColors;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
import imgui.ImGui;
import imgui.ImVec2;
import imgui.flag.ImGuiCol;
import imgui.flag.ImGuiWindowFlags;

import java.util.List;

public class TextRenderer extends Renderer<Text> {
    private static final int FLAGS_CHILD =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoBackground;
    private static final float MIN_CHILD_WIDTH = 4f;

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
        List<String> blocks = fitText(component.getText(bundleKeyResolver), component.getWrapMode(), width);
        // The text is drawn below a vertical frame padding, like text aligned to a framed widget, and the same
        // padding follows it.
        float padding = ImGui.getStyle().getFramePaddingY();
        float height = 2f * padding;
        for (String block : blocks) {
            height += measure(block).y;
        }
        ImGui.beginChild(component + "_text", width, height, false, flags);
        Color color = component.getColor();
        if (color != null) {
            ImGuiColors.pushStyleColor(ImGuiCol.Text, color);
        }
        float y = padding;
        for (String block : blocks) {
            ImVec2 size = measure(block);
            ImGui.setCursorPos(alignOffset(component.getAlign(), width, size.x), y);
            ImGui.textUnformatted(block);
            y += size.y;
        }
        if (color != null) {
            ImGui.popStyleColor();
        }
        ImGui.endChild();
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

    private ImVec2 measure(String text) {
        ImGui.calcTextSize(textSize, text, false, Float.POSITIVE_INFINITY);
        return textSize;
    }
}
