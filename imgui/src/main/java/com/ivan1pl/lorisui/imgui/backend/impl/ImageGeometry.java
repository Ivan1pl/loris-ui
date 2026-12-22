package com.ivan1pl.lorisui.imgui.backend.impl;

import com.ivan1pl.lorisui.api.component.ImageMode;

import java.util.function.Consumer;

// The textured pieces that draw one image in its area, for every image mode. A piece is a rectangle of the area, cut
// at the area's edges, and then turned with the whole picture around the area's center.
public final class ImageGeometry {
    private final float x;
    private final float y;
    private final int width;
    private final int height;
    private final int textureWidth;
    private final int textureHeight;
    private final boolean turned;
    private final double cos;
    private final double sin;
    private final VisibleArea visibleArea;
    private final Consumer<Piece> consumer;

    private ImageGeometry(float x, float y, int width, int height, int textureWidth, int textureHeight, float degrees,
                          VisibleArea visibleArea, Consumer<Piece> consumer) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
        this.turned = !isWholeTurns(degrees);
        double radians = Math.toRadians(degrees % 360f);
        this.cos = Math.cos(radians);
        this.sin = Math.sin(radians);
        this.visibleArea = visibleArea;
        this.consumer = consumer;
    }

    // Hands the pieces that can be seen in the visible area to the consumer, in drawing order. The area of the image
    // has its top-left corner at x, y and the visible area is in the same coordinates. A positive angle turns
    // clockwise on a screen, where y points down. The texture size must be positive.
    public static void forEachVisiblePiece(ImageMode mode, float x, float y, int width, int height, int textureWidth,
                                           int textureHeight, float degrees, VisibleArea visibleArea,
                                           Consumer<Piece> consumer) {
        ImageGeometry geometry = new ImageGeometry(x, y, width, height, textureWidth, textureHeight, degrees,
                visibleArea, consumer);
        switch (mode) {
            case ImageMode.Repeat _ -> geometry.tiles();
            case ImageMode.Fit _ -> geometry.stretched(0, 0, textureWidth, textureHeight);
            case ImageMode.SubImage subImage -> geometry.stretched(subImage.getFromX(), subImage.getFromY(),
                    subImage.getToX() + 1 - subImage.getFromX(), subImage.getToY() + 1 - subImage.getFromY());
            case ImageMode.Sprite sprite -> geometry.sprite(sprite);
            case ImageMode.SpriteResize spriteResize -> geometry.spriteResize(spriteResize);
            case ImageMode.SubImageResize subImageResize -> geometry.subImageResize(subImageResize);
        }
    }

    public static boolean isWholeTurns(float degrees) {
        return degrees % 360f == 0f;
    }

    private void tiles() {
        // An area close to the largest int would overflow an int step
        for (long top = 0; top < height; top += textureHeight) {
            for (long left = 0; left < width; left += textureWidth) {
                piece((int) left, (int) top, textureWidth, textureHeight, 0, 0, textureWidth, textureHeight);
            }
        }
    }

    private void stretched(int sourceX, int sourceY, int sourceWidth, int sourceHeight) {
        piece(0, 0, width, height, sourceX, sourceY, sourceWidth, sourceHeight);
    }

    private void sprite(ImageMode.Sprite sprite) {
        int columns = textureWidth / sprite.getSpriteWidth();
        int index = sprite.getSpriteIndex() - 1;
        stretched(index % columns * sprite.getSpriteWidth(), index / columns * sprite.getSpriteHeight(),
                sprite.getSpriteWidth(), sprite.getSpriteHeight());
    }

    private void spriteResize(ImageMode.SpriteResize mode) {
        int columns = textureWidth / mode.getSpriteWidth();
        int index = mode.getSpriteIndex() - 1;
        nineSlice(index % columns * mode.getSpriteWidth(), index / columns * mode.getSpriteHeight(),
                new int[][] {
                    {mode.getX1(), mode.getX2(), mode.getX3()},
                    {mode.getX4(), mode.getX5(), mode.getX6()},
                    {mode.getX7(), mode.getX8(), mode.getX9()}
                },
                new int[] {mode.getY1(), mode.getY2(), mode.getY3()});
    }

    private void subImageResize(ImageMode.SubImageResize mode) {
        nineSlice(mode.getFromX(), mode.getFromY(),
                new int[][] {
                    {mode.getX1(), mode.getX2(), mode.getX3()},
                    {mode.getX4(), mode.getX5(), mode.getX6()},
                    {mode.getX7(), mode.getX8(), mode.getX9()}
                },
                new int[] {mode.getY1(), mode.getY2(), mode.getY3()});
    }

    // The column widths are given for each of the three rows, as the cells of each row are cut on their own
    private void nineSlice(int fromX, int fromY, int[][] columnWidths, int[] rowHeights) {
        int middleHeight = height - rowHeights[0] - rowHeights[2];
        int[] tops = {0, rowHeights[0], rowHeights[0] + Math.max(middleHeight, 0)};
        int[] heights = {rowHeights[0], middleHeight, rowHeights[2]};
        int sourceY = fromY;
        for (int row = 0; row < 3; row++) {
            int[] cells = columnWidths[row];
            int[] lefts = {0, cells[0], width - cells[2]};
            int[] widths = {cells[0], width - cells[0] - cells[2], cells[2]};
            int sourceX = fromX;
            for (int column = 0; column < 3; column++) {
                piece(lefts[column], tops[row], widths[column], heights[row], sourceX, sourceY, cells[column],
                        rowHeights[row]);
                sourceX += cells[column];
            }
            sourceY += rowHeights[row];
        }
    }

    // Left and top are relative to the area, the source rectangle is in texture pixels
    private void piece(int left, int top, int pieceWidth, int pieceHeight, int sourceX, int sourceY, int sourceWidth,
                       int sourceHeight) {
        int cutLeft = Math.max(left, 0);
        int cutTop = Math.max(top, 0);
        int cutRight = (int) Math.min((long) left + pieceWidth, width);
        int cutBottom = (int) Math.min((long) top + pieceHeight, height);
        if (cutRight <= cutLeft || cutBottom <= cutTop) {
            return;
        }

        // Pieces that share a corner compute it from the same values, so it stays shared after turning
        float minX = x + cutLeft;
        float minY = y + cutTop;
        float maxX = x + cutRight;
        float maxY = y + cutBottom;
        float u0 = textureCoordinate(sourceX, sourceWidth, cutLeft - left, pieceWidth, textureWidth);
        float v0 = textureCoordinate(sourceY, sourceHeight, cutTop - top, pieceHeight, textureHeight);
        float u1 = textureCoordinate(sourceX, sourceWidth, cutRight - left, pieceWidth, textureWidth);
        float v1 = textureCoordinate(sourceY, sourceHeight, cutBottom - top, pieceHeight, textureHeight);
        Piece piece = turned
                ? new Piece(turnedX(minX, minY), turnedY(minX, minY), turnedX(maxX, minY), turnedY(maxX, minY),
                        turnedX(maxX, maxY), turnedY(maxX, maxY), turnedX(minX, maxY), turnedY(minX, maxY),
                        u0, v0, u1, v1)
                : new Piece(minX, minY, maxX, minY, maxX, maxY, minX, maxY, u0, v0, u1, v1);
        if (visibleArea.overlaps(piece)) {
            consumer.accept(piece);
        }
    }

    // The texture coordinate at an offset into a piece of the given length, which shows the given source pixels
    private static float textureCoordinate(int source, int sourceLength, int offset, int length, int textureLength) {
        return (source + (float) sourceLength * offset / length) / textureLength;
    }

    private float turnedX(float pointX, float pointY) {
        float centerX = x + width / 2f;
        float centerY = y + height / 2f;
        return (float) (centerX + (pointX - centerX) * cos - (pointY - centerY) * sin);
    }

    private float turnedY(float pointX, float pointY) {
        float centerX = x + width / 2f;
        float centerY = y + height / 2f;
        return (float) (centerY + (pointX - centerX) * sin + (pointY - centerY) * cos);
    }

    // The corners in the order top left, top right, bottom right, bottom left of the upright piece, with the texture
    // coordinates of its top-left and bottom-right corners
    public record Piece(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, float u0,
                        float v0, float u1, float v1) {}

    public record VisibleArea(float minX, float minY, float maxX, float maxY) {
        // Compares the piece's bounding box. As in Dear ImGui, a piece that only touches the edge is not visible.
        private boolean overlaps(Piece piece) {
            return Math.min(Math.min(piece.x1, piece.x2), Math.min(piece.x3, piece.x4)) < maxX
                    && Math.max(Math.max(piece.x1, piece.x2), Math.max(piece.x3, piece.x4)) > minX
                    && Math.min(Math.min(piece.y1, piece.y2), Math.min(piece.y3, piece.y4)) < maxY
                    && Math.max(Math.max(piece.y1, piece.y2), Math.max(piece.y3, piece.y4)) > minY;
        }
    }
}
