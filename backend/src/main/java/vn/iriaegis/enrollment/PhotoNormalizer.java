package vn.iriaegis.enrollment;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.web.ApiError;

public final class PhotoNormalizer {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_PIXELS = 20_000_000;

    private PhotoNormalizer() {}

    public record NormalizedImage(MediaType contentType, byte[] bytes) {}

    public static NormalizedImage normalize(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) throw invalidImage();
        try (var stream = file.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalidImage();
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                MediaType detected = switch (format) {
                    case "jpeg" -> MediaType.IMAGE_JPEG;
                    case "png" -> MediaType.IMAGE_PNG;
                    default -> throw invalidImage();
                };
                if (!detected.toString().equalsIgnoreCase(file.getContentType())) throw invalidImage();
                reader.setInput(input, true, true);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) throw invalidImage();

                BufferedImage pixels = reader.read(0);
                if (MediaType.IMAGE_JPEG.equals(detected) && pixels.getType() != BufferedImage.TYPE_INT_RGB) {
                    var converted = new BufferedImage(pixels.getWidth(), pixels.getHeight(), BufferedImage.TYPE_INT_RGB);
                    var graphics = converted.createGraphics();
                    try {
                        graphics.drawImage(pixels, 0, 0, null);
                    } finally {
                        graphics.dispose();
                    }
                    pixels = converted;
                }
                var output = new ByteArrayOutputStream();
                if (!ImageIO.write(pixels, format, output) || output.size() > MAX_BYTES) throw invalidImage();
                return new NormalizedImage(detected, output.toByteArray());
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException error) {
            throw invalidImage();
        }
    }

    private static ApiError invalidImage() {
        return ApiError.invalid("Chọn ảnh JPEG/PNG hợp lệ tối đa 5 MB và 20 triệu pixel.");
    }
}
