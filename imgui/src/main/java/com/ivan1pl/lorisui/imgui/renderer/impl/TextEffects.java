package com.ivan1pl.lorisui.imgui.renderer.impl;

import java.util.ArrayList;
import java.util.List;

// Where the copies of a text that make up its outline and its shadow are drawn. Dear ImGui draws text at whole pixels
// only, so an outline is one copy at every whole-pixel offset within its thickness, which leaves no gap for any shape
// of letter. A thickness of 0 stands for no outline.
final class TextEffects {
    // Dear ImGui fails an assertion, which ends the JVM, when a window has more than 65535 vertices and the graphics
    // API has no vertex offset. A glyph and an underline take 4 vertices each, and every text has its own window.
    private static final int MAX_GLYPHS = 65535 / 4;

    private TextEffects() {}

    // An upper bound of the glyphs and underlines that one copy of the blocks takes: a block has at most one underline
    // more than it has line breaks. A character outside the Basic Multilingual Plane counts twice, because
    // imgui-java hands it to Dear ImGui as two characters.
    static long glyphCount(List<String> blocks) {
        long count = 0;
        for (String block : blocks) {
            count += block.length() + 1L;
        }
        return count;
    }

    // The thickness to draw an outline with: the largest whole one up to the requested one, rounded, for which the
    // text, its outline and the shadow of both stay within the limit, or 0 when there is none.
    static int outlineThickness(float requestedThickness, long glyphCount, boolean shadow) {
        int rounded = Math.max(Math.round(requestedThickness), 1);
        long maxOffsets = MAX_GLYPHS / glyphCount / (shadow ? 2 : 1);
        int thickness = 0;
        while (thickness < rounded && offsetCount(thickness + 1) <= maxOffsets) {
            thickness++;
        }
        return thickness;
    }

    // Whether the shadow of a text that has no outline stays within the limit.
    static boolean fitsShadow(long glyphCount) {
        return glyphCount <= MAX_GLYPHS / 2;
    }

    static List<Offset> outlineOffsets(int thickness) {
        List<Offset> offsets = shadowOffsets(thickness);
        offsets.remove(new Offset(0, 0));
        return offsets;
    }

    // The offsets from the shadow's own position. The shadow has the shape of the text with its outline.
    static List<Offset> shadowOffsets(int thickness) {
        List<Offset> offsets = new ArrayList<>();
        for (int y = -thickness; y <= thickness; y++) {
            int reach = reach(thickness, y);
            for (int x = -reach; x <= reach; x++) {
                offsets.add(new Offset(x, y));
            }
        }
        return offsets;
    }

    // The part of the allowed area that an effect of the given text area may draw on, or null when there is none. The
    // text's own area limits it too, so letters that are cut off there do not reappear through their shadow.
    static Area clipArea(Area text, int thickness, int offsetX, int offsetY, Area allowed) {
        float minX = Math.max(text.minX() - thickness + offsetX, allowed.minX());
        float minY = Math.max(text.minY() - thickness + offsetY, allowed.minY());
        float maxX = Math.min(text.maxX() + thickness + offsetX, allowed.maxX());
        float maxY = Math.min(text.maxY() + thickness + offsetY, allowed.maxY());
        return minX < maxX && minY < maxY ? new Area(minX, minY, maxX, maxY) : null;
    }

    private static int offsetCount(int thickness) {
        int count = 0;
        for (int y = -thickness; y <= thickness; y++) {
            count += 2 * reach(thickness, y) + 1;
        }
        return count;
    }

    // The largest horizontal offset in the given row of a disc with the given radius. The squared distance may reach
    // radius * (radius + 1), the whole numbers below (radius + 0.5) squared, which rounds the disc's edge.
    private static int reach(int radius, int y) {
        return (int) Math.sqrt(radius * (radius + 1) - y * y);
    }

    record Offset(int x, int y) {}

    record Area(float minX, float minY, float maxX, float maxY) {}
}
