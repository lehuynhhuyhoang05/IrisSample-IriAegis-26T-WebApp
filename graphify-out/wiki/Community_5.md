# Community 5

> 38 nodes

## Key Concepts

- **BiometricVerification** (42 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.identifyAndRecord()** (19 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.verifyAndRecord()** (18 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.verifyQrCheckin()** (17 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **BiometricMath** (12 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- **.enrollSelfFace()** (10 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.save()** (9 connections) — `backend/src/main/java/vn/iriaegis/enrollment/StudentPhotos.java`
- **.normalize()** (9 connections) — `backend/src/main/java/vn/iriaegis/enrollment/PhotoNormalizer.java`
- **.assertNoDuplicateEnrollment()** (9 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.assertNoSessionProxyCheckin()** (9 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.syncPhotoTemplate()** (8 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.profileFor()** (8 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- **.startSession()** (8 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.calibratedConfidence()** (8 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- **.cosineSimilarity()** (8 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- **.toPostgresRealArray()** (8 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- **.findBestMatchInSubject()** (7 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.toPgVectorLiteral()** (7 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- **.normalizes512dAnd192dVectorsAndComputesCosineAndCalibratedConfidence()** (7 connections) — `backend/src/test/java/vn/iriaegis/biometrics/BiometricMathTest.java`
- **PhotoNormalizer** (6 connections) — `backend/src/main/java/vn/iriaegis/enrollment/PhotoNormalizer.java`
- **IdentifiedCheckin** (6 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.claimSession()** (6 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **StoredTemplate** (5 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **.findTemplate()** (5 connections) — `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- **NormalizedImage** (4 connections) — `backend/src/main/java/vn/iriaegis/enrollment/PhotoNormalizer.java`
- *... and 13 more nodes in this community*

## Relationships

- [Community 3](Community_3.md) (21 shared connections)
- [Community 56](Community_56.md) (15 shared connections)
- [Community 37](Community_37.md) (15 shared connections)
- [Community 94](Community_94.md) (12 shared connections)
- [Community 48](Community_48.md) (6 shared connections)
- [Community 33](Community_33.md) (5 shared connections)
- [Community 65](Community_65.md) (4 shared connections)
- [Community 115](Community_115.md) (4 shared connections)
- [Community 29](Community_29.md) (3 shared connections)
- [Community 1](Community_1.md) (3 shared connections)
- [Community 108](Community_108.md) (2 shared connections)
- [Community 42](Community_42.md) (1 shared connections)

## Source Files

- `backend/src/main/java/vn/iriaegis/biometrics/BiometricMath.java`
- `backend/src/main/java/vn/iriaegis/biometrics/BiometricVerification.java`
- `backend/src/main/java/vn/iriaegis/enrollment/PhotoNormalizer.java`
- `backend/src/main/java/vn/iriaegis/enrollment/StudentPhotos.java`
- `backend/src/test/java/vn/iriaegis/biometrics/BiometricMathTest.java`

## Audit Trail

- EXTRACTED: 164 (86%)
- INFERRED: 26 (14%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*