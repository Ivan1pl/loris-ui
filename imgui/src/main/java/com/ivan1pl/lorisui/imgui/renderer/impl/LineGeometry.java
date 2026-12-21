package com.ivan1pl.lorisui.imgui.renderer.impl;

import com.ivan1pl.lorisui.api.component.Arrow;
import com.ivan1pl.lorisui.api.component.ArrowStyle;
import com.ivan1pl.lorisui.api.component.Line;
import com.ivan1pl.lorisui.api.component.LineStyle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// What to draw for one line or arrow, relative to the component's top-left corner. Every array holds points as x, y
// pairs. The strokes are the center lines of the pieces of the line, each with at least two points. The head is a
// polygon in the winding order that Dear ImGui's anti-aliased fill needs (clockwise on the screen); that of a hollow
// head is the center line of its outline.
final class LineGeometry {
    private static final float SQRT_2 = (float) Math.sqrt(2);
    // Points closer than this are one point, as a segment between them has no reliable direction
    private static final float MIN_DISTANCE = 0.001f;
    // The two points that replace a sharp corner are each this far from it
    private static final float BEVEL_DISTANCE = 0.05f;
    // The cosine of the sharpest turn that keeps its miter, which is then as long as the line is thick
    private static final float MITER_LIMIT = -0.5f;
    // Above this a line is far larger than any screen and is drawn solid, so that a coordinate used to move it off the
    // screen, such as Integer.MAX_VALUE, does not take millions of dashes
    private static final int MAX_DASHES = 10_000;
    // How far an opaque line runs under its head, to leave no seam between their smoothed edges
    private static final float HEAD_OVERLAP = 1f;

    private final float thickness;
    private final List<float[]> strokes;
    private final float[] head;
    private final ArrowStyle headStyle;
    private float right;
    private float bottom;

    private LineGeometry(float thickness, List<float[]> strokes, float[] head, ArrowStyle headStyle) {
        this.thickness = thickness;
        this.strokes = strokes;
        this.head = head;
        this.headStyle = headStyle;
    }

    // A line that is not opaque does not overlap its head, where it would show through
    static LineGeometry of(Line line, int w, int h, boolean opaque) {
        float thickness = Math.max(line.getThickness(), 1f);
        float[] path = path(line, w, h, thickness);
        if (path.length < 4) {
            return new LineGeometry(thickness, List.of(), null, null);
        }
        float[] head = null;
        ArrowStyle headStyle = null;
        float[] body = path;
        float headLength = 0f;
        if (line instanceof Arrow arrow) {
            ArrowStyle arrowStyle = arrow.getArrowStyle();
            headLength = headLength(arrow.getHeadSize(), arrowStyle, thickness);
            headStyle = drawableStyle(arrowStyle, headLength, thickness);
            head = head(path, headStyle, headLength, thickness);
            float covered = headStyle == ArrowStyle.OPEN ? openHeadJoint(thickness) : headLength;
            body = shorten(path, opaque ? Math.max(covered - HEAD_OVERLAP, 0f) : covered);
        }
        List<float[]> strokes = new ArrayList<>();
        for (float[] stroke : split(body, line.getLineStyle(), thickness)) {
            strokes.add(bevelSharpCorners(stroke));
        }
        LineGeometry geometry = new LineGeometry(thickness, strokes, head, headStyle);
        if (body.length >= 4) {
            geometry.includeOutline(bevelSharpCorners(body));
        }
        if (head != null) {
            // The outer edge of a hollow head, not the center line of its outline
            geometry.include(headStyle == ArrowStyle.HOLLOW
                    ? head(path, ArrowStyle.FILLED, headLength, 0f) : head);
        }
        return geometry;
    }

    float getThickness() {
        return thickness;
    }

    List<float[]> getStrokes() {
        return strokes;
    }

    // Null when there is no head
    float[] getHead() {
        return head;
    }

    // The style to draw the head in, which is FILLED for a head too short for its own style; null when there is no head
    ArrowStyle getHeadStyle() {
        return headStyle;
    }

    // The space taken up from the component's top-left corner, in whole pixels
    int getWidth() {
        return wholePixels(right);
    }

    int getHeight() {
        return wholePixels(bottom);
    }

    private static int wholePixels(float extent) {
        return (int) Math.ceil(extent - 0.01f);
    }

    // The points without repeated ones. The edges of a line of odd thickness lie between pixels, so it is moved by half
    // a pixel across its direction. A horizontal or vertical line is not moved along its direction, where it would
    // start and end in the middle of a pixel.
    private static float[] path(Line line, int w, int h, float thickness) {
        float[] points = new float[line.getPointCount() * 2];
        int length = 0;
        for (int i = 0; i < line.getPointCount(); ++i) {
            int x = line.getPointX(i, w, h);
            int y = line.getPointY(i, w, h);
            if (length == 0 || x != points[length - 2] || y != points[length - 1]) {
                points[length++] = x;
                points[length++] = y;
            }
        }
        float[] path = Arrays.copyOf(points, length);
        if (Math.round(thickness) % 2 != 0) {
            for (int i = 0; i < length; i += 2) {
                if (i > 0 && points[i + 1] != points[i - 1] || i + 2 < length && points[i + 1] != points[i + 3]) {
                    path[i] += 0.5f;
                }
                if (i > 0 && points[i] != points[i - 2] || i + 2 < length && points[i] != points[i + 2]) {
                    path[i + 1] += 0.5f;
                }
            }
        }
        return path;
    }

    private static float headLength(Float headSize, ArrowStyle style, float thickness) {
        if (headSize != null) {
            return headSize;
        }
        return switch (style) {
            case FILLED -> 3f * thickness;
            case OPEN, HOLLOW -> 5f * thickness;
        };
    }

    // An open or hollow head shorter than its strokes need would have its edges cross
    private static ArrowStyle drawableStyle(ArrowStyle style, float length, float thickness) {
        boolean drawable = switch (style) {
            case FILLED -> true;
            case OPEN -> length > thickness * (SQRT_2 + 1f) / 2f;
            case HOLLOW -> length * (SQRT_2 - 1f) > thickness;
        };
        return drawable ? style : ArrowStyle.FILLED;
    }

    private static float[] head(float[] path, ArrowStyle style, float length, float thickness) {
        // Pairs of the distance back from the tip and the distance to the side, which is right of the arrow when
        // positive
        float[] shape = switch (style) {
            case FILLED -> {
                float blunt = thickness / 4f;
                yield new float[] {0f, blunt, length, length + blunt, length, -length - blunt, 0f, -blunt};
            }
            case OPEN -> {
                float joint = openHeadJoint(thickness);
                float cut = thickness / SQRT_2;
                float half = thickness / 2f;
                yield new float[] {
                    0f, 0f, length, length, length + cut, length - cut, joint, half,
                    joint, -half, length + cut, cut - length, length, -length
                };
            }
            case HOLLOW -> {
                float base = length - thickness / 2f;
                float apex = thickness / SQRT_2;
                yield new float[] {apex, 0f, base, base - apex, base, apex - base};
            }
        };
        int last = path.length - 2;
        float distance = distance(path, last - 2);
        float directionX = (path[last] - path[last - 2]) / distance;
        float directionY = (path[last + 1] - path[last - 1]) / distance;
        float[] head = new float[shape.length];
        for (int i = 0; i < shape.length; i += 2) {
            head[i] = path[last] - directionX * shape[i] - directionY * shape[i + 1];
            head[i + 1] = path[last + 1] - directionY * shape[i] + directionX * shape[i + 1];
        }
        return head;
    }

    // How far behind the tip an open head ends in a straight edge as wide as the line: just behind the inner corner of
    // its two strokes, so that the line meets it without an overlap or a gap
    private static float openHeadJoint(float thickness) {
        return thickness * (SQRT_2 + 0.5f);
    }

    // Takes a length off the end, but at most the last segment: a head longer than that covers the corner before it
    private static float[] shorten(float[] path, float amount) {
        int last = path.length - 2;
        float distance = distance(path, last - 2);
        if (distance - amount < MIN_DISTANCE) {
            return Arrays.copyOf(path, last);
        }
        float[] shortened = path.clone();
        float remaining = 1f - amount / distance;
        shortened[last] = path[last - 2] + (path[last] - path[last - 2]) * remaining;
        shortened[last + 1] = path[last - 1] + (path[last + 1] - path[last - 1]) * remaining;
        return shortened;
    }

    private static List<float[]> split(float[] path, LineStyle style, float thickness) {
        if (path.length < 4) {
            return List.of();
        }
        return switch (style) {
            case SOLID -> List.of(path);
            case DASHED -> dashes(path, 4f * thickness, 2f * thickness);
            case DOTTED -> dashes(path, thickness, 2f * thickness);
        };
    }

    private static List<float[]> dashes(float[] path, float dashLength, float gapLength) {
        float pathLength = 0f;
        for (int i = 0; i + 2 < path.length; i += 2) {
            pathLength += distance(path, i);
        }
        if (pathLength / (dashLength + gapLength) > MAX_DASHES) {
            return List.of(path);
        }
        List<float[]> dashes = new ArrayList<>();
        // Room for a dash that has every point of the path and an end of its own
        float[] dash = new float[path.length + 2];
        int length = append(dash, 0, path[0], path[1]);
        boolean inDash = true;
        float remaining = dashLength;
        for (int i = 0; i + 2 < path.length; i += 2) {
            float distance = distance(path, i);
            float position = 0f;
            while (distance - position > remaining) {
                position += remaining;
                float x = path[i] + (path[i + 2] - path[i]) * position / distance;
                float y = path[i + 1] + (path[i + 3] - path[i + 1]) * position / distance;
                length = append(dash, length, x, y);
                if (inDash) {
                    addStroke(dashes, dash, length);
                    length = 0;
                }
                inDash = !inDash;
                remaining = inDash ? dashLength : gapLength;
            }
            remaining -= distance - position;
            if (inDash) {
                length = append(dash, length, path[i + 2], path[i + 3]);
            }
        }
        addStroke(dashes, dash, length);
        return dashes;
    }

    // Appends a point unless it repeats the previous one, and returns the new length
    private static int append(float[] points, int length, float x, float y) {
        if (length > 0 && Math.hypot(x - points[length - 2], y - points[length - 1]) < MIN_DISTANCE) {
            return length;
        }
        points[length] = x;
        points[length + 1] = y;
        return length + 2;
    }

    private static void addStroke(List<float[]> strokes, float[] points, int length) {
        if (length >= 4) {
            strokes.add(Arrays.copyOf(points, length));
        }
    }

    // Dear ImGui joins segments with a miter, a long spike at a sharp corner. Two points very close to each other in
    // place of the corner split its turn in half, which cuts the spike off.
    private static float[] bevelSharpCorners(float[] stroke) {
        float[] beveled = new float[stroke.length * 2];
        int length = append(beveled, 0, stroke[0], stroke[1]);
        for (int i = 2; i + 2 < stroke.length; i += 2) {
            float before = distance(stroke, i - 2);
            float after = distance(stroke, i);
            float beforeX = (stroke[i] - stroke[i - 2]) / before;
            float beforeY = (stroke[i + 1] - stroke[i - 1]) / before;
            float afterX = (stroke[i + 2] - stroke[i]) / after;
            float afterY = (stroke[i + 3] - stroke[i + 1]) / after;
            if (beforeX * afterX + beforeY * afterY >= MITER_LIMIT) {
                length = append(beveled, length, stroke[i], stroke[i + 1]);
                continue;
            }
            float middleX = beforeX + afterX;
            float middleY = beforeY + afterY;
            float middle = (float) Math.hypot(middleX, middleY);
            if (middle < MIN_DISTANCE) {
                // The line turns back on itself, so either side will do
                middleX = -beforeY;
                middleY = beforeX;
                middle = 1f;
            }
            float offsetX = middleX / middle * BEVEL_DISTANCE;
            float offsetY = middleY / middle * BEVEL_DISTANCE;
            length = append(beveled, length, stroke[i] - offsetX, stroke[i + 1] - offsetY);
            length = append(beveled, length, stroke[i] + offsetX, stroke[i + 1] + offsetY);
        }
        length = append(beveled, length, stroke[stroke.length - 2], stroke[stroke.length - 1]);
        return Arrays.copyOf(beveled, length);
    }

    // Both edges of the stroke at each point, where a corner has the miter that Dear ImGui draws
    private void includeOutline(float[] stroke) {
        for (int i = 0; i < stroke.length; i += 2) {
            float normalX = 0f;
            float normalY = 0f;
            int segments = 0;
            for (int start = Math.max(i - 2, 0); start <= Math.min(i, stroke.length - 4); start += 2) {
                float distance = distance(stroke, start);
                normalX += (stroke[start + 3] - stroke[start + 1]) / distance;
                normalY -= (stroke[start + 2] - stroke[start]) / distance;
                ++segments;
            }
            float scale = thickness / 2f * segments / (normalX * normalX + normalY * normalY);
            right = Math.max(right, stroke[i] + Math.abs(normalX * scale));
            bottom = Math.max(bottom, stroke[i + 1] + Math.abs(normalY * scale));
        }
    }

    private void include(float[] points) {
        for (int i = 0; i < points.length; i += 2) {
            right = Math.max(right, points[i]);
            bottom = Math.max(bottom, points[i + 1]);
        }
    }

    // The distance from the point at an array index to the next one
    private static float distance(float[] points, int index) {
        return (float) Math.hypot(points[index + 2] - points[index], points[index + 3] - points[index + 1]);
    }
}
