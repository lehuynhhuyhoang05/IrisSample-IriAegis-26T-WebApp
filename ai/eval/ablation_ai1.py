from __future__ import annotations

import json
from pathlib import Path

import cv2
import numpy as np

from ai.alignment import align_face_112
from ai.calibration import calibrate_similarity
from ai.pipeline import BiometricPipeline, cosine_similarity
from ai.quality import assess_face_quality

ARTIFACT_DIR = Path(
    r"C:\Users\LOQ\.gemini\antigravity\brain\d3e66ef3-88f4-4f57-af3c-e85e98e72dad\.user_uploaded"
)
LEGACY_REF_DIR = Path(r"D:\Study\Project_HKDN\IrisSample-IriAegis-26T")


def _extract_unaligned_192(pipe_192: BiometricPipeline, img_bgr: np.ndarray) -> list[float]:
    box, _, _ = pipe_192.detect_single_face_with_landmarks(img_bgr)
    crop = img_bgr[box.y : box.y + box.height, box.x : box.x + box.width]
    return pipe_192.extract_embedding_crop(crop)


def _extract_aligned_192(pipe_192: BiometricPipeline, img_bgr: np.ndarray) -> list[float]:
    _, _, pts_5 = pipe_192.detect_single_face_with_landmarks(img_bgr)
    aligned = align_face_112(img_bgr, pts_5)
    return pipe_192.extract_embedding_crop(aligned)


def run_ablation() -> dict[str, object]:
    pipe_192 = BiometricPipeline(embed_backend="mobilefacenet-tflite")
    pipe_512 = BiometricPipeline(embed_backend="arcface-onnx")

    pairs: list[tuple[str, np.ndarray, np.ndarray]] = []

    trump_path = ARTIFACT_DIR / "media_1795862017350_43f6decb.jpg"
    user_screen_path = ARTIFACT_DIR / "media_1795862012504_eb2e6597.jpg"
    admin_ref = LEGACY_REF_DIR / "debug-admin-ref.jpg"
    other_ref = LEGACY_REF_DIR / "debug-superadmin-ref.jpg"

    user_crop = None
    if user_screen_path.is_file():
        screen_img = cv2.imread(str(user_screen_path))
        h, w = screen_img.shape[:2]
        user_crop = screen_img[int(h * 0.36) : int(h * 0.90), int(w * 0.36) : int(w * 0.66)]

    if trump_path.is_file() and user_crop is not None:
        trump_img = cv2.imread(str(trump_path))
        pairs.append(("User (Webcam) vs Donald Trump (Impostor)", user_crop, trump_img))

    if trump_path.is_file() and admin_ref.is_file():
        pairs.append(("Admin Ref vs Donald Trump (Impostor)", cv2.imread(str(admin_ref)), cv2.imread(str(trump_path))))

    if user_crop is not None and admin_ref.is_file():
        pairs.append(("User (Webcam) vs Admin Ref (Genuine Cross-Session)", user_crop, cv2.imread(str(admin_ref))))

    if admin_ref.is_file() and other_ref.is_file():
        pairs.append(("Admin Ref vs SuperAdmin Ref (Genuine Partially Occluded)", cv2.imread(str(admin_ref)), cv2.imread(str(other_ref))))

    rows: list[dict[str, object]] = []
    for label, img_a, img_b in pairs:
        # Sanity check landmarks + FQA on both images
        _, lms_a, pts_a = pipe_512.detect_single_face_with_landmarks(img_a)
        _, lms_b, pts_b = pipe_512.detect_single_face_with_landmarks(img_b)
        assert pts_a[0, 0] < pts_a[1, 0], f"Left/Right eyes swapped on {label} img_a: {pts_a}"
        assert pts_b[0, 0] < pts_b[1, 0], f"Left/Right eyes swapped on {label} img_b: {pts_b}"
        aligned_a = align_face_112(img_a, pts_a)
        aligned_b = align_face_112(img_b, pts_b)
        q_a = assess_face_quality(img_a, aligned_a, lms_a, pts_a, mode="verify")
        q_b = assess_face_quality(img_b, aligned_b, lms_b, pts_b, mode="verify")

        cos_row0 = cosine_similarity(_extract_unaligned_192(pipe_192, img_a), _extract_unaligned_192(pipe_192, img_b))
        cos_row1 = cosine_similarity(_extract_aligned_192(pipe_192, img_a), _extract_aligned_192(pipe_192, img_b))
        emb_512_a = pipe_512.embed_image(img_a, mode="verify")
        emb_512_b = pipe_512.embed_image(img_b, mode="verify")
        cos_row2 = cosine_similarity(emb_512_a["embedding"], emb_512_b["embedding"])

        rows.append(
            {
                "pair": label,
                "quality_a": q_a,
                "quality_b": q_b,
                "row0_192d_no_align": {
                    "raw_cosine": round(cos_row0, 4),
                    "raw_pct": round(cos_row0 * 100, 1),
                    "calibrated_pct": round(calibrate_similarity(cos_row0, "mobilefacenet-192d-v1") * 100, 1),
                },
                "row1_192d_umeyama_5pt": {
                    "raw_cosine": round(cos_row1, 4),
                    "raw_pct": round(cos_row1 * 100, 1),
                    "calibrated_pct": round(calibrate_similarity(cos_row1, "mobilefacenet-192d-v1") * 100, 1),
                },
                "row2_arcface_512d_umeyama_fqa": {
                    "raw_cosine": round(cos_row2, 4),
                    "raw_pct": round(cos_row2 * 100, 1),
                    "calibrated_pct": round(calibrate_similarity(cos_row2, "arcface-w600k-mbf-512d") * 100, 1),
                },
            }
        )

    return {"ablation_results": rows}


if __name__ == "__main__":
    print(json.dumps(run_ablation(), indent=2, ensure_ascii=False))
