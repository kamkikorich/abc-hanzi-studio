#!/usr/bin/env python3
"""Split a Gemini batch recitation wav into per-item clips, trim+normalize,
and write final Ogg Vorbis files into app/src/main/res/raw.

Usage:
  python3 finalize_batch.py <batch.wav> <spec.json> [--dry-run] [--out-review dir]

Count mismatches are reported loudly — never silently misalign items.
"""
from __future__ import annotations

import argparse
import json
import sys
import wave
from pathlib import Path

import numpy as np

PIPE = Path(__file__).resolve().parent
ROOT = PIPE.parents[1]
sys.path.insert(0, str(ROOT / "tools" / "minimax_pipeline"))
sys.path.insert(0, str(ROOT / "tools"))

from split_recitation import speech_segments  # noqa: E402
import generate_audio as ga  # noqa: E402

RAW_DIR = ROOT / "app" / "src" / "main" / "res" / "raw"


def load_wav(path: Path):
    import subprocess
    tmp = path.with_suffix(".16k.tmp.wav")
    subprocess.run(
        ["ffmpeg", "-y", "-v", "error", "-i", str(path), "-ar", "16000", "-ac", "1", str(tmp)],
        check=True,
    )
    w = wave.open(str(tmp), "rb")
    n = w.getnframes()
    x = np.frombuffer(w.readframes(n), dtype=np.int16).copy()
    w.close()
    tmp.unlink()
    return x, 16000


def write_seg(x, fr, a, b, path: Path):
    pad = 0.05
    a = max(0.0, a - pad)
    b = min(len(x) / fr, b + pad)
    seg = x[int(a * fr):int(b * fr)]
    w = wave.open(str(path), "wb")
    w.setnchannels(1)
    w.setsampwidth(2)
    w.setframerate(fr)
    w.writeframes(seg.tobytes())
    w.close()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("wav")
    ap.add_argument("spec")
    ap.add_argument("--dry-run", action="store_true")
    ap.add_argument("--out-review", default=None, help="also write review-copy oggs here")
    ap.add_argument("--skip-items", type=int, default=0, help="leading segments to skip (preamble)")
    args = ap.parse_args()

    wav_path = Path(args.wav)
    spec = json.loads(Path(args.spec).read_text())
    ids = spec["items_ids"]

    x, fr = load_wav(wav_path)
    # merge_gap=0.5: tolerates mid-syllable dips (tone-3 Mandarin, plosive gaps
    # in ec/eks) while items stay separated by ~0.9s+ silence gaps.
    segs = speech_segments(x, fr, thr_db=-35, merge_gap=0.5)
    if args.skip_items:
        segs = segs[args.skip_items:]

    report = {
        "batch": wav_path.name,
        "expected_items": len(ids),
        "segments_found": len(segs),
        "durations": [round(b - a, 2) for a, b in segs],
    }

    if len(segs) != len(ids):
        report["status"] = "MISMATCH"
        print(json.dumps(report, indent=1))
        return 1

    tmpdir = PIPE / "out" / "_segs_tmp"
    tmpdir.mkdir(parents=True, exist_ok=True)
    results = []
    for idx, item_id in enumerate(ids):
        a, b = segs[idx]
        seg_wav = tmpdir / f"{item_id}.wav"
        write_seg(x, fr, a, b, seg_wav)
        if args.dry_run:
            results.append({"id": item_id, "seg": [round(a, 2), round(b, 2)]})
            continue
        out_ogg = RAW_DIR / f"{item_id}.ogg"
        stats = ga.trim_and_normalize_vorbis(seg_wav, out_ogg)
        if args.out_review:
            review_dir = Path(args.out_review)
            review_dir.mkdir(parents=True, exist_ok=True)
            import shutil
            shutil.copy(out_ogg, review_dir / f"{item_id}.ogg")
        results.append({"id": item_id, **stats})

    report["status"] = "ok" if not args.dry_run else "dry-run"
    report["items"] = results
    print(json.dumps(report, indent=1))
    return 0


if __name__ == "__main__":
    sys.exit(main())
