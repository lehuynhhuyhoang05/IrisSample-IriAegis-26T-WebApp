# IriAegis Model Card

This document records provenance, technical specifications, checksums, licenses, and operational limits of all biometric models used in `ai/`.

## 1. Face Embedding Encoder (Primary): `w600k_mbf.onnx`

- **Model ID (`model_version`):** `arcface-w600k-mbf-512d`
- **Architecture:** MobileFaceNet backbone trained with ArcFace (Additive Angular Margin Loss)
- **Training Dataset:** WebFace600K (InsightFace `buffalo_s` release v0.7)
- **Input:** `112 × 112` RGB face crop aligned via 5-point Umeyama similarity transform, normalized `(x - 127.5) / 127.5` in NCHW float32 `(1, 3, 112, 112)`
- **Output:** `512`-dimensional float32 vector, L2-normalized to unit length on $S^{511}$
- **Runtime:** ONNX Runtime (`CPUExecutionProvider`)
- **Size & SHA-256:** `13,616,099` bytes · `9cc6e4a75f0e2bf0b1aed94578f144d15175f357bdc05e815e5c4a02b319eb4f`
- **Distribution:** Downloaded at setup / Docker build time via `python ai/scripts/download_models.py` (excluded from Git via `.gitignore`).
- **License:** **InsightFace Non-Commercial Research License.** Approved strictly for academic coursework, thesis evaluation, research benchmarks, and personal portfolio engineering demonstrations. **Do not deploy commercially** without acquiring appropriate licensing or swapping to a permissive Apache-2.0 encoder (e.g., OpenCV Zoo `face_recognition_sface_2021dec.onnx`, evaluated separately in Stage AI-2).

## 2. Face Embedding Encoder (Legacy Baseline & Rollback): `mobile_face_net.tflite`

- **Model ID (`model_version`):** `mobilefacenet-192d-v1`
- **Architecture:** MobileFaceNet 192-D (Android prototype baseline)
- **Input:** `112 × 112` RGB normalized `(x - 127.5) / 128.0` in NHWC float32 `(1, 112, 112, 3)`
- **Output:** `192`-dimensional unit vector
- **Known Limitations:** Exhibits strong representation anisotropy when paired with unaligned crops (observed cross-identity cosine up to `0.69` between unrelated individuals). Retained in the repository only for A/B ablation benchmarks and emergency `IRIAEGIS_EMBED_BACKEND=mobilefacenet-tflite` rollback.

## 3. Passive Presentation Attack Detection (PAD): `2.7_80x80_MiniFASNetV2.pth`

- **Model ID (`pad_version`):** `minifasnetv2-2.7-80x80`
- **Source:** Silent-Face-Anti-Spoofing (MiniVision) inherited via Group 4 service
- **Input:** `80 × 80` BGR crop scaled `2.7×` around the detected face box
- **Output:** 3-class softmax probabilities; class index `1` represents `real_score`
- **Runtime:** PyTorch CPU (`torch.no_grad()`, eval mode) — planned for ONNX Runtime export & multi-scale ensemble in Stage AI-3.

## 4. Face Landmark Detector: `public/models/face-landmarker/face_landmarker.task`

- **Source:** Google MediaPipe Tasks Vision (`FaceLandmarker`, 478 landmarks including iris centers `468`/`473`)
- **Use:** Single-face detection, 5-point Umeyama alignment landmark extraction, and 6-point 3D head-pose estimation (`solvePnP`).
