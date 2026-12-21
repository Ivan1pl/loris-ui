package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Line;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.renderer.ImGuiColors;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImDrawFlags;
import imgui.flag.ImGuiCol;

public class LineRenderer extends Renderer<Line> {
    @Override
    public void render(Line component, int w, int h, RendererProvider rendererProvider,
                       BundleKeyResolver bundleKeyResolver, boolean topLevel, boolean enableInput,
                       boolean ignoreMouseInput) {
        int color = packedColor(component.getColor());
        boolean opaque = color >>> 24 == 0xFF;
        LineGeometry geometry = LineGeometry.of(component, w, h, opaque);
        float originX = ImGui.getCursorScreenPosX();
        float originY = ImGui.getCursorScreenPosY();
        ImDrawList drawList = ImGui.getWindowDrawList();
        for (float[] stroke : geometry.getStrokes()) {
            drawStroke(drawList, stroke, originX, originY, geometry.getThickness(), color);
        }
        if (geometry.getHead() != null) {
            addPath(drawList, geometry.getHead(), originX, originY);
            switch (geometry.getHeadStyle()) {
                case FILLED -> drawList.pathFillConvex(color);
                case OPEN -> drawList.pathFillConcave(color);
                case HOLLOW -> drawList.pathStroke(color, ImDrawFlags.Closed, geometry.getThickness());
            }
        }
        ImGui.dummy(Math.max(geometry.getWidth(), 1), Math.max(geometry.getHeight(), 1));
    }

    // The color with the alpha of the current style, which dims the content of a disabled widget
    private static int packedColor(Color color) {
        if (color == null) {
            return ImGui.getColorU32(ImGuiCol.Text);
        }
        return ImGui.getColorU32(ImGuiColors.toLinear(color.getR()), ImGuiColors.toLinear(color.getG()),
                ImGuiColors.toLinear(color.getB()), color.getA());
    }

    // Dear ImGui smooths all four edges of a filled quad, but not the two ends of a stroke, so a straight piece is
    // drawn as a quad
    private static void drawStroke(ImDrawList drawList, float[] stroke, float originX, float originY, float thickness,
                                   int color) {
        if (stroke.length > 4) {
            addPath(drawList, stroke, originX, originY);
            drawList.pathStroke(color, ImDrawFlags.None, thickness);
            return;
        }
        float startX = originX + stroke[0];
        float startY = originY + stroke[1];
        float endX = originX + stroke[2];
        float endY = originY + stroke[3];
        float scale = thickness / 2f / (float) Math.hypot(endX - startX, endY - startY);
        float sideX = -(endY - startY) * scale;
        float sideY = (endX - startX) * scale;
        drawList.addQuadFilled(startX - sideX, startY - sideY, endX - sideX, endY - sideY, endX + sideX, endY + sideY,
                startX + sideX, startY + sideY, color);
    }

    private static void addPath(ImDrawList drawList, float[] points, float originX, float originY) {
        for (int i = 0; i < points.length; i += 2) {
            drawList.pathLineTo(originX + points[i], originY + points[i + 1]);
        }
    }
}
