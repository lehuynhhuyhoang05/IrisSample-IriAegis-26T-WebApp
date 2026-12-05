package vn.iriaegis.web;

import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QueryParamsTest {
    @Test
    void enforcesPaginationBounds() {
        QueryParams.requirePage(1, 0);
        QueryParams.requirePage(500, 10);
        assertThatThrownBy(() -> QueryParams.requirePage(0, 0)).isInstanceOf(ApiError.class);
        assertThatThrownBy(() -> QueryParams.requirePage(501, 0)).isInstanceOf(ApiError.class);
        assertThatThrownBy(() -> QueryParams.requirePage(50, -1)).isInstanceOf(ApiError.class);
    }

    @Test
    void buildsSafeOrderByAndRejectsUnknownColumns() {
        var allowed = Map.of("name", "full_name", "id", "student_id");
        assertThat(QueryParams.orderBy("-name", allowed, "student_id", "bad"))
                .isEqualTo(" ORDER BY full_name DESC, student_id");
        assertThat(QueryParams.orderBy("id", allowed, "student_id", "bad"))
                .isEqualTo(" ORDER BY student_id ASC");
        assertThatThrownBy(() -> QueryParams.orderBy("name; DROP TABLE student", allowed, "student_id", "bad"))
                .isInstanceOf(ApiError.class);
    }

    @Test
    void validatesEmailsAndCodes() {
        assertThat(QueryParams.requireEmail("  user@example.test ", "bad")).isEqualTo("user@example.test");
        assertThat(QueryParams.optionalEmail("   ", "bad")).isNull();
        assertThatThrownBy(() -> QueryParams.requireEmail("not-an-email", "bad")).isInstanceOf(ApiError.class);
        assertThat(QueryParams.isValidCode("SV_2026-01.a")).isTrue();
        assertThat(QueryParams.isValidCode("-bad")).isFalse();
        assertThat(QueryParams.isValidCode("BAD!")).isFalse();
    }
}
