package com.ivan1pl.lorisui.imgui.renderer;

import com.ivan1pl.lorisui.api.core.Color;
import imgui.ImGui;

import java.util.Objects;

/**
 * Hands {@link Color}s to Dear ImGui so that they are drawn as the color they describe.
 *
 * <p>The red, green and blue channels of a {@link Color} are sRGB values, as in an image file, but Dear ImGui draws
 * the channels it is given through the sRGB framebuffer, which shows them brighter. A renderer therefore never passes
 * the channels of a {@code Color} to Dear ImGui directly: it uses {@link #pushStyleColor(int, Color)} for a style
 * color and {@link #toLinear(float)} for every other color it draws. The alpha channel is passed unchanged.
 */
public final class ImGuiColors {
    private static final float LINEAR_SEGMENT_END = 0.04045f;

    private ImGuiColors() {}

    /**
     * Pushes a color onto Dear ImGui's style color stack, as {@code ImGui.pushStyleColor} does, so that it is drawn
     * as the given color. The caller pops it with {@code ImGui.popStyleColor}.
     *
     * @param imGuiCol the style color to set, one of the {@code ImGuiCol} constants
     * @param color    the color to draw; must not be null
     * @throws NullPointerException if {@code color} is {@code null}
     */
    public static void pushStyleColor(int imGuiCol, Color color) {
        Objects.requireNonNull(color, "color");
        ImGui.pushStyleColor(imGuiCol, toLinear(color.getR()), toLinear(color.getG()), toLinear(color.getB()),
                color.getA());
    }

    /**
     * Converts a red, green or blue channel of a {@link Color} to the value to give Dear ImGui for that channel.
     * The alpha channel is not converted.
     *
     * @param channel the sRGB channel, in the range {@code 0..1}
     * @return the channel as linear light, in the range {@code 0..1}
     */
    public static float toLinear(float channel) {
        if (channel <= LINEAR_SEGMENT_END) {
            return channel / 12.92f;
        }
        return (float) Math.pow((channel + 0.055f) / 1.055f, 2.4);
    }
}
