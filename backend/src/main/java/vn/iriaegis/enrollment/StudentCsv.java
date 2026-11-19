package vn.iriaegis.enrollment;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.DuplicateHeaderMode;
import vn.iriaegis.web.ApiError;

final class StudentCsv {
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true)
            .setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW).setTrim(true).get();
    private static final Set<String> HEADERS = Set.of("student_id", "full_name");

    private StudentCsv() {}

    static List<CSVRecord> parse(byte[] bytes) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            if (text.startsWith("\uFEFF")) text = text.substring(1);
            try (var parser = FORMAT.parse(new java.io.StringReader(text))) {
                if (!parser.getHeaderMap().keySet().containsAll(HEADERS)) {
                    throw ApiError.invalid("CSV sinh viên cần cột student_id và full_name.");
                }
                var records = parser.stream().limit(501).toList();
                if (records.isEmpty() || records.size() > 500) {
                    throw ApiError.invalid("CSV cần từ 1 đến 500 dòng dữ liệu.");
                }
                return records;
            }
        } catch (IOException | java.io.UncheckedIOException | IllegalArgumentException error) {
            throw ApiError.invalid("CSV phải dùng UTF-8 và có tiêu đề, số cột, dấu ngoặc kép hợp lệ.");
        }
    }

    static String value(CSVRecord row, String name) {
        if (!row.isMapped(name) || !row.isSet(name)) return null;
        String value = row.get(name).strip();
        return value.isEmpty() ? null : value;
    }
}
