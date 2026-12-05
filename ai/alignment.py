from __future__ import annotations

import cv2
import numpy as np

from ai.errors import BiometricError

# Standard InsightFace ArcFace 112x112 5-point destination reference coordinates:
# [viewer-left eye, viewer-right eye, nose tip, viewer-left mouth corner, viewer-right mouth corner]
ARCFACE_DST_5PTS = np.array(
    [
        [38.2946, 51.6963],
        [73.5318, 51.5014],
        [56.0252, 71.7366],
        [41.5493, 92.3655],
        [70.7299, 92.2041],
    ],
    dtype=np.float32,
)


def extract_5pts_from_mediapipe(landmarks, img_w: int, img_h: int) -> np.ndarray:
    """Extracts 5 canonical face landmarks (in pixel coordinates) from MediaPipe 468/478 landmarks."""
    if len(landmarks) > 473:
        left_eye = (landmarks[468].x * img_w, landmarks[468].y * img_h)
        right_eye = (landmarks[473].x * img_w, landmarks[473].y * img_h)
    else:
        left_eye = (
            (landmarks[33].x + landmarks[133].x) * 0.5 * img_w,
            (landmarks[33].y + landmarks[133].y) * 0.5 * img_h,
        )
        right_eye = (
            (landmarks[362].x + landmarks[263].x) * 0.5 * img_w,
            (landmarks[362].y + landmarks[263].y) * 0.5 * img_h,
        )

    nose = (landmarks[1].x * img_w, landmarks[1].y * img_h)
    mouth_left = (landmarks[61].x * img_w, landmarks[61].y * img_h)
    mouth_right = (landmarks[291].x * img_w, landmarks[291].y * img_h)

    return np.array([left_eye, right_eye, nose, mouth_left, mouth_right], dtype=np.float32)


def align_face_112(image_bgr: np.ndarray, src_5pts: np.ndarray) -> np.ndarray:
    """Applies 4-DOF Similarity Transform (Umeyama) to warp a face into canonical 112x112 ArcFace space."""
    pts = np.asarray(src_5pts, dtype=np.float32)
    if pts.shape != (5, 2) or not np.all(np.isfinite(pts)):
        raise BiometricError(422, "ALIGNMENT_FAILED", "Không đủ điểm mốc chuẩn để căn chỉnh khuôn mặt.")

    matrix, _ = cv2.estimateAffinePartial2D(pts, ARCFACE_DST_5PTS, method=cv2.LMEDS)
    if matrix is None or not np.all(np.isfinite(matrix)):
        raise BiometricError(422, "ALIGNMENT_FAILED", "Không căn chỉnh được khuôn mặt. Hãy nhìn thẳng vào camera.")

    return cv2.warpAffine(
        image_bgr,
        matrix,
        (112, 112),
        flags=cv2.INTER_LINEAR,
        borderMode=cv2.BORDER_CONSTANT,
        borderValue=(0, 0, 0),
    )
