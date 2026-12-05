package vn.iriaegis.catalog;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

import tools.jackson.databind.JsonNode;
import vn.iriaegis.auth.Account;
import vn.iriaegis.web.ApiError;
import vn.iriaegis.web.QueryParams;

record SubjectInput(String name, String timeSlot, String instructorId, String status,
                    LocalDate start, LocalDate end) {
    private static final DateTimeFormatter VI_DATE = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    static SubjectInput parse(JsonNode body, Subject current, Account actor) {
        if (!body.isObject()) throw ApiError.invalid("Dữ liệu môn học phải là một đối tượng.");
        String name = text(body, "subject_name", current == null ? null : current.subjectName(), 200);
        String status = text(body, "subject_status", current == null ? "ASSIGNED" : current.subjectStatus(), 80);
        if (name == null || status == null) throw ApiError.invalid("Nhập tên và trạng thái môn học.");
        String instructor = current == null ? null : current.instructorId();
        if (actor.isSuperAdmin()) {
            instructor = text(body, "instructor_id", instructor, 80);
        } else if (current == null) {
            instructor = actor.adminId();
        } else if (body.has("instructor_id") && !actor.adminId().equals(text(body, "instructor_id", null, 80))) {
            throw new ApiError(403, "FORBIDDEN", "Bạn không có quyền đổi giảng viên phụ trách.");
        }
        LocalDate start = date(body, "semester_start_date", current == null ? null : current.semesterStartDate());
        LocalDate end = date(body, "semester_end_date", current == null ? null : current.semesterEndDate());
        if (start != null && end != null && start.isAfter(end)) {
            throw ApiError.invalid("Ngày kết thúc học kỳ phải từ ngày bắt đầu trở đi.");
        }
        return new SubjectInput(name, text(body, "time_slot", current == null ? null : current.timeSlot(), 240),
                instructor, status, start, end);
    }

    static String createId(JsonNode body) {
        String id = text(body, "subject_id", null, 80);
        if (!QueryParams.isValidCode(id)) {
            throw ApiError.invalid("Mã môn học chỉ dùng chữ, số, dấu chấm, gạch ngang hoặc gạch dưới.");
        }
        return id;
    }

    private static LocalDate date(JsonNode body, String key, LocalDate fallback) {
        if (!body.has(key)) return fallback;
        String input = text(body, key, null, 10);
        if (input == null) return null;
        try {
            return LocalDate.parse(input, input.indexOf('/') >= 0 ? VI_DATE : DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException exception) {
            throw ApiError.invalid("Ngày học kỳ phải hợp lệ theo định dạng DD/MM/YYYY hoặc YYYY-MM-DD.");
        }
    }

    private static String text(JsonNode body, String key, String fallback, int maximum) {
        if (!body.has(key)) return fallback;
        JsonNode property = body.get(key);
        if (property.isNull()) return null;
        if (!property.isString()) throw ApiError.invalid("Giá trị " + key + " phải là chuỗi.");
        String value = property.asString().strip();
        if (value.length() > maximum) throw ApiError.invalid("Giá trị " + key + " quá dài.");
        return value.isEmpty() ? null : value;
    }
}
