package com.ivan1pl.lorisui.imgui.backend.impl;

import com.ivan1pl.lorisui.api.component.ImageMode;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class ImageGeometryTest {
    private static final float POSITION_TOLERANCE = 1e-4f;
    private static final float COORDINATE_TOLERANCE = 1e-6f;
    private static final ImageGeometry.VisibleArea EVERYWHERE =
            new ImageGeometry.VisibleArea(-1000f, -1000f, 1000f, 1000f);

    @Test
    void shouldGiveOnePieceForFitSubImageAndSprite() {
        assertPieces(pieces(ImageMode.fit(), 5, 7, 20, 10, 100, 40, 0f),
                upright(5, 7, 25, 17, 0f, 0f, 1f, 1f));
        assertPieces(pieces(ImageMode.subImage(10, 4, 29, 23), 5, 7, 20, 10, 100, 40, 0f),
                upright(5, 7, 25, 17, 0.1f, 0.1f, 0.3f, 0.6f));
        // Five columns, so index 7 is the second cell of the second row
        assertPieces(pieces(ImageMode.sprite(20, 10, 7), 5, 7, 20, 10, 100, 40, 0f),
                upright(5, 7, 25, 17, 0.2f, 0.25f, 0.4f, 0.5f));
    }

    @Test
    void shouldGiveOnePiecePerTileWithPartialEdgeTiles() {
        assertPieces(pieces(ImageMode.repeat(), 100, 200, 25, 12, 10, 8, 0f),
                upright(100, 200, 110, 208, 0f, 0f, 1f, 1f),
                upright(110, 200, 120, 208, 0f, 0f, 1f, 1f),
                upright(120, 200, 125, 208, 0f, 0f, 0.5f, 1f),
                upright(100, 208, 110, 212, 0f, 0f, 1f, 0.5f),
                upright(110, 208, 120, 212, 0f, 0f, 1f, 0.5f),
                upright(120, 208, 125, 212, 0f, 0f, 0.5f, 0.5f));
    }

    @Test
    void shouldCutSingleTileWhenAreaIsSmallerThanTexture() {
        assertPieces(pieces(ImageMode.repeat(), 100, 200, 5, 2, 10, 8, 0f),
                upright(100, 200, 105, 202, 0f, 0f, 0.5f, 0.25f));
        assertPieces(pieces(ImageMode.repeat(), 100, 200, 0, 2, 10, 8, 0f));
        assertPieces(pieces(ImageMode.repeat(), 100, 200, 5, -1, 10, 8, 0f));
    }

    @Test
    void shouldGiveEveryTileWhenAreaIsAsLargeAsAnIntAllows() {
        int tile = 1 << 30;
        ImageGeometry.VisibleArea visibleArea = new ImageGeometry.VisibleArea(0f, 0f, Float.MAX_VALUE, Float.MAX_VALUE);

        assertPieces(pieces(ImageMode.repeat(), 0, 0, Integer.MAX_VALUE, 10, tile, 10, 0f, visibleArea),
                upright(0, 0, tile, 10, 0f, 0f, 1f, 1f),
                upright(tile, 0, Integer.MAX_VALUE, 10, 0f, 0f, 1f, 1f));
        assertPieces(pieces(ImageMode.repeat(), 0, 0, 10, Integer.MAX_VALUE, 10, tile, 0f, visibleArea),
                upright(0, 0, 10, tile, 0f, 0f, 1f, 1f),
                upright(0, tile, 10, Integer.MAX_VALUE, 0f, 0f, 1f, 1f));
    }

    @Test
    void shouldGiveSameNinePiecesForSpriteResizeAndSubImageResize() {
        // Index 2 of two columns is the cell at (40, 0)
        ImageMode spriteResize = ImageMode.spriteResize(40, 20, 2, 2, 4, 6, 3, 5, 10, 7, 4, 8, 2, 3, 5);
        ImageMode subImageResize = ImageMode.subImageResize(40, 0, 2, 4, 6, 3, 5, 10, 7, 4, 8, 2, 3, 5);
        float[][] expected = {
            upright(0, 0, 2, 3, 0.40f, 0f, 0.42f, 0.075f),
            upright(2, 0, 24, 3, 0.42f, 0f, 0.46f, 0.075f),
            upright(24, 0, 30, 3, 0.46f, 0f, 0.52f, 0.075f),
            upright(0, 3, 5, 15, 0.40f, 0.075f, 0.45f, 0.175f),
            upright(5, 3, 23, 15, 0.45f, 0.075f, 0.55f, 0.175f),
            upright(23, 3, 30, 15, 0.55f, 0.075f, 0.62f, 0.175f),
            upright(0, 15, 8, 20, 0.40f, 0.175f, 0.48f, 0.3f),
            upright(8, 15, 27, 20, 0.48f, 0.175f, 0.50f, 0.3f),
            upright(27, 15, 30, 20, 0.50f, 0.175f, 0.53f, 0.3f)
        };

        assertPieces(pieces(spriteResize, 0, 0, 30, 20, 100, 40, 0f), expected);
        assertPieces(pieces(subImageResize, 0, 0, 30, 20, 100, 40, 0f), expected);
    }

    @Test
    void shouldCutOrLeaveOutPiecesWhenAreaIsTooSmallForNineSlice() {
        ImageMode mode = ImageMode.subImageResize(0, 0, 4, 2, 4, 4, 4, 2, 4, 2, 4, 2, 4, 4);

        // Narrower than a corner: both outer cells are cut, the middle cells have no width
        assertPieces(pieces(mode, 0, 0, 3, 20, 10, 10, 0f),
                upright(0, 0, 3, 4, 0f, 0f, 0.3f, 0.4f),
                upright(0, 0, 3, 4, 0.7f, 0f, 1f, 0.4f),
                upright(0, 4, 3, 16, 0f, 0.4f, 0.3f, 0.6f),
                upright(0, 4, 3, 16, 0.7f, 0.4f, 1f, 0.6f),
                upright(0, 16, 3, 20, 0f, 0.6f, 0.3f, 1f),
                upright(0, 16, 3, 20, 0.7f, 0.6f, 1f, 1f));
        // Lower than the two fixed rows: no middle row, and the bottom row is cut
        assertPieces(pieces(mode, 0, 0, 20, 6, 10, 10, 0f),
                upright(0, 0, 4, 4, 0f, 0f, 0.4f, 0.4f),
                upright(4, 0, 16, 4, 0.4f, 0f, 0.6f, 0.4f),
                upright(16, 0, 20, 4, 0.6f, 0f, 1f, 0.4f),
                upright(0, 4, 4, 6, 0f, 0.6f, 0.4f, 0.8f),
                upright(4, 4, 16, 6, 0.4f, 0.6f, 0.6f, 0.8f),
                upright(16, 4, 20, 6, 0.6f, 0.6f, 1f, 0.8f));
        assertPieces(pieces(mode, 0, 0, 0, 20, 10, 10, 0f));
        assertPieces(pieces(mode, 0, 0, 20, -1, 10, 10, 0f));
    }

    @Test
    void shouldTurnClockwiseAroundCenterOfArea() {
        assertPieces(pieces(ImageMode.fit(), 10, 20, 40, 20, 8, 8, 90f),
                new float[] {40, 10, 40, 50, 20, 50, 20, 10, 0f, 0f, 1f, 1f});
        assertPieces(pieces(ImageMode.fit(), 10, 20, 40, 20, 8, 8, 30f),
                new float[] {
                    17.679492f, 11.339746f, 52.320508f, 31.339746f, 42.320508f, 48.660254f, 7.679492f, 28.660254f,
                    0f, 0f, 1f, 1f
                });
    }

    @Test
    void shouldKeepSharedCornersEqualWhenTurned() {
        // Three columns and two rows of tiles
        List<ImageGeometry.Piece> pieces = pieces(ImageMode.repeat(), 3, 7, 25, 12, 10, 8, 33f);

        Assertions.assertEquals(6, pieces.size());
        assertSharedCorners(pieces, 3);
    }

    @Test
    void shouldKeepSharedCornersOfNineSliceEqualWhenTurned() {
        ImageMode mode = ImageMode.subImageResize(0, 0, 4, 2, 4, 4, 4, 2, 4, 2, 4, 2, 4, 4);

        List<ImageGeometry.Piece> pieces = pieces(mode, 3, 7, 25, 13, 10, 10, 33f);

        Assertions.assertEquals(9, pieces.size());
        assertSharedCorners(pieces, 3);
    }

    @Test
    void shouldGiveUprightCornersAfterWholeTurns() {
        List<ImageGeometry.Piece> upright = pieces(ImageMode.repeat(), 3, 7, 25, 13, 10, 8, 0f);

        for (float degrees : new float[] {360f, 720f, -360f}) {
            Assertions.assertTrue(ImageGeometry.isWholeTurns(degrees));
            Assertions.assertEquals(upright, pieces(ImageMode.repeat(), 3, 7, 25, 13, 10, 8, degrees));
        }
        Assertions.assertTrue(ImageGeometry.isWholeTurns(0f));
        Assertions.assertFalse(ImageGeometry.isWholeTurns(180f));
        Assertions.assertFalse(ImageGeometry.isWholeTurns(360.5f));
    }

    @Test
    void shouldSkipTilesOutsideVisibleAreaOrOnlyTouchingIt() {
        // Three tiles side by side; the outer two only touch the middle third
        ImageGeometry.VisibleArea middle = new ImageGeometry.VisibleArea(10f, 0f, 20f, 10f);
        ImageGeometry.VisibleArea below = new ImageGeometry.VisibleArea(0f, 10f, 30f, 20f);
        ImageGeometry.VisibleArea first = new ImageGeometry.VisibleArea(0f, 0f, 10f, 10f);

        assertPieces(pieces(ImageMode.repeat(), 0, 0, 30, 10, 10, 10, 0f, middle),
                upright(10, 0, 20, 10, 0f, 0f, 1f, 1f));
        assertPieces(pieces(ImageMode.repeat(), 0, 0, 30, 10, 10, 10, 0f, below));
        assertPieces(pieces(ImageMode.repeat(), 0, 0, 30, 10, 10, 10, 180f, middle),
                new float[] {20, 10, 10, 10, 10, 0, 20, 0, 0f, 0f, 1f, 1f});
        assertPieces(pieces(ImageMode.repeat(), 0, 0, 30, 10, 10, 10, 180f, below));
        // Turned by half a turn, the third tile is where the first one was
        assertPieces(pieces(ImageMode.repeat(), 0, 0, 30, 10, 10, 10, 180f, first),
                new float[] {10, 10, 0, 10, 0, 0, 10, 0, 0f, 0f, 1f, 1f});
    }

    private static List<ImageGeometry.Piece> pieces(ImageMode mode, int x, int y, int width, int height,
                                                    int textureWidth, int textureHeight, float degrees) {
        return pieces(mode, x, y, width, height, textureWidth, textureHeight, degrees, EVERYWHERE);
    }

    private static List<ImageGeometry.Piece> pieces(ImageMode mode, int x, int y, int width, int height,
                                                    int textureWidth, int textureHeight, float degrees,
                                                    ImageGeometry.VisibleArea visibleArea) {
        List<ImageGeometry.Piece> pieces = new ArrayList<>();
        ImageGeometry.forEachVisiblePiece(mode, x, y, width, height, textureWidth, textureHeight, degrees,
                visibleArea, pieces::add);
        return pieces;
    }

    // For pieces that form a grid with the given number of columns, listed row by row
    private static void assertSharedCorners(List<ImageGeometry.Piece> pieces, int columns) {
        for (int index = 0; index < pieces.size(); index++) {
            ImageGeometry.Piece piece = pieces.get(index);
            if (index % columns < columns - 1) {
                ImageGeometry.Piece right = pieces.get(index + 1);
                Assertions.assertEquals(piece.x2(), right.x1());
                Assertions.assertEquals(piece.y2(), right.y1());
                Assertions.assertEquals(piece.x3(), right.x4());
                Assertions.assertEquals(piece.y3(), right.y4());
            }
            if (index + columns < pieces.size()) {
                ImageGeometry.Piece lower = pieces.get(index + columns);
                Assertions.assertEquals(piece.x4(), lower.x1());
                Assertions.assertEquals(piece.y4(), lower.y1());
                Assertions.assertEquals(piece.x3(), lower.x2());
                Assertions.assertEquals(piece.y3(), lower.y2());
            }
        }
    }

    private static float[] upright(float left, float top, float right, float bottom, float u0, float v0, float u1,
                                   float v1) {
        return new float[] {left, top, right, top, right, bottom, left, bottom, u0, v0, u1, v1};
    }

    private static void assertPieces(List<ImageGeometry.Piece> pieces, float[]... expected) {
        Assertions.assertEquals(expected.length, pieces.size());
        for (int i = 0; i < expected.length; i++) {
            ImageGeometry.Piece piece = pieces.get(i);
            String message = "piece " + i + ": " + piece;
            Assertions.assertArrayEquals(Arrays.copyOf(expected[i], 8),
                    new float[] {
                        piece.x1(), piece.y1(), piece.x2(), piece.y2(), piece.x3(), piece.y3(), piece.x4(), piece.y4()
                    }, POSITION_TOLERANCE, message);
            Assertions.assertArrayEquals(Arrays.copyOfRange(expected[i], 8, 12),
                    new float[] {piece.u0(), piece.v0(), piece.u1(), piece.v1()}, COORDINATE_TOLERANCE, message);
        }
    }
}
