from __future__ import annotations

import math

import cv2
import numpy as np

from ai.errors import BiometricError

# Canonical 3D head coordinates in OpenCV camera frame (+X right, +Y down, +Z into scene)
_FACE_3D_MODEL = np.array(
    [
        [0.0, 0.0, 0.0],          # Nose tip (1)
        [0.0, 63.6, 12.5],        # Chin (152)
        [-43.3, -32.7, 26.0],     # Viewer-left eye outer corner (33)
        [43.3, -32.7, 26.0],      # Viewer-right eye outer corner (263)
        [-28.9, 28.9, 24.1],      # Viewer-left mouth corner (61)
        [28.9, 28.9, 24.1],       # Viewer-right mouth corner (291)
    ],
    dtype=np.float64,
)

_POSE_LANDMARK_INDICES = (1, 152, 33, 263, 61, 291)

_QUALITY_LIMITS = {
    "enroll": {
        "min_iod_px": 30.0,
        "min_blur": 18.0,
        "max_yaw": 30.0,
        "max_pitch": 26.0,
        "max_roll": 25.0,
        "min_brightness": 35.0,
        "max_brightness": 235.0,
    },
    "verify": {
        "min_iod_px": 24.0,
        "min_blur": 12.0,
        "max_yaw": 35.0,
        "max_pitch": 28.0,
        "max_roll": 30.0,
        "min_brightness": 30.0,
        "max_brightness": 240.0,
    },
}


def estimate_head_pose(landmarks, img_w: int, img_h: int) -> tuple[float, float, float]:
    """Estimates 3D head pose (yaw_deg, pitch_deg, roll_deg) using 6-point solvePnP."""
    pts_2d = np.array(
        [[landmarks[idx].x * img_w, landmarks[idx].y * img_h] for idx in _POSE_LANDMARK_INDICES],
        dtype=np.float64,
    )
    focal = float(max(img_w, img_h))
    camera_matrix = np.array(
        [[focal, 0.0, img_w / 2.0], [0.0, focal, img_h / 2.0], [0.0, 0.0, 1.0]],
        dtype=np.float64,
    )
    dist_coeffs = np.zeros((4, 1), dtype=np.float64)

    ok, rvec, tvec = cv2.solvePnP(_FACE_3D_MODEL, pts_2d, camera_matrix, dist_coeffs, flags=cv2.SOLVEPNP_ITERATIVE)
    if not ok or float(tvec[2, 0]) <= 0.0:
        return 0.0, 0.0, 0.0

    rot_mat, _ = cv2.Rodrigues(rvec)
    sy = math.hypot(rot_mat[0, 0], rot_mat[1, 0])
    if sy > 1e-6:
        pitch = math.degrees(math.atan2(rot_mat[2, 1], rot_mat[2, 2]))
        yaw = math.degrees(math.atan2(-rot_mat[2, 0], sy))
        roll = math.degrees(math.atan2(rot_mat[1, 0], rot_mat[0, 0]))
    else:
        pitch = math.degrees(math.atan2(-rot_mat[1, 2], rot_mat[1, 1]))
        yaw = math.degrees(math.atan2(-rot_mat[2, 0], sy))
        roll = 0.0

    return round(yaw, 2), round(pitch, 2), round(roll, 2)


def measure_blur_and_brightness(aligned_112_bgr: np.ndarray) -> tuple[float, float]:
    """Measures sharpness (Laplacian variance) and luminance (Y mean) inside inner face ROI (avoids warp border edges)."""
    roi = aligned_112_bgr[18:94, 18:94]
    gray = cv2.cvtColor(roi, cv2.COLOR_BGR2GRAY)
    blur_score = float(cv2.Laplacian(gray, cv2.CV_64F).var())
    ycrcb = cv2.cvtColor(roi, cv2.COLOR_BGR2YCrCb)
    brightness = float(np.mean(ycrcb[:, :, 0]))
    return round(blur_score, 2), round(brightness, 2)


def assess_face_quality(
    image_bgr: np.ndarray,
    aligned_112_bgr: np.ndarray,
    landmarks,
    src_5pts: np.ndarray,
    mode: str = "verify",
) -> dict[str, float]:
    """Validates resolution, sharpness, head pose, and lighting before face embedding extraction."""
    limits = _QUALITY_LIMITS.get(mode, _QUALITY_LIMITS["verify"])
    img_h, img_w = image_bgr.shape[:2]

    iod_px = float(np.linalg.norm(src_5pts[1] - src_5pts[0]))
    if iod_px < limits["min_iod_px"]:
        raise BiometricError(422, "FACE_TOO_SMALL", "Khuôn mặt quá nhỏ hoặc ở quá xa camera. Hãy tiến gần hơn.")

    blur_score, brightness = measure_blur_and_brightness(aligned_112_bgr)
    if blur_score < limits["min_blur"]:
        raise BiometricError(422, "FACE_BLURRY", "Ảnh khuôn mặt bị mờ. Hãy giữ chắc thiết bị hoặc chọn ảnh rõ nét hơn.")

    if brightness < limits["min_brightness"]:
        raise BiometricError(422, "FACE_POOR_LIGHTING", "Ảnh quá tối hoặc ngược sáng. Hãy di chuyển đến nơi đủ sáng.")
    if brightness > limits["max_brightness"]:
        raise BiometricError(422, "FACE_POOR_LIGHTING", "Ảnh bị chói sáng. Hãy tránh nguồn sáng chiếu thẳng vào mặt.")

    yaw_deg, pitch_deg, roll_deg = estimate_head_pose(landmarks, img_w, img_h)
    if (
        abs(yaw_deg) > limits["max_yaw"]
        or abs(pitch_deg) > limits["max_pitch"]
        or abs(roll_deg) > limits["max_roll"]
    ):
        raise BiometricError(
            422,
            "FACE_POSE_EXTREME",
            f"Góc khuôn mặt nghiêng quá mức (ngang {yaw_deg:.0f}°, ngẩng/cúi {pitch_deg:.0f}°). Hãy nhìn thẳng vào camera.",
        )

    blur_norm = min(1.0, blur_score / 120.0)
    pose_penalty = max(abs(yaw_deg) / limits["max_yaw"], abs(pitch_deg) / limits["max_pitch"], abs(roll_deg) / limits["max_roll"])
    pose_norm = max(0.0, 1.0 - 0.6 * pose_penalty)
    light_norm = max(0.0, 1.0 - abs(brightness - 130.0) / 130.0)
    quality_score = round(max(0.0, min(1.0, 0.45 * blur_norm + 0.35 * pose_norm + 0.20 * light_norm)), 4)

    return {
        "quality_score": quality_score,
        "blur_score": blur_score,
        "yaw_deg": yaw_deg,
        "pitch_deg": pitch_deg,
        "roll_deg": roll_deg,
        "brightness": brightness,
        "iod_px": round(iod_px, 2),
    }
