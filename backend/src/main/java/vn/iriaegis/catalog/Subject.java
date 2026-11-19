package vn.iriaegis.catalog;

import java.time.LocalDate;
import java.time.OffsetDateTime;

record Subject(String subjectId, String subjectName, String timeSlot, String createdBy,
               String instructorId, String subjectStatus, LocalDate semesterStartDate,
               LocalDate semesterEndDate, OffsetDateTime updatedAt) {}
