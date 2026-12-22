package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Image;
import com.ivan1pl.lorisui.api.resolver.BundleKeyResolver;
import com.ivan1pl.lorisui.imgui.backend.TextureData;
import com.ivan1pl.lorisui.imgui.renderer.Renderer;
import com.ivan1pl.lorisui.imgui.renderer.RendererProvider;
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
        try {
            int flags = FLAGS_CHILD | WindowInputFlags.of(enableInput, ignoreMouseInput);
            String id = component.toString() + "_img";
            ImGui.beginChild(id, component.getWidth(), component.getHeight(), false, flags);
            TextureData texture = rendererProvider.loadTexture(component.getImage(), component.getRedColor(),
                    component.getGreenColor(), component.getBlueColor());
            rendererProvider.renderTexture(texture.id(), component.getImageMode(), component.getWidth(),
                    component.getHeight(), texture.width(), texture.height());
            ImGui.endChild();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
