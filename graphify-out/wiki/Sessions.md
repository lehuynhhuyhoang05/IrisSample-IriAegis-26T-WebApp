# Sessions

> God node · 52 connections · `backend/src/main/java/vn/iriaegis/auth/Sessions.java`

**Community:** [Community 11](Community_11.md)

## Connections by Relation

### contains
- Sessions.java `EXTRACTED`
- LoginTokens `EXTRACTED`
- RefreshedToken `EXTRACTED`

### imports
- AttendanceController.java `EXTRACTED`
- BiometricAttendanceController.java `EXTRACTED`
- StudentController.java `EXTRACTED`
- SubjectController.java `EXTRACTED`
- ClassSessionController.java `EXTRACTED`
- StudentPhotoController.java `EXTRACTED`
- EmailReportController.java `EXTRACTED`
- JobController.java `EXTRACTED`
- StudentCsvController.java `EXTRACTED`

### method
- .requireReadyAccount() `EXTRACTED`
- .requireAccount() `EXTRACTED`
- .start() `EXTRACTED`
- .refresh() `EXTRACTED`
- .verify() `EXTRACTED`
- .Sessions() `EXTRACTED`
- .decodeAccess() `EXTRACTED`
- .revoke() `EXTRACTED`
- .sign() `EXTRACTED`
- .id() `EXTRACTED`

### references
- org.springframework.jdbc.core.simple.JdbcClient `EXTRACTED`
- Accounts `EXTRACTED`
- org.springframework.stereotype.Service `EXTRACTED`
- AuthController `EXTRACTED`
- StudentController `EXTRACTED`
- EmailReportController `EXTRACTED`
- AttendanceController `EXTRACTED`
- BiometricAttendanceController `EXTRACTED`
- SubjectController `EXTRACTED`
- ClassSessionController `EXTRACTED`
- PasswordChange `EXTRACTED`
- StudentPhotoController `EXTRACTED`
- AdminController `EXTRACTED`
- org.springframework.security.oauth2.jwt.JwtEncoder `EXTRACTED`
- org.springframework.security.oauth2.jwt.JwtDecoder `EXTRACTED`
- StudentCsvController `EXTRACTED`
- JobController `EXTRACTED`
- .apiSecurity() `EXTRACTED`
- .AuthController() `EXTRACTED`
- .PasswordChange() `EXTRACTED`
- *…and 10 more `references` connection(s) not listed (lowest-degree first to go)*

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*