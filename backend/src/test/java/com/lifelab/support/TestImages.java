package com.lifelab.support;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/** Builds small real images (and hand-crafted EXIF) for upload tests. */
public final class TestImages {

    private TestImages() {
    }

    public static byte[] png(int w, int h) {
        return encode(draw(w, h, BufferedImage.TYPE_INT_ARGB), "png");
    }

    public static byte[] jpeg(int w, int h) {
        return encode(draw(w, h, BufferedImage.TYPE_INT_RGB), "jpg");
    }

    private static BufferedImage draw(int w, int h, int type) {
        BufferedImage img = new BufferedImage(w, h, type);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.ORANGE);
        g.fillRect(0, 0, w, h);
        g.setColor(Color.BLUE);
        g.fillRect(0, 0, Math.max(1, w / 4), Math.max(1, h / 4)); // marks the top-left corner
        g.dispose();
        return img;
    }

    private static byte[] encode(BufferedImage img, String format) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, format, out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Inserts an APP1 (EXIF) segment right after the JPEG SOI marker. */
    public static byte[] withExif(byte[] jpeg, byte[] exifPayload) {
        int len = exifPayload.length + 2;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);
        out.write(0xFF);
        out.write(0xE1);
        out.write(len >> 8);
        out.write(len & 0xFF);
        out.writeBytes(exifPayload);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }

    /** A minimal big-endian EXIF block holding only the Orientation tag. */
    public static byte[] exifOrientation(int orientation) {
        return new byte[] {
                'E', 'x', 'i', 'f', 0, 0,
                'M', 'M', 0, 42, 0, 0, 0, 8,        // TIFF header, IFD0 at offset 8
                0, 1,                                // one entry
                0x01, 0x12, 0, 3, 0, 0, 0, 1,        // tag 0x0112 Orientation, SHORT, count 1
                0, (byte) orientation, 0, 0,         // value
                0, 0, 0, 0                           // no next IFD
        };
    }

    /** An EXIF block carrying a recognisable string, standing in for GPS / camera-serial data. */
    public static byte[] exifWithSecret(String secret) {
        byte[] head = {'E', 'x', 'i', 'f', 0, 0, 'M', 'M', 0, 42, 0, 0, 0, 8, 0, 0, 0, 0, 0, 0};
        byte[] s = secret.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        byte[] all = new byte[head.length + s.length];
        System.arraycopy(head, 0, all, 0, head.length);
        System.arraycopy(s, 0, all, head.length, s.length);
        return all;
    }
}
