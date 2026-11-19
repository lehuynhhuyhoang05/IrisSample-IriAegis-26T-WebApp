package vn.iriaegis.enrollment;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.auth.Account;
import vn.iriaegis.web.ApiError;

@Service
class StudentPhotos {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_PIXELS = 20_000_000;

    private final JdbcClient db;
    private final Students students;

    StudentPhotos(JdbcClient db, Students students) {
        this.db = db;
        this.students = students;
    }

    record Photo(MediaType contentType, byte[] bytes) {}

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    Photo get(Account actor, String id) {
        students.detail(actor, id);
        return db.sql("SELECT content_type, image FROM student_photo WHERE student_id = :id")
                .param("id", id).query((row, index) ->
                        new Photo(MediaType.parseMediaType(row.getString("content_type")), row.getBytes("image")))
                .optional().orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Sinh viên chưa có ảnh trên server."));
    }

    @Transactional
    void save(Account actor, String id, MultipartFile file) {
        students.lockForProfileChange(actor, id);
        Photo photo = normalize(file);
        db.sql("""
                INSERT INTO student_photo (student_id, content_type, image) VALUES (:id, :type, :image)
                ON CONFLICT (student_id) DO UPDATE SET content_type = excluded.content_type, image = excluded.image
                """).param("id", id).param("type", photo.contentType().toString()).param("image", photo.bytes()).update();
        db.sql("UPDATE student SET photo_path = :path, updated_at = now(), seq = seq + 1 WHERE student_id = :id")
                .param("id", id).param("path", "/students/" + id + "/photo").update();
    }

    private static Photo normalize(MultipartFile file) {
        if (file.isEmpty() || file.getSize() > MAX_BYTES) throw invalidImage();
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
                return new Photo(detected, output.toByteArray());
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
