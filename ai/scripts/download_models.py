from __future__ import annotations

import argparse
import hashlib
import os
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

DIRECT_ONNX_URL = "https://huggingface.co/immich-app/buffalo_s/resolve/main/recognition/model.onnx"
BUFFALO_S_URL = "https://github.com/deepinsight/insightface/releases/download/v0.7/buffalo_s.zip"
TARGET_ENTRY = "w600k_mbf.onnx"
DEFAULT_DEST = Path(__file__).resolve().parent.parent / "models" / TARGET_ENTRY
DEFAULT_SHA256 = "9cc6e4a75f0e2bf0b1aed94578f144d15175f357bdc05e815e5c4a02b319eb4f"
EXPECTED_SHA256 = os.getenv("IRIAEGIS_ARCFACE_SHA256", DEFAULT_SHA256)


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def _download_file(url: str, dest: Path, timeout: int = 120) -> None:
    req = urllib.request.Request(url, headers={"User-Agent": "IriAegis-Setup/1.0"})
    with urllib.request.urlopen(req, timeout=timeout) as resp, dest.open("wb") as out:
        while True:
            chunk = resp.read(65536)
            if not chunk:
                break
            out.write(chunk)


def ensure_arcface_model(dest: Path = DEFAULT_DEST, expected_sha256: str = EXPECTED_SHA256) -> Path:
    dest.parent.mkdir(parents=True, exist_ok=True)
    if dest.is_file():
        actual = sha256_file(dest)
        if not expected_sha256 or actual == expected_sha256:
            print(f"[download_models] OK (cached): {dest} sha256={actual}")
            return dest
        print(f"[download_models] Checksum mismatch on cached {dest}: got {actual}, expected {expected_sha256}", file=sys.stderr)
        dest.unlink()

    with tempfile.TemporaryDirectory() as tmpdir:
        tmp_out = Path(tmpdir) / TARGET_ENTRY
        try:
            print(f"[download_models] Downloading {DIRECT_ONNX_URL} ...")
            _download_file(DIRECT_ONNX_URL, tmp_out, timeout=90)
        except Exception as err:
            print(f"[download_models] Direct mirror failed ({err}), falling back to {BUFFALO_S_URL} ...", file=sys.stderr)
            zip_path = Path(tmpdir) / "buffalo_s.zip"
            _download_file(BUFFALO_S_URL, zip_path, timeout=180)
            with zipfile.ZipFile(zip_path) as zf:
                match = next((n for n in zf.namelist() if Path(n).name == TARGET_ENTRY), None)
                if match is None:
                    raise RuntimeError(f"{TARGET_ENTRY} not found inside {BUFFALO_S_URL}")
                with zf.open(match) as src, tmp_out.open("wb") as dst:
                    dst.write(src.read())

        actual = sha256_file(tmp_out)
        if expected_sha256 and actual != expected_sha256:
            raise RuntimeError(f"SHA-256 mismatch for {TARGET_ENTRY}: got {actual}, expected {expected_sha256}")
        tmp_out.replace(dest)
        print(f"[download_models] Verified {dest} ({dest.stat().st_size} bytes) sha256={actual}")
        return dest


def main() -> int:
    parser = argparse.ArgumentParser(description="Download and verify IriAegis AI models.")
    parser.add_argument("--dest", type=Path, default=DEFAULT_DEST)
    parser.add_argument("--verify-only", action="store_true")
    args = parser.parse_args()

    if args.verify_only:
        if not args.dest.is_file():
            print(f"[download_models] Missing model: {args.dest}", file=sys.stderr)
            return 1
        actual = sha256_file(args.dest)
        if EXPECTED_SHA256 and actual != EXPECTED_SHA256:
            print(f"[download_models] Checksum mismatch: {actual} != {EXPECTED_SHA256}", file=sys.stderr)
            return 1
        print(f"[download_models] Verified: {args.dest} sha256={actual}")
        return 0

    ensure_arcface_model(args.dest)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
