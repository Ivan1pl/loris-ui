package com.ivan1pl.lorisui.imgui.impl;

import java.util.zip.Adler32;

// Encodes font data in the stb_compress format that Dear ImGui's AddFontFromMemoryCompressedTTF reads, without
// compressing it: a header, the data in literal blocks and a trailer with the data's Adler-32 checksum, all numbers
// big-endian
public final class StbCompressedFontData {
    private static final byte[] MAGIC = { 0x57, (byte) 0xBC, 0x00, 0x00 };
    private static final int HEADER_SIZE = 16;
    private static final int LITERAL_OPCODE = 0x07;
    private static final int LITERAL_HEADER_SIZE = 3;
    private static final int MAX_LITERAL_SIZE = 0x10000;
    private static final byte[] END_MARKER = { 0x05, (byte) 0xFA };
    private static final int TRAILER_SIZE = END_MARKER.length + Integer.BYTES;

    private StbCompressedFontData() {}

    public static byte[] encode(byte[] data) {
        int blocks = (data.length + MAX_LITERAL_SIZE - 1) / MAX_LITERAL_SIZE;
        byte[] stream = new byte[HEADER_SIZE + blocks * LITERAL_HEADER_SIZE + data.length + TRAILER_SIZE];
        // The header's second word is the high half of the 64-bit length and its last word is unused; both stay 0
        System.arraycopy(MAGIC, 0, stream, 0, MAGIC.length);
        writeInt(stream, 8, data.length);
        int position = HEADER_SIZE;
        for (int offset = 0; offset < data.length; offset += MAX_LITERAL_SIZE) {
            int size = Math.min(MAX_LITERAL_SIZE, data.length - offset);
            stream[position] = LITERAL_OPCODE;
            stream[position + 1] = (byte) ((size - 1) >>> 8);
            stream[position + 2] = (byte) (size - 1);
            System.arraycopy(data, offset, stream, position + LITERAL_HEADER_SIZE, size);
            position += LITERAL_HEADER_SIZE + size;
        }
        System.arraycopy(END_MARKER, 0, stream, position, END_MARKER.length);
        Adler32 checksum = new Adler32();
        checksum.update(data);
        writeInt(stream, position + END_MARKER.length, (int) checksum.getValue());
        return stream;
    }

    private static void writeInt(byte[] stream, int position, int value) {
        stream[position] = (byte) (value >>> 24);
        stream[position + 1] = (byte) (value >>> 16);
        stream[position + 2] = (byte) (value >>> 8);
        stream[position + 3] = (byte) value;
    }
}
