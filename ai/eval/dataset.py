from __future__ import annotations

import csv
import random
from dataclasses import dataclass
from itertools import combinations
from pathlib import Path

REQUIRED_COLUMNS: tuple[str, ...] = (
    "person_id",
    "session_id",
    "device",
    "lighting",
    "label",
    "pai_type",
    "path",
)
VALID_LABELS: frozenset[str] = frozenset({"bonafide", "attack"})


@dataclass(frozen=True)
class SampleRecord:
    """Single labeled biometric sample from an evaluation manifest CSV."""

    person_id: str
    session_id: str
    device: str
    lighting: str
    label: str
    pai_type: str
    path: Path


@dataclass(frozen=True)
class PairRecord:
    """Verification pair linking two biometric images and ground-truth same-identity flag."""

    person_a: str
    path_a: Path
    person_b: str
    path_b: Path
    is_same: bool
    fold_id: int = 0


def load_manifest(csv_path: Path, verify_files: bool = True) -> list[SampleRecord]:
    """Loads and validates a Track B evaluation manifest CSV."""
    csv_path = Path(csv_path)
    base_dir = csv_path.parent
    records: list[SampleRecord] = []

    with csv_path.open("r", encoding="utf-8-sig", newline="") as handle:
        reader = csv.DictReader(handle)
        if reader.fieldnames is None:
            raise ValueError(f"Empty manifest or missing header in {csv_path}")
        missing_cols = [col for col in REQUIRED_COLUMNS if col not in reader.fieldnames]
        if missing_cols:
            raise ValueError(f"Manifest {csv_path} missing required columns: {missing_cols}")

        for idx, row in enumerate(reader, start=2):
            person_id = (row.get("person_id") or "").strip()
            if not person_id:
                raise ValueError(f"Row {idx}: person_id cannot be empty")
            label = (row.get("label") or "").strip().lower()
            if label not in VALID_LABELS:
                raise ValueError(f"Row {idx}: invalid label {label!r}; expected one of {sorted(VALID_LABELS)}")
            pai_type = (row.get("pai_type") or "").strip().lower()
            if not pai_type:
                raise ValueError(f"Row {idx}: pai_type cannot be empty (use 'none' for bonafide)")
            if label == "bonafide" and pai_type != "none":
                raise ValueError(f"Row {idx}: bonafide sample must have pai_type='none', got {pai_type!r}")
            if label == "attack" and pai_type == "none":
                raise ValueError(f"Row {idx}: attack sample must specify a non-'none' pai_type")

            raw_path = (row.get("path") or "").strip()
            if not raw_path:
                raise ValueError(f"Row {idx}: path cannot be empty")
            resolved = Path(raw_path)
            if not resolved.is_absolute():
                resolved = (base_dir / resolved).resolve()
            if verify_files and not resolved.is_file():
                raise FileNotFoundError(f"Row {idx}: sample file not found: {resolved}")

            records.append(
                SampleRecord(
                    person_id=person_id,
                    session_id=(row.get("session_id") or "").strip() or "default",
                    device=(row.get("device") or "").strip() or "unknown",
                    lighting=(row.get("lighting") or "").strip() or "unknown",
                    label=label,
                    pai_type=pai_type,
                    path=resolved,
                )
            )
    return records


def split_subject_disjoint(
    records: list[SampleRecord],
    cal_ratio: float = 0.70,
    seed: int = 42,
) -> tuple[list[SampleRecord], list[SampleRecord]]:
    """Splits samples into calibration and test partitions with zero person_id overlap."""
    if not (0.0 < cal_ratio < 1.0):
        raise ValueError(f"cal_ratio must be strictly inside (0, 1), got {cal_ratio}")

    subjects = sorted({r.person_id for r in records})
    if len(subjects) < 2:
        raise ValueError(f"Need at least 2 unique identities for subject-disjoint split, got {len(subjects)}")

    rng = random.Random(seed)
    rng.shuffle(subjects)

    n_cal = max(1, min(len(subjects) - 1, int(round(len(subjects) * cal_ratio))))
    cal_ids = set(subjects[:n_cal])
    cal = [r for r in records if r.person_id in cal_ids]
    test = [r for r in records if r.person_id not in cal_ids]
    return cal, test


def build_verification_pairs(
    records: list[SampleRecord],
    max_impostor_ratio: float = 1.0,
    seed: int = 42,
) -> list[PairRecord]:
    """Builds balanced genuine (same person_id) and impostor pairs strictly within a single split."""
    if max_impostor_ratio <= 0.0:
        raise ValueError("max_impostor_ratio must be positive")

    bonafide = [r for r in records if r.label == "bonafide"]
    by_person: dict[str, list[SampleRecord]] = {}
    for item in bonafide:
        by_person.setdefault(item.person_id, []).append(item)

    rng = random.Random(seed)
    genuine: list[PairRecord] = []
    for pid in sorted(by_person):
        samples = by_person[pid]
        if len(samples) < 2:
            continue
        for a, b in combinations(samples, 2):
            genuine.append(
                PairRecord(person_a=a.person_id, path_a=a.path, person_b=b.person_id, path_b=b.path, is_same=True)
            )

    all_impostor: list[PairRecord] = []
    person_ids = sorted(by_person)
    for idx, pid_a in enumerate(person_ids):
        for pid_b in person_ids[idx + 1 :]:
            for a in by_person[pid_a]:
                for b in by_person[pid_b]:
                    all_impostor.append(
                        PairRecord(person_a=a.person_id, path_a=a.path, person_b=b.person_id, path_b=b.path, is_same=False)
                    )

    if genuine and all_impostor:
        target_imp = max(1, int(round(len(genuine) * max_impostor_ratio)))
        if len(all_impostor) > target_imp:
            all_impostor = rng.sample(all_impostor, target_imp)

    combined = genuine + all_impostor
    rng.shuffle(combined)
    return combined


def _lfw_image_path(lfw_root: Path, person: str, index_str: str) -> Path:
    return lfw_root / person / f"{person}_{int(index_str):04d}.jpg"


def load_lfw_official_pairs(lfw_root: Path, pairs_file: Path) -> list[PairRecord]:
    """Parses both 10-fold pairs.txt and single-split pairsDevTrain/pairsDevTest LFW formats."""
    lfw_root = Path(lfw_root)
    lines = [ln.strip() for ln in Path(pairs_file).read_text(encoding="utf-8").splitlines() if ln.strip()]
    if not lines:
        raise ValueError(f"Empty LFW pairs file: {pairs_file}")

    header = lines[0].split()
    pairs: list[PairRecord] = []

    if len(header) == 2:
        n_folds, n_per_half = int(header[0]), int(header[1])
        cursor = 1
        for fold_id in range(n_folds):
            for _ in range(n_per_half):
                person, idx_a, idx_b = lines[cursor].split()
                pairs.append(
                    PairRecord(
                        person_a=person,
                        path_a=_lfw_image_path(lfw_root, person, idx_a),
                        person_b=person,
                        path_b=_lfw_image_path(lfw_root, person, idx_b),
                        is_same=True,
                        fold_id=fold_id,
                    )
                )
                cursor += 1
            for _ in range(n_per_half):
                person_a, idx_a, person_b, idx_b = lines[cursor].split()
                pairs.append(
                    PairRecord(
                        person_a=person_a,
                        path_a=_lfw_image_path(lfw_root, person_a, idx_a),
                        person_b=person_b,
                        path_b=_lfw_image_path(lfw_root, person_b, idx_b),
                        is_same=False,
                        fold_id=fold_id,
                    )
                )
                cursor += 1
        return pairs

    if len(header) == 1:
        n_same = int(header[0])
        for row_idx, line in enumerate(lines[1:]):
            parts = line.split()
            if len(parts) == 3 and row_idx < n_same:
                person, idx_a, idx_b = parts
                pairs.append(
                    PairRecord(
                        person_a=person,
                        path_a=_lfw_image_path(lfw_root, person, idx_a),
                        person_b=person,
                        path_b=_lfw_image_path(lfw_root, person, idx_b),
                        is_same=True,
                        fold_id=0,
                    )
                )
            elif len(parts) == 4:
                person_a, idx_a, person_b, idx_b = parts
                pairs.append(
                    PairRecord(
                        person_a=person_a,
                        path_a=_lfw_image_path(lfw_root, person_a, idx_a),
                        person_b=person_b,
                        path_b=_lfw_image_path(lfw_root, person_b, idx_b),
                        is_same=False,
                        fold_id=0,
                    )
                )
            else:
                raise ValueError(f"Unexpected LFW pair line {row_idx + 2}: {line!r}")
        return pairs

    raise ValueError(f"Unrecognized LFW pairs header: {lines[0]!r}")
