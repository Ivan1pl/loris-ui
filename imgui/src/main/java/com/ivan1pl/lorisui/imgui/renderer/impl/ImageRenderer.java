package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Image;
import com.ivan1pl.lorisui.api.component.ImageMode;
import com.ivan1pl.lorisui.api.core.Color;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.backend.TextureData;
import com.ivan1pl.lorisui.imgui.backend.impl.ImageGeometry;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
import imgui.ImDrawList;
import imgui.ImGui;
import imgui.flag.ImGuiWindowFlags;

import java.io.IOException;

public class ImageRenderer extends Renderer<Image> {
    private static final int FLAGS_CHILD =
            ImGuiWindowFlags.NoMove |
            ImGuiWindowFlags.NoTitleBar |
            ImGuiWindowFlags.NoResize |
            ImGuiWindowFlags.NoBackground;

    @Override
    public void render(Image component, int w, int h, RendererProvider rendererProvider,
                       BundleKeyResolver bundleKeyResolver, boolean topLevel, boolean enableInput,
                       boolean ignoreMouseInput) {
        int flags = FLAGS_CHILD | WindowInputFlags.of(enableInput, ignoreMouseInput);
        int width = component.getWidth();
        int height = component.getHeight();
        // Invalid supplied values and missing images fail here, before the window begins
        ImageMode imageMode = component.getImageMode();
        float rotation = component.getRotation();
        Color tint = component.getTint();
        int offsetX = component.getOffsetX();
        int offsetY = component.getOffsetY();
        TextureData texture = loadTexture(component, rendererProvider);
        // The corners of a turned image may leave its own window, but not the visible part of the window it is drawn in
        ImageGeometry.VisibleArea allowedArea = clipArea(ImGui.getWindowDrawList());
        boolean visible = ImGui.beginChild(component + "_img", offsetX + width, offsetY + height, false, flags);
        try {
            if (visible) {
                ImGui.setCursorPos(offsetX, offsetY);
                draw(texture, imageMode, width, height, rotation, tint, allowedArea, rendererProvider);
            }
        } finally {
            ImGui.endChild();
        }
    }

    private static void draw(TextureData texture, ImageMode imageMode, int width, int height, float rotation,
                             Color tint, ImageGeometry.VisibleArea allowedArea, RendererProvider rendererProvider) {
        boolean widensClipArea = !ImageGeometry.isWholeTurns(rotation);
        ImDrawList drawList = ImGui.getWindowDrawList();
        if (widensClipArea) {
            drawList.pushClipRect(allowedArea.minX(), allowedArea.minY(), allowedArea.maxX(), allowedArea.maxY(),
                    false);
        }
        try {
            rendererProvider.renderTexture(texture.id(), imageMode, width, height, texture.width(), texture.height(),
                    rotation, tint);
        } finally {
            if (widensClipArea) {
                drawList.popClipRect();
            }
        }
    }

    private static ImageGeometry.VisibleArea clipArea(ImDrawList drawList) {
        return new ImageGeometry.VisibleArea(drawList.getClipRectMinX(), drawList.getClipRectMinY(),
                drawList.getClipRectMaxX(), drawList.getClipRectMaxY());
    }

    private static TextureData loadTexture(Image component, RendererProvider rendererProvider) {
        try {
            return rendererProvider.loadTexture(component.getImage(), component.getRedColor(),
                    component.getGreenColor(), component.getBlueColor());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
