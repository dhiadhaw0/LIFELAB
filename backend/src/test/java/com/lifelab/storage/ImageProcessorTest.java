package com.lifelab.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lifelab.common.exception.InvalidFileException;
import com.lifelab.common.exception.UnsupportedFileTypeException;
import com.lifelab.config.StorageProperties;
import com.lifelab.storage.service.ImageProcessor;
import com.lifelab.storage.service.ImageProcessor.Mode;
import com.lifelab.support.TestImages;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class ImageProcessorTest {

    private static ImageProcessor processor(long maxPixels) {
        var limits = new StorageProperties.Limits(5_242_880, 10_485_760, maxPixels, 2048, 512);
        return new ImageProcessor(new StorageProperties(
                StorageProperties.Type.LOCAL, new StorageProperties.Local("x"),
                new StorageProperties.S3(null, "auto", null, null, null, true), limits));
    }

    private final ImageProcessor processor = processor(30_000_000);

    private static BufferedImage decode(byte[] bytes) throws Exception {
        return ImageIO.read(new ByteArrayInputStream(bytes));
    }

    private static boolean contains(byte[] haystack, String needle) {
        return new String(haystack, StandardCharsets.ISO_8859_1).contains(needle);
    }

    @Test
    void largeImagesAreScaledDownPreservingAspectRatioAndFormat() throws Exception {
        var out = processor.process(TestImages.jpeg(4000, 2000), Mode.FIT);
        assertThat(out.contentType()).isEqualTo("image/jpeg");
        assertThat(ImageProcessor.isJpeg(out.bytes())).isTrue();
        assertThat(out.width()).isEqualTo(2048);
        assertThat(out.height()).isEqualTo(1024);
        var decoded = decode(out.bytes());
        assertThat(decoded.getWidth()).isEqualTo(2048);
        assertThat(decoded.getHeight()).isEqualTo(1024);
    }

    @Test
    void smallImagesAreNeverUpscaled() throws Exception {
        var out = processor.process(TestImages.png(300, 200), Mode.FIT);
        assertThat(ImageProcessor.isPng(out.bytes())).isTrue();
        assertThat(decode(out.bytes()).getWidth()).isEqualTo(300);
        assertThat(decode(out.bytes()).getHeight()).isEqualTo(200);
    }

    @Test
    void pngTransparencyIsPreserved() throws Exception {
        BufferedImage translucent = new BufferedImage(50, 50, BufferedImage.TYPE_INT_ARGB);
        var baos = new java.io.ByteArrayOutputStream();
        ImageIO.write(translucent, "png", baos);
        var decoded = decode(processor.process(baos.toByteArray(), Mode.FIT).bytes());
        assertThat(decoded.getColorModel().hasAlpha()).isTrue();
        assertThat(decoded.getRGB(10, 10) >>> 24).isZero();
    }

    @Test
    void avatarsAreCentreCroppedToASquareAtMostTheAvatarSize() throws Exception {
        var big = processor.process(TestImages.jpeg(1000, 600), Mode.SQUARE);
        assertThat(big.width()).isEqualTo(512);
        assertThat(big.height()).isEqualTo(512);
        assertThat(decode(big.bytes()).getWidth()).isEqualTo(512);
        assertThat(decode(big.bytes()).getHeight()).isEqualTo(512);

        var small = processor.process(TestImages.png(300, 200), Mode.SQUARE);
        assertThat(decode(small.bytes()).getWidth()).isEqualTo(200);
        assertThat(decode(small.bytes()).getHeight()).isEqualTo(200);
    }

    @Test
    void exifMetadataIsStrippedFromTheOutput() {
        String secret = "GPS-LAT-48.8584-LON-2.2945-SERIAL-ABC123";
        byte[] tagged = TestImages.withExif(TestImages.jpeg(200, 100), TestImages.exifWithSecret(secret));
        assertThat(contains(tagged, secret)).as("fixture really contains the secret").isTrue();

        byte[] out = processor.process(tagged, Mode.FIT).bytes();
        assertThat(contains(out, secret)).isFalse();
        assertThat(contains(out, "Exif")).isFalse();
    }

    @Test
    void exifOrientationIsAppliedBeforeMetadataIsDropped() throws Exception {
        // Orientation 6 = "rotate 90 degrees clockwise to display": a 200x100 sensor image shows as 100x200.
        byte[] rotated = TestImages.withExif(TestImages.jpeg(200, 100), TestImages.exifOrientation(6));
        var out = processor.process(rotated, Mode.FIT);
        var decoded = decode(out.bytes());
        assertThat(decoded.getWidth()).isEqualTo(100);
        assertThat(decoded.getHeight()).isEqualTo(200);
        assertThat(out.width()).isEqualTo(100);
        assertThat(out.height()).isEqualTo(200);
    }

    @Test
    void decidesByContentNotByClaimedType() {
        byte[] notAnImage = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> processor.process(notAnImage, Mode.FIT)).isInstanceOf(UnsupportedFileTypeException.class);

        byte[] gif = "GIF89a\u0001\u0000\u0001\u0000".getBytes(StandardCharsets.ISO_8859_1);
        assertThatThrownBy(() -> processor.process(gif, Mode.FIT)).isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void corruptImagesWithAValidSignatureAreRejected() {
        byte[] truncated = java.util.Arrays.copyOf(TestImages.jpeg(200, 200), 60);
        assertThatThrownBy(() -> processor.process(truncated, Mode.FIT)).isInstanceOf(InvalidFileException.class);

        byte[] fake = new byte[200];
        fake[0] = (byte) 0xFF;
        fake[1] = (byte) 0xD8;
        fake[2] = (byte) 0xFF;
        assertThatThrownBy(() -> processor.process(fake, Mode.FIT)).isInstanceOf(InvalidFileException.class);
    }

    @Test
    void decompressionBombsAreRejectedBeforeDecoding() {
        // 1500x1000 = 1.5 MP, over this processor's 1 MP budget; a solid PNG is tiny on the wire.
        byte[] heavy = TestImages.png(1500, 1000);
        assertThat(heavy.length).isLessThan(100_000);
        assertThatThrownBy(() -> processor(1_000_000).process(heavy, Mode.FIT))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("too large");
    }
}
