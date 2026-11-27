package vn.iriaegis.email;

import java.util.List;

import org.junit.jupiter.api.Test;
import vn.iriaegis.attendance.Attendance;

import static org.assertj.core.api.Assertions.assertThat;

class ReportEmailCsvTest {
    @Test
    void buildsUtf8BomCsvAndNeutralizesFormulaInjection() {
        var summary = new Attendance.Summary("WEB301", 2, List.of(
                new Attendance.StudentTotal("SV01", "=SUM(A1:A2)", 2, 0, 1.0),
                new Attendance.StudentTotal("SV02", " +cmd|'/c calc'", 1, 1, 0.5),
                new Attendance.StudentTotal("SV03", "Trần \"B\"", 0, 2, 0.0)));

        String csv = ReportEmailJobs.buildCsv(summary);
        assertThat(csv).startsWith("\uFEFF\"Mã SV\",\"Họ tên\",\"Có mặt\",\"Vắng\",\"Tỷ lệ %\"\r\n");
        assertThat(csv).contains("\"SV01\",\"'=SUM(A1:A2)\",\"2\",\"0\",\"100\"");
        assertThat(csv).contains("\"SV02\",\"' +cmd|'/c calc'\",\"1\",\"1\",\"50\"");
        assertThat(csv).contains("\"SV03\",\"Trần \"\"B\"\"\",\"0\",\"2\",\"0\"");
    }
}
