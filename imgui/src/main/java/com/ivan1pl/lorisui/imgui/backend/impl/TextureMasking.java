package com.ivan1pl.lorisui.imgui.backend.impl;

import com.ivan1pl.lorisui.api.core.Color;

import java.nio.ByteBuffer;

public final class TextureMasking {
    private static final int CHANNELS = 4;

    private TextureMasking() {}

    // Gives every pixel the result of Color.mask, without creating a Color per pixel
    public static void apply(ByteBuffer rgbaPixels, int width, int height, Color maskR, Color maskG, Color maskB) {
        float alphaR = maskR == null ? 1f : maskR.getA();
        float alphaG = maskG == null ? 1f : maskG.getA();
        float alphaB = maskB == null ? 1f : maskB.getA();
        int byteCount = width * height * CHANNELS;
        for (int i = 0; i < byteCount; i += CHANNELS) {
            float r = toUnitFloat(rgbaPixels.get(i));
            float g = toUnitFloat(rgbaPixels.get(i + 1));
            float b = toUnitFloat(rgbaPixels.get(i + 2));
            float sum = r + g + b;
            if (sum == 0f) {
                continue;
            }
            float a = toUnitFloat(rgbaPixels.get(i + 3));
            float maskedR = r * (maskR == null ? r : maskR.getR()) + g * (maskG == null ? r : maskG.getR()) +
                    b * (maskB == null ? r : maskB.getR());
            float maskedG = r * (maskR == null ? g : maskR.getG()) + g * (maskG == null ? g : maskG.getG()) +
                    b * (maskB == null ? g : maskB.getG());
            float maskedB = r * (maskR == null ? b : maskR.getB()) + g * (maskG == null ? b : maskG.getB()) +
                    b * (maskB == null ? b : maskB.getB());
            float maskAlpha = r * alphaR + g * alphaG + b * alphaB;
            rgbaPixels.put(i, toByte(maskedR / sum));
            rgbaPixels.put(i + 1, toByte(maskedG / sum));
            rgbaPixels.put(i + 2, toByte(maskedB / sum));
            rgbaPixels.put(i + 3, toByte(a * maskAlpha / sum));
        }
    }

    private static float toUnitFloat(byte channel) {
        return Byte.toUnsignedInt(channel) / 255f;
    }

    private static byte toByte(float channel) {
        return (byte) (int) (channel * 255f + 0.5);
    }
}
