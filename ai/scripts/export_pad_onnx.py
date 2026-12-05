from __future__ import annotations

import hashlib
import shutil
import subprocess
import urllib.request
from pathlib import Path

import numpy as np
import onnxruntime as ort
import torch
import torch.nn.functional as F

from ai.models.MiniFASNet import MiniFASNetV1SE, MiniFASNetV2

AI_DIR = Path(__file__).resolve().parent.parent
MODELS_DIR = AI_DIR / "models"
CACHE_DIR = AI_DIR / "eval" / ".cache" / "models"

PTH_27_PATH = MODELS_DIR / "2.7_80x80_MiniFASNetV2.pth"
PTH_40_PATH = CACHE_DIR / "4_0_0_80x80_MiniFASNetV1SE.pth"
URL_40_PTH = (
    "https://github.com/minivision-ai/Silent-Face-Anti-Spoofing/raw/master/resources/anti_spoof_models/"
    "4_0_0_80x80_MiniFASNetV1SE.pth"
)

ONNX_27_PATH = MODELS_DIR / "minifasnetv2_2.7_80x80.onnx"
ONNX_40_PATH = MODELS_DIR / "minifasnetv1se_4.0_80x80.onnx"


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def ensure_40_weights() -> Path:
    CACHE_DIR.mkdir(parents=True, exist_ok=True)
    if PTH_40_PATH.is_file() and PTH_40_PATH.stat().st_size > 1_000_000:
        return PTH_40_PATH
    tmp = PTH_40_PATH.with_suffix(".pth.part")
    curl = shutil.which("curl.exe") or shutil.which("curl")
    print(f"[download] {URL_40_PTH} -> {PTH_40_PATH}", flush=True)
    if curl:
        subprocess.run([curl, "-fsSL", "--retry", "3", "-o", str(tmp), URL_40_PTH], check=True)
    else:
        with urllib.request.urlopen(URL_40_PTH, timeout=120) as resp, tmp.open("wb") as out:
            shutil.copyfileobj(resp, out)
    tmp.replace(PTH_40_PATH)
    return PTH_40_PATH


def _load_state(model: torch.nn.Module, pth_path: Path) -> torch.nn.Module:
    state_dict = torch.load(pth_path, map_location="cpu", weights_only=True)
    cleaned = {k.removeprefix("module."): v for k, v in state_dict.items()}
    model.load_state_dict(cleaned)
    model.eval()
    return model


def _export_and_verify(name: str, model: torch.nn.Module, onnx_path: Path) -> dict[str, object]:
    dummy = torch.zeros((1, 3, 80, 80), dtype=torch.float32)
    torch.onnx.export(
        model,
        dummy,
        str(onnx_path),
        export_params=True,
        opset_version=17,
        do_constant_folding=True,
        input_names=["input"],
        output_names=["logits"],
        dynamo=False,
    )

    session = ort.InferenceSession(str(onnx_path), providers=["CPUExecutionProvider"])
    in_name = session.get_inputs()[0].name
    out_name = session.get_outputs()[0].name

    rng = np.random.default_rng(42)
    max_logit_diff = 0.0
    max_prob_diff = 0.0
    with torch.no_grad():
        for _ in range(10):
            sample = rng.uniform(0.0, 255.0, size=(1, 3, 80, 80)).astype(np.float32)
            t_logits = model(torch.from_numpy(sample))
            t_probs = F.softmax(t_logits, dim=1).numpy()

            o_logits = session.run([out_name], {in_name: sample})[0]
            shifted = o_logits - np.max(o_logits, axis=1, keepdims=True)
            exp = np.exp(shifted)
            o_probs = exp / np.sum(exp, axis=1, keepdims=True)

            max_logit_diff = max(max_logit_diff, float(np.max(np.abs(t_logits.numpy() - o_logits))))
            max_prob_diff = max(max_prob_diff, float(np.max(np.abs(t_probs - o_probs))))

    assert max_logit_diff < 1e-5, f"{name} logit drift {max_logit_diff} >= 1e-5"
    assert max_prob_diff < 1e-5, f"{name} prob drift {max_prob_diff} >= 1e-5"

    return {
        "model": name,
        "onnx_file": onnx_path.name,
        "size_bytes": onnx_path.stat().st_size,
        "sha256": sha256_file(onnx_path),
        "max_logit_abs_diff": max_logit_diff,
        "max_prob_abs_diff": max_prob_diff,
    }


def main() -> None:
    p40 = ensure_40_weights()
    m27 = _load_state(MiniFASNetV2(conv6_kernel=(5, 5), num_classes=3), PTH_27_PATH)
    m40 = _load_state(MiniFASNetV1SE(conv6_kernel=(5, 5), num_classes=3), p40)

    r27 = _export_and_verify("MiniFASNetV2 (scale 2.7x)", m27, ONNX_27_PATH)
    r40 = _export_and_verify("MiniFASNetV1SE (scale 4.0x)", m40, ONNX_40_PATH)
    for row in (r27, r40):
        print(row, flush=True)


if __name__ == "__main__":
    main()
