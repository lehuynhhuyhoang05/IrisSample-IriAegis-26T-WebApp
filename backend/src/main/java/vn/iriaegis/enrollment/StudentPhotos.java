package vn.iriaegis.enrollment;

import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.iriaegis.auth.Account;
import vn.iriaegis.biometrics.BiometricVerification;
import vn.iriaegis.web.ApiError;

@Service
class StudentPhotos {
    private final JdbcClient db;
    private final Students students;
    private final BiometricVerification biometrics;

    StudentPhotos(JdbcClient db, Students students, BiometricVerification biometrics) {
        this.db = db;
        this.students = students;
        this.biometrics = biometrics;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    PhotoNormalizer.NormalizedImage get(Account actor, String id) {
        students.detail(actor, id);
        return db.sql("SELECT content_type, image FROM student_photo WHERE student_id = :id")
                .param("id", id).query((row, index) ->
                        new PhotoNormalizer.NormalizedImage(MediaType.parseMediaType(row.getString("content_type")), row.getBytes("image")))
                .optional().orElseThrow(() -> new ApiError(404, "NOT_FOUND", "Sinh viên chưa có ảnh trên server."));
    }

    @Transactional
    BiometricVerification.EnrollmentResult save(Account actor, String id, MultipartFile file) {
        students.lockForProfileChange(actor, id);
        PhotoNormalizer.NormalizedImage photo = PhotoNormalizer.normalize(file);
        db.sql("""
                INSERT INTO student_photo (student_id, content_type, image) VALUES (:id, :type, :image)
                ON CONFLICT (student_id) DO UPDATE SET content_type = excluded.content_type, image = excluded.image
                """).param("id", id).param("type", photo.contentType().toString()).param("image", photo.bytes()).update();
        db.sql("UPDATE student SET photo_path = :path, updated_at = now(), seq = seq + 1 WHERE student_id = :id")
                .param("id", id).param("path", "/students/" + id + "/photo").update();
        return biometrics.syncPhotoTemplate(id, photo.bytes(), photo.contentType());
    }

    @Transactional
    void unlockFace(Account actor, String id) {
        students.lockForProfileChange(actor, id);
        biometrics.unlockFace(id);
    }
}
