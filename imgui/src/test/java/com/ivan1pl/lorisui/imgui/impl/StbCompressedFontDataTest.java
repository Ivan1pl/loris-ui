package com.ivan1pl.lorisui.imgui.impl;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.zip.Adler32;

class StbCompressedFontDataTest {
    private static final int HEADER_SIZE = 16;
    private static final int BLOCK_SIZE = 0x10000;

    @Test
    void shouldWriteHeaderWithMagicAndLength() {
        byte[] stream = StbCompressedFontData.encode(data(300));

        Assertions.assertArrayEquals(new byte[] { 0x57, (byte) 0xBC, 0, 0, 0, 0, 0, 0, 0, 0, 0x01, 0x2C, 0, 0, 0, 0 },
                Arrays.copyOf(stream, HEADER_SIZE));
    }

    @Test
    void shouldStoreDataInOneLiteralBlockUpTo64KiB() {
        byte[] data = data(BLOCK_SIZE);

        byte[] stream = StbCompressedFontData.encode(data);

        Assertions.assertEquals(HEADER_SIZE + 3 + BLOCK_SIZE + 6, stream.length);
        Assertions.assertArrayEquals(new byte[] { 0x07, (byte) 0xFF, (byte) 0xFF },
                Arrays.copyOfRange(stream, HEADER_SIZE, HEADER_SIZE + 3));
        Assertions.assertArrayEquals(data, Arrays.copyOfRange(stream, HEADER_SIZE + 3, HEADER_SIZE + 3 + BLOCK_SIZE));
    }

    @Test
    void shouldSplitLongerDataIntoLiteralBlocks() {
        byte[] data = data(BLOCK_SIZE + 2);

        byte[] stream = StbCompressedFontData.encode(data);

        int second = HEADER_SIZE + 3 + BLOCK_SIZE;
        Assertions.assertEquals(second + 3 + 2 + 6, stream.length);
        Assertions.assertArrayEquals(new byte[] { 0x07, 0x00, 0x01, data[BLOCK_SIZE], data[BLOCK_SIZE + 1] },
                Arrays.copyOfRange(stream, second, second + 5));
    }

    @Test
    void shouldEndWithMarkerAndAdler32OfData() {
        byte[] data = data(1000);
        Adler32 adler32 = new Adler32();
        adler32.update(data);
        int checksum = (int) adler32.getValue();

        byte[] stream = StbCompressedFontData.encode(data);
        byte[] trailer = new byte[] {
            0x05, (byte) 0xFA, (byte) (checksum >>> 24), (byte) (checksum >>> 16), (byte) (checksum >>> 8),
            (byte) checksum
        };

        Assertions.assertArrayEquals(trailer, Arrays.copyOfRange(stream, stream.length - 6, stream.length));
    }

    private static byte[] data(int size) {
        byte[] data = new byte[size];
        for (int index = 0; index < size; index++) {
            data[index] = (byte) (index * 31 + 7);
        }
        return data;
    }
}
