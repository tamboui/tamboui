/*
 * Copyright TamboUI Contributors
 * SPDX-License-Identifier: MIT
 */
package dev.tamboui.image.protocol;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.Deflater;

import dev.tamboui.buffer.Buffer;
import dev.tamboui.error.RuntimeIOException;
import dev.tamboui.image.ImageData;
import dev.tamboui.image.capability.TerminalImageProtocol;
import dev.tamboui.layout.Rect;

/**
 * Renders images using the Kitty Graphics Protocol.
 * <p>
 * The Kitty protocol is a modern graphics protocol that supports PNG images
 * directly, compression, transparency, and pixel-level positioning.
 * <p>
 * Supported by: Kitty, WezTerm, Ghostty, Konsole (recent versions).
 *
 * <h2>Protocol Format</h2>
 * <pre>
 * ESC _ G [control-data] ; [payload] ESC \
 * </pre>
 *
 * <h2>Animation and memory</h2>
 * Frames use RGB or RGBA with fast zlib compression when it saves bandwidth.
 * Each instance reuses one image id and one
 * placement id, so re-transmitting replaces the previous frame instead of
 * leaving it stored in the terminal; without this a stream of frames makes the
 * terminal accumulate one image per frame. Separate instances get separate ids,
 * so independent images do not clobber each other.
 *
 * @see <a href="https://sw.kovidgoyal.net/kitty/graphics-protocol/">Kitty Graphics Protocol</a>
 */
public final class KittyProtocol implements ImageProtocol {

    private static final String APC = "\033_G";  // Application Program Command + 'G' for graphics
    private static final byte[] ST = "\033\\".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] MORE = (APC + "m=1;").getBytes(StandardCharsets.US_ASCII);
    private static final byte[] LAST = (APC + "m=0;").getBytes(StandardCharsets.US_ASCII);
    private static final int CHUNK_SIZE = 4096;   // Maximum chunk size for transmission
    private static final int PLACEMENT_ID = 1;
    private static final AtomicInteger NEXT_IMAGE_ID = new AtomicInteger(1);

    private final int imageId = NEXT_IMAGE_ID.getAndIncrement();

    /**
     * Creates a new Kitty protocol instance.
     */
    public KittyProtocol() {
    }

    @Override
    public void render(ImageData image, Rect area, Buffer buffer, OutputStream rawOutput) throws IOException {
        if (rawOutput == null) {
            throw new RuntimeIOException("Kitty protocol requires raw output stream");
        }

        if (area.isEmpty()) {
            return;
        }

        // Move cursor to position
        String cursorMove = String.format("\033[%d;%dH", area.y() + 1, area.x() + 1);
        rawOutput.write(cursorMove.getBytes(StandardCharsets.US_ASCII));

        boolean alpha = hasTransparency(image);
        byte[] raw = pixels(image, alpha);
        byte[] payload = compress(raw);
        String header = APC + "a=T,f=" + (alpha ? 32 : 24) + ",t=d,s=" + image.width()
                + ",v=" + image.height() + ",i=" + imageId + ",p=" + PLACEMENT_ID
                + ",q=2,C=1,c=" + area.width() + ",r=" + area.height()
                + (payload == raw ? "" : ",o=z");
        sendChunked(rawOutput, header, Base64.getEncoder().encode(payload));
        rawOutput.flush();
    }

    private static boolean hasTransparency(ImageData image) {
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                if (ImageData.alpha(image.pixelAt(x, y)) != 255) {
                    return true;
                }
            }
        }
        return false;
    }

    private static byte[] pixels(ImageData image, boolean alpha) {
        byte[] data = new byte[image.width() * image.height() * (alpha ? 4 : 3)];
        int i = 0;
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                int pixel = image.pixelAt(x, y);
                data[i++] = (byte) ImageData.red(pixel);
                data[i++] = (byte) ImageData.green(pixel);
                data[i++] = (byte) ImageData.blue(pixel);
                if (alpha) {
                    data[i++] = (byte) ImageData.alpha(pixel);
                }
            }
        }
        return data;
    }

    private static byte[] compress(byte[] raw) {
        if (raw.length < 4096) {
            return raw;
        }
        // Stop early on noisy images rather than spending a frame compressing them.
        int limit = raw.length / 2;
        byte[] compressed = new byte[Math.min(64 * 1024, limit)];
        Deflater zlib = new Deflater(Deflater.BEST_SPEED);
        try {
            zlib.setInput(raw);
            zlib.finish();
            int size = zlib.deflate(compressed);
            if (!zlib.finished() && size < limit && zlib.getBytesRead() > size * 2L) {
                compressed = Arrays.copyOf(compressed, limit);
                size += zlib.deflate(compressed, size, limit - size);
            }
            return zlib.finished() ? Arrays.copyOf(compressed, size) : raw;
        } finally {
            zlib.end();
        }
    }

    @Override
    public boolean requiresRawOutput() {
        return true;
    }

    @Override
    public boolean handlesOwnScaling() {
        return true;
    }

    @Override
    public Resolution resolution() {
        // Kitty renders at pixel level, report typical cell pixel ratio
        return new Resolution(8, 16);
    }

    @Override
    public String name() {
        return "Kitty";
    }

    @Override
    public TerminalImageProtocol protocolType() {
        return TerminalImageProtocol.KITTY;
    }

    private static void sendChunked(OutputStream out, String header, byte[] data) throws IOException {
        for (int offset = 0; offset < data.length; offset += CHUNK_SIZE) {
            int length = Math.min(CHUNK_SIZE, data.length - offset);
            boolean more = offset + length < data.length;
            if (offset == 0) {
                out.write((header + (more ? ",m=1;" : ",m=0;")).getBytes(StandardCharsets.US_ASCII));
            } else {
                out.write(more ? MORE : LAST);
            }
            out.write(data, offset, length);
            out.write(ST);
        }
    }
}
