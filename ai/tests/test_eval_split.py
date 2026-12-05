from __future__ import annotations

from pathlib import Path

import pytest

from ai.eval.dataset import (
    SampleRecord,
    build_verification_pairs,
    load_lfw_official_pairs,
    load_manifest,
    split_subject_disjoint,
)


def _sample(pid: str, idx: int, label: str = "bonafide", pai: str = "none") -> SampleRecord:
    return SampleRecord(
        person_id=pid,
        session_id=f"s{idx}",
        device="webcam",
        lighting="indoor",
        label=label,
        pai_type=pai,
        path=Path(f"/tmp/{pid}_{idx}.jpg"),
    )


def test_load_manifest_validates_schema_and_files(tmp_path: Path) -> None:
    img = tmp_path / "p1_01.jpg"
    img.write_bytes(b"fakejpeg")
    manifest = tmp_path / "manifest.csv"
    manifest.write_text(
        "person_id,session_id,device,lighting,label,pai_type,path\n"
        f"p01,s1,webcam,office,bonafide,none,{img.name}\n",
        encoding="utf-8",
    )
    records = load_manifest(manifest, verify_files=True)
    assert len(records) == 1
    assert records[0].person_id == "p01"
    assert records[0].path == img.resolve()

    bad = tmp_path / "bad.csv"
    bad.write_text("person_id,label,path\np01,bonafide,p1_01.jpg\n", encoding="utf-8")
    with pytest.raises(ValueError, match="missing required columns"):
        load_manifest(bad, verify_files=False)

    bad_attack = tmp_path / "bad_attack.csv"
    bad_attack.write_text(
        "person_id,session_id,device,lighting,label,pai_type,path\n"
        f"p01,s1,webcam,office,attack,none,{img.name}\n",
        encoding="utf-8",
    )
    with pytest.raises(ValueError, match="pai_type"):
        load_manifest(bad_attack, verify_files=False)


def test_split_subject_disjoint_has_zero_identity_leakage() -> None:
    records = [_sample(f"person_{p:02d}", s) for p in range(10) for s in range(3)]
    for seed in (7, 42, 99):
        cal, test = split_subject_disjoint(records, cal_ratio=0.7, seed=seed)
        cal_ids = {r.person_id for r in cal}
        test_ids = {r.person_id for r in test}
        assert len(cal_ids) == 7
        assert len(test_ids) == 3
        assert cal_ids.isdisjoint(test_ids)

    cal_a, test_a = split_subject_disjoint(records, cal_ratio=0.7, seed=42)
    cal_b, test_b = split_subject_disjoint(records, cal_ratio=0.7, seed=42)
    assert cal_a == cal_b and test_a == test_b

    cal_pairs = build_verification_pairs(cal_a, max_impostor_ratio=1.0, seed=42)
    test_pairs = build_verification_pairs(test_a, max_impostor_ratio=1.0, seed=42)
    cal_pair_ids = {p.person_a for p in cal_pairs} | {p.person_b for p in cal_pairs}
    test_pair_ids = {p.person_a for p in test_pairs} | {p.person_b for p in test_pairs}
    assert cal_pair_ids.isdisjoint(test_pair_ids)
    assert all(p.path_a != p.path_b for p in cal_pairs + test_pairs)
    assert all((p.person_a == p.person_b) == p.is_same for p in cal_pairs + test_pairs)


def test_load_lfw_official_pairs_supports_both_formats(tmp_path: Path) -> None:
    lfw_root = tmp_path / "lfw"

    folds_file = tmp_path / "pairs.txt"
    folds_file.write_text(
        "2\t1\n"
        "Alice\t1\t2\n"
        "Alice\t1\tBob\t1\n"
        "Carol\t1\t2\n"
        "Carol\t2\tDave\t3\n",
        encoding="utf-8",
    )
    fold_pairs = load_lfw_official_pairs(lfw_root, folds_file)
    assert len(fold_pairs) == 4
    assert [p.fold_id for p in fold_pairs] == [0, 0, 1, 1]
    assert [p.is_same for p in fold_pairs] == [True, False, True, False]
    assert fold_pairs[0].path_b == lfw_root / "Alice" / "Alice_0002.jpg"
    assert fold_pairs[3].path_b == lfw_root / "Dave" / "Dave_0003.jpg"

    dev_file = tmp_path / "pairsDevTest.txt"
    dev_file.write_text(
        "1\n"
        "Alice\t1\t3\n"
        "Alice\t1\tBob\t2\n",
        encoding="utf-8",
    )
    dev_pairs = load_lfw_official_pairs(lfw_root, dev_file)
    assert len(dev_pairs) == 2
    assert dev_pairs[0].is_same is True and dev_pairs[1].is_same is False
