package vn.iriaegis.catalog;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;
import vn.iriaegis.auth.Account;
import vn.iriaegis.web.ApiError;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SubjectInputTest {
    private final JsonMapper json = JsonMapper.builder().build();
    private final Account teacher = new Account("ADM-1", UUID.randomUUID(), "t@example.test", "GV", null, "ADMIN", 0, null, null);
    private final Account superAdmin = new Account("ROOT", UUID.randomUUID(), "r@example.test", "Root", null, "SUPER_ADMIN", 0, null, null);

    @Test
    void parsesStrictVietnameseAndIsoDatesAndEnforcesTeacherOwnership() {
        var body = json.readTree("""
                {"subject_id":"WEB301","subject_name":"Web","instructor_id":"ADM-2",
                 "semester_start_date":"25/11/2026","semester_end_date":"2026-12-30"}
                """);
        assertThat(SubjectInput.createId(body)).isEqualTo("WEB301");
        var parsed = SubjectInput.parse(body, null, teacher);
        assertThat(parsed.instructorId()).isEqualTo("ADM-1");
        assertThat(parsed.start()).isEqualTo(LocalDate.of(2026, 11, 25));
        assertThat(parsed.end()).isEqualTo(LocalDate.of(2026, 12, 30));

        var byRoot = SubjectInput.parse(body, null, superAdmin);
        assertThat(byRoot.instructorId()).isEqualTo("ADM-2");
    }

    @Test
    void rejectsImpossibleDatesAndInvertedRange() {
        var badDate = json.readTree("""
                {"subject_name":"Web","semester_end_date":"30/02/2027"}
                """);
        assertThatThrownBy(() -> SubjectInput.parse(badDate, null, teacher)).isInstanceOf(ApiError.class);

        var inverted = json.readTree("""
                {"subject_name":"Web","semester_start_date":"2026-12-01","semester_end_date":"2026-11-01"}
                """);
        assertThatThrownBy(() -> SubjectInput.parse(inverted, null, teacher)).isInstanceOf(ApiError.class);
    }
}
