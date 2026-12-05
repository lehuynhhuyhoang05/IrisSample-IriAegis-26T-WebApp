package vn.iriaegis.catalog;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import com.fasterxml.jackson.annotation.JsonFormat;

public record Subject(String subjectId, String subjectName, String timeSlot, String createdBy,
                      String instructorId, String subjectStatus,
                      @JsonFormat(pattern = "dd/MM/uuuu") LocalDate semesterStartDate,
                      @JsonFormat(pattern = "dd/MM/uuuu") LocalDate semesterEndDate, OffsetDateTime updatedAt) {}
