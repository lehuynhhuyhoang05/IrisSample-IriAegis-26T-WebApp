package vn.iriaegis.enrollment;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import vn.iriaegis.web.ApiError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentCsvAndPayloadTest {
    @Test
    void parsesBomQuotedCsvAndRejectsInvalidHeadersOrEmptyRows() {
        byte[] valid = "\uFEFFstudent_id,full_name\r\nSV01,\"Nguyễn, An\"\r\n".getBytes(StandardCharsets.UTF_8);
        var rows = StudentCsv.parse(valid);
        assertThat(rows).hasSize(1);
        assertThat(StudentCsv.value(rows.getFirst(), "student_id")).isEqualTo("SV01");
        assertThat(StudentCsv.value(rows.getFirst(), "full_name")).isEqualTo("Nguyễn, An");

        assertThatThrownBy(() -> StudentCsv.parse("a,b\n1,2\n".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ApiError.class);
        assertThatThrownBy(() -> StudentCsv.parse("student_id,full_name\n".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ApiError.class);
    }

    @Test
    void encryptsDecryptsAndDetectsTamperedCsvPayload() throws Exception {
        byte[] rawKey = new byte[32];
        new SecureRandom().nextBytes(rawKey);
        var payloads = new CsvPayload(new SecretKeySpec(rawKey, "HmacSHA256"));
        byte[] original = "student_id,full_name\nSV01,An\n".getBytes(StandardCharsets.UTF_8);

        byte[] encrypted = payloads.encrypt(original);
        assertThat(encrypted).isNotEqualTo(original);
        assertThat(payloads.decrypt(encrypted)).isEqualTo(original);

        encrypted[encrypted.length - 1] ^= 0x01;
        assertThatThrownBy(() -> payloads.decrypt(encrypted)).isInstanceOf(GeneralSecurityException.class);
    }
}
