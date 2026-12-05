# Community 33

> 29 nodes

## Key Concepts

- **StudentCsvJobs** (20 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **StudentCsv.java** (11 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsv.java`
- **.enqueue()** (10 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **.runNext()** (10 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **JobSource** (9 connections) — `backend/src/main/java/vn/iriaegis/jobs/JobSource.java`
- **.importRow()** (9 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **JobView** (8 connections) — `backend/src/main/java/vn/iriaegis/jobs/JobView.java`
- **.parse()** (6 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsv.java`
- **StudentCsv** (5 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsv.java`
- **org.apache.commons.csv.CSVRecord** (5 connections)
- **Quyết định** (5 connections) — `docs/decisions/0001-vertical-slice-jdbc-backend.md`
- **ioexception** (5 connections)
- **.findJob()** (4 connections) — `backend/src/main/java/vn/iriaegis/email/ReportEmailJobs.java`
- **.value()** (4 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsv.java`
- **.findJob()** (4 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **.parsesBomQuotedCsvAndRejectsInvalidHeadersOrEmptyRows()** (4 connections) — `backend/src/test/java/vn/iriaegis/enrollment/StudentCsvAndPayloadTest.java`
- **Accepted** (3 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **Result** (3 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **.StudentCsvController()** (3 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvController.java`
- **.finish()** (3 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **.JobController()** (3 connections) — `backend/src/main/java/vn/iriaegis/jobs/JobController.java`
- **.findJob()** (3 connections) — `backend/src/main/java/vn/iriaegis/jobs/JobSource.java`
- **Pending** (2 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- **org.apache.commons.csv.CSVFormat** (2 connections)
- **.StudentCsv()** (1 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentCsv.java`
- *... and 4 more nodes in this community*

## Relationships

- [Community 7](Community_7.md) (18 shared connections)
- [Community 3](Community_3.md) (18 shared connections)
- [Community 10](Community_10.md) (8 shared connections)
- [Community 4](Community_4.md) (7 shared connections)
- [Community 9](Community_9.md) (2 shared connections)
- [Community 11](Community_11.md) (2 shared connections)
- [Community 5](Community_5.md) (1 shared connections)
- [Community 54](Community_54.md) (1 shared connections)
- [Community 37](Community_37.md) (1 shared connections)
- [Community 82](Community_82.md) (1 shared connections)
- [Community 1](Community_1.md) (1 shared connections)

## Source Files

- `backend/src/main/java/vn/iriaegis/email/ReportEmailJobs.java`
- `backend/src/main/java/vn/iriaegis/enrollment/StudentCsv.java`
- `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvController.java`
- `backend/src/main/java/vn/iriaegis/enrollment/StudentCsvJobs.java`
- `backend/src/main/java/vn/iriaegis/jobs/JobController.java`
- `backend/src/main/java/vn/iriaegis/jobs/JobSource.java`
- `backend/src/main/java/vn/iriaegis/jobs/JobView.java`
- `backend/src/test/java/vn/iriaegis/enrollment/StudentCsvAndPayloadTest.java`
- `docs/decisions/0001-vertical-slice-jdbc-backend.md`

## Audit Trail

- EXTRACTED: 91 (88%)
- INFERRED: 12 (12%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*