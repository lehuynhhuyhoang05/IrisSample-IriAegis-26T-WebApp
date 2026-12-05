from __future__ import annotations

import argparse
import hashlib
import shutil
import subprocess
import tarfile
import urllib.request
from pathlib import Path

EVAL_ROOT = Path(__file__).resolve().parent
DATA_DIR = EVAL_ROOT / "data" / "lfw"
CACHE_MODEL_DIR = EVAL_ROOT / ".cache" / "models"

HF_LFW_BASE = "https://huggingface.co/datasets/DerrickUnleashed/LFW/resolve/main"
SFACE_URL = (
    "https://github.com/opencv/opencv_zoo/raw/main/models/face_recognition_sface/"
    "face_recognition_sface_2021dec.onnx"
)
SFACE_PATH = CACHE_MODEL_DIR / "face_recognition_sface_2021dec.onnx"

FILES_TO_FETCH: tuple[tuple[str, Path], ...] = (
    (f"{HF_LFW_BASE}/pairs.txt", DATA_DIR / "pairs.txt"),
    (f"{HF_LFW_BASE}/pairsDevTrain.txt", DATA_DIR / "pairsDevTrain.txt"),
    (f"{HF_LFW_BASE}/pairsDevTest.txt", DATA_DIR / "pairsDevTest.txt"),
    (f"{HF_LFW_BASE}/lfw.tgz", DATA_DIR / "lfw.tgz"),
    (SFACE_URL, SFACE_PATH),
)


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def _download_with_resume(url: str, dest: Path, force: bool = False) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.exists() and dest.stat().st_size > 0 and not force:
        print(f"[skip] {dest.relative_to(EVAL_ROOT.parent.parent)} ({dest.stat().st_size:,} bytes)", flush=True)
        return

    tmp = dest.with_suffix(dest.suffix + ".part")
    if tmp.exists():
        tmp.unlink()
    print(f"[download] {url} -> {dest}", flush=True)
    curl_bin = shutil.which("curl.exe") or shutil.which("curl")
    if curl_bin:
        subprocess.run([curl_bin, "-fsSL", "--retry", "3", "-o", str(tmp), url], check=True)
    else:
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 IriAegis-Eval/1.0"})
        with urllib.request.urlopen(req, timeout=180) as resp, tmp.open("wb") as out:
            shutil.copyfileobj(resp, out, length=1 << 16)
    tmp.replace(dest)
    print(f"[ok] {dest.name}: {dest.stat().st_size:,} bytes, sha256={sha256_file(dest)}", flush=True)


def resolve_lfw_images_root(data_dir: Path = DATA_DIR) -> Path:
    nested = data_dir / "lfw"
    if nested.is_dir() and any(nested.iterdir()):
        return nested
    return data_dir


def download_all(force: bool = False) -> Path:
    for url, dest in FILES_TO_FETCH:
        _download_with_resume(url, dest, force=force)

    images_root = resolve_lfw_images_root(DATA_DIR)
    # Check whether extracted directories already exist
    sample_person_dir = images_root / "Aaron_Eckhart"
    if not sample_person_dir.is_dir() or force:
        tgz_path = DATA_DIR / "lfw.tgz"
        print(f"[extract] {tgz_path} -> {DATA_DIR}")
        with tarfile.open(tgz_path, "r:gz") as tar:
            tar.extractall(DATA_DIR, filter="data")
        images_root = resolve_lfw_images_root(DATA_DIR)
        print(f"[ok] extracted LFW images at {images_root}")
    else:
        print(f"[skip] LFW images already extracted at {images_root}")

    return images_root


def main() -> None:
    parser = argparse.ArgumentParser(description="Download LFW benchmark + OpenCV SFace model outside Git.")
    parser.add_argument("--force", action="store_true", help="Re-download and re-extract archives.")
    args = parser.parse_args()
    images_root = download_all(force=args.force)
    n_people = sum(1 for p in images_root.iterdir() if p.is_dir())
    print(f"[ready] LFW identities: {n_people}, SFace sha256: {sha256_file(SFACE_PATH)}")


if __name__ == "__main__":
    main()
