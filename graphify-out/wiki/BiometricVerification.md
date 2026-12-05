# BiometricVerification

> God node · 42 connections · `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`

**Community:** [Community 5](Community_5.md)

## Connections by Relation

### contains
- BiometricVerification.java `EXTRACTED`
- IdentifiedCheckin `EXTRACTED`
- StoredTemplate `EXTRACTED`
- EnrollmentResult `EXTRACTED`
- VerifiedCheckin `EXTRACTED`
- HnswCandidate `EXTRACTED`
- SessionIssued `EXTRACTED`
- MatchCandidate `EXTRACTED`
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
- .assertNoDuplicateEnrollment() `EXTRACTED`
- .assertNoSessionProxyCheckin() `EXTRACTED`
- .BiometricVerification() `EXTRACTED`
- .startSession() `EXTRACTED`
- .syncPhotoTemplate() `EXTRACTED`
- .findBestMatchInSubject() `EXTRACTED`
- .claimSession() `EXTRACTED`
- .findTemplate() `EXTRACTED`
- .unlockFace() `EXTRACTED`
- .recordOutcome() `EXTRACTED`

### references
- org.springframework.jdbc.core.simple.JdbcClient `EXTRACTED`
- Subjects `EXTRACTED`
- org.springframework.stereotype.Service `EXTRACTED`
- Attendance `EXTRACTED`
- ClassSessions `EXTRACTED`
- StudentPortalController `EXTRACTED`
- tools.jackson.databind.json.JsonMapper `EXTRACTED`
- AiClient `EXTRACTED`
- BiometricAttendanceController `EXTRACTED`
- StudentPhotos `EXTRACTED`
- PublicCheckinController `EXTRACTED`
- .PublicCheckinController() `EXTRACTED`
- .StudentPortalController() `EXTRACTED`
- .BiometricAttendanceController() `EXTRACTED`
- .StudentPhotos() `EXTRACTED`
- org.springframework.transaction.support.TransactionTemplate `EXTRACTED`

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*