# BiometricVerification

> God node · 39 connections · `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`

**Community:** [Community 5](Community_5.md)

## Connections by Relation

### contains
- BiometricVerification.java `EXTRACTED`
- IdentifiedCheckin `EXTRACTED`
- StoredTemplate `EXTRACTED`
- EnrollmentResult `EXTRACTED`
- VerifiedCheckin `EXTRACTED`
- SessionIssued `EXTRACTED`
- ClaimedSession `EXTRACTED`

### imports
- PublicCheckinController.java `EXTRACTED`
- StudentPortalController.java `EXTRACTED`
- StudentPhotos.java `EXTRACTED`

### method
- .identifyAndRecord() `EXTRACTED`
- .verifyAndRecord() `EXTRACTED`
- .verifyQrCheckin() `EXTRACTED`
- .enrollSelfFace() `EXTRACTED`
- .assertNoSessionProxyCheckin() `EXTRACTED`
- .BiometricVerification() `EXTRACTED`
- .assertNoDuplicateEnrollment() `EXTRACTED`
- .startSession() `EXTRACTED`
- .syncPhotoTemplate() `EXTRACTED`
- .claimSession() `EXTRACTED`
- .findTemplate() `EXTRACTED`
- .unlockFace() `EXTRACTED`
- .recordOutcome() `EXTRACTED`

### references
- org.springframework.jdbc.core.simple.JdbcClient `EXTRACTED`
- org.springframework.stereotype.Service `EXTRACTED`
- Attendance `EXTRACTED`
- tools.jackson.databind.json.JsonMapper `EXTRACTED`
- StudentPortalController `EXTRACTED`
- AiClient `EXTRACTED`
- StudentPhotos `EXTRACTED`
- BiometricAttendanceController `EXTRACTED`
- PublicCheckinController `EXTRACTED`
- vn.iriaegis.catalog.Subjects `EXTRACTED`
- .PublicCheckinController() `EXTRACTED`
- .StudentPhotos() `EXTRACTED`
- .StudentPortalController() `EXTRACTED`
- org.springframework.transaction.support.TransactionTemplate `EXTRACTED`
- vn.iriaegis.attendance.ClassSessions `EXTRACTED`
- .BiometricAttendanceController() `EXTRACTED`

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*