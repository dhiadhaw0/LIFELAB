package com.lifelab.storage.service;

import com.lifelab.common.exception.InvalidFileException;
import com.lifelab.common.exception.UnsupportedFileTypeException;
import com.lifelab.config.StorageProperties;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.coobird.thumbnailator.Thumbnails;
import net.coobird.thumbnailator.geometry.Positions;
import org.springframework.stereotype.Component;

/**
 * Validates and re-encodes every uploaded image.
 * <ul>
 *   <li>The format is decided from the file's magic bytes, never from the client's Content-Type or filename.</li>
 *   <li>Pixel dimensions are read from the header first, so decompression bombs are rejected before decoding.</li>
 *   <li>The image is decoded and written again, which drops all metadata (EXIF GPS position, camera
 *       serials...) and neutralises polyglot files; EXIF orientation is applied first so photos stay upright.</li>
 *   <li>Only JPEG and PNG are accepted (the JDK has no WebP/GIF-animation support).</li>
 * </ul>
 */
@Component
public class ImageProcessor {

    public enum Mode {
        /** Scale down to fit inside the maximum dimension, preserving aspect ratio. */
        FIT,
        /** Centre-crop to a square and scale down to the avatar size. */
        SQUARE
    }

    public record Processed(byte[] bytes, String contentType, String extension, int width, int height) {
    }

    private final StorageProperties.Limits limits;

    public ImageProcessor(StorageProperties props) {
        this.limits = props.limits();
    }

    public static boolean isJpeg(byte[] b) {
        return b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    public static boolean isPng(byte[] b) {
        return b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    public static boolean isPdf(byte[] b) {
        return b.length > 5 && b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F' && b[4] == '-';
    }

    public Processed process(byte[] input, Mode mode) {
        boolean png = isPng(input);
        if (!png && !isJpeg(input)) {
            throw new UnsupportedFileTypeException("Only JPEG and PNG images are supported");
        }
        String format = png ? "png" : "jpg";
        checkDimensions(input, png ? "png" : "jpeg");

        try {
            // Step 1: decode + apply EXIF orientation (this is the only place orientation is read).
            BufferedImage oriented = Thumbnails.of(new ByteArrayInputStream(input))
                    .useExifOrientation(true)
                    .scale(1.0)
                    .asBufferedImage();

            int w = oriented.getWidth();
            int h = oriented.getHeight();
            var builder = Thumbnails.of(oriented).outputFormat(format).outputQuality(0.85);
            int outW;
            int outH;
            if (mode == Mode.SQUARE) {
                int side = Math.min(w, h);
                int target = Math.min(side, limits.avatarSize());
                builder.sourceRegion(Positions.CENTER, side, side).size(target, target);
                outW = target;
                outH = target;
            } else {
                double scale = Math.min(1.0, (double) limits.maxImageDimension() / Math.max(w, h));
                builder.scale(scale);
                outW = (int) Math.round(w * scale);
                outH = (int) Math.round(h * scale);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            builder.toOutputStream(out);
            return new Processed(out.toByteArray(), png ? "image/png" : "image/jpeg", png ? "png" : "jpg", outW, outH);
        } catch (IOException | RuntimeException e) {
            throw new InvalidFileException("The image could not be read. It may be corrupt.");
        }
    }

    private void checkDimensions(byte[] input, String formatName) {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(input))) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName(formatName);
            if (iis == null || !readers.hasNext()) {
                throw new InvalidFileException("The image could not be read. It may be corrupt.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(iis, true, true);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels <= 0 || pixels > limits.maxImagePixels()) {
                    throw new InvalidFileException("The image is too large (maximum "
                            + limits.maxImagePixels() / 1_000_000 + " megapixels)");
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidFileException invalid) {
                throw invalid;
            }
            throw new InvalidFileException("The image could not be read. It may be corrupt.");
        }
    }
}
