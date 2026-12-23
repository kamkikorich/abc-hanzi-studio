#!/usr/bin/env python3
"""
Builds compact offline audio assets in app/src/main/res/raw/ (all lowercase [a-z0-9_]):
1) Synthetic pentatonic chimes (sfx_chime_1..5.ogg) and celebration arpeggio (sfx_win.ogg)
   via pure Python waveform synthesis + ffmpeg (100% offline, copyright-free).
2) Optional neural voice clips (ms_great, en_great, zh_great, ms_<a-z>, en_<a-z>, zh_uXXXX)
   via edge-tts + ffmpeg. If edge-tts fails for any clip, app gracefully falls back to Android TTS.
"""
import asyncio
import json
import math
import shutil
import struct
import subprocess
import tempfile
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RAW_DIR = ROOT / "app/src/main/res/raw"
HANZI_INDEX = ROOT / "app/src/main/assets/hanzi/index.json"
RAW_DIR.mkdir(parents=True, exist_ok=True)

SAMPLE_RATE = 44100


def measure_max_db(src: Path) -> float:
    proc = subprocess.run(
        ["ffmpeg", "-i", str(src), "-af", "volumedetect", "-f", "null", "-"],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
        text=True,
        check=True,
    )
    for line in proc.stderr.splitlines():
        if "max_volume:" in line:
            parts = line.split("max_volume:")[1].strip().split()
            return float(parts[0])
    return 0.0


def encode_normalized_vorbis(src: Path, out_ogg: Path, target_peak_db: float = -1.0):
    max_db = measure_max_db(src)
    gain_db = max(-6.0, min(20.0, target_peak_db - max_db))
    af = f"volume={gain_db:.2f}dB,alimiter=limit=0.95"
    subprocess.run(
        [
            "ffmpeg", "-y", "-i", str(src),
            "-af", af,
            "-ar", str(SAMPLE_RATE), "-ac", "1",
            "-c:a", "libvorbis", "-q:a", "3", "-vn",
            str(out_ogg),
        ],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
        check=True,
    )


def write_wav_to_ogg(samples: list[float], out_ogg: Path):
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tf:
        wav_path = Path(tf.name)
    try:
        with wave.open(str(wav_path), "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(SAMPLE_RATE)
            frames = bytearray()
            for s in samples:
                clamped = max(-0.98, min(0.98, s))
                frames.extend(struct.pack("<h", int(clamped * 32767)))
            wf.writeframes(bytes(frames))
        encode_normalized_vorbis(wav_path, out_ogg)
    finally:
        wav_path.unlink(missing_ok=True)


def synth_note(freq: float, duration: float, volume: float = 0.5) -> list[float]:
    n = int(SAMPLE_RATE * duration)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        attack = min(1.0, t / 0.012)
        decay = math.exp(-t * 6.5)
        val = (
            0.70 * math.sin(2 * math.pi * freq * t)
            + 0.22 * math.sin(2 * math.pi * freq * 2 * t)
            + 0.08 * math.sin(2 * math.pi * freq * 3 * t)
        )
        out.append(val * attack * decay * volume)
    return out


def generate_sfx():
    # C5, D5, E5, G5, A5 bright marimba pentatonic chimes
    pentatonic = [523.25, 587.33, 659.25, 783.99, 880.00]
    for i, freq in enumerate(pentatonic, start=1):
        write_wav_to_ogg(synth_note(freq, 0.35, 0.88), RAW_DIR / f"sfx_chime_{i}.ogg")

    # Happy ascending arpeggio chord for Reward screen
    total_dur = 0.95
    n = int(SAMPLE_RATE * total_dur)
    buf = [0.0] * n
    chord = [(0.00, 523.25), (0.10, 659.25), (0.20, 783.99), (0.30, 1046.50)]
    for start, freq in chord:
        note = synth_note(freq, 0.65, 0.55)
        offset = int(start * SAMPLE_RATE)
        for j, sample in enumerate(note):
            if offset + j < n:
                buf[offset + j] += sample
    write_wav_to_ogg(buf, RAW_DIR / "sfx_win.ogg")
    print("Generated 6 synthetic pentatonic SFX OGG files.")


async def generate_tts_clip(edge_tts_mod, text: str, voice: str, rate: str, out_ogg: Path):
    if out_ogg.exists() and out_ogg.stat().st_size > 500:
        return True
    with tempfile.NamedTemporaryFile(suffix=".mp3", delete=False) as tf:
        mp3_path = Path(tf.name)
    try:
        comm = edge_tts_mod.Communicate(text=text, voice=voice, rate=rate)
        await comm.save(str(mp3_path))
        if mp3_path.stat().st_size < 100:
            return False
        encode_normalized_vorbis(mp3_path, out_ogg)
        return True
    except Exception:
        return False
    finally:
        mp3_path.unlink(missing_ok=True)


async def generate_voices():
    try:
        import edge_tts
    except ImportError:
        print("edge-tts Python module not available; skipping neural voice generation (TTS fallback active).")
        return

    jobs = [
        ("ms_great.ogg", "Syabas! Pandainya!", "ms-MY-YasminNeural", "+0%"),
        ("en_great.ogg", "Great job!", "en-US-AnaNeural", "+0%"),
        ("zh_great.ogg", "真棒！", "zh-CN-XiaoxiaoNeural", "+0%"),
    ]
    for ch in "abcdefghijklmnopqrstuvwxyz":
        jobs.append((f"ms_{ch}.ogg", ch.upper(), "ms-MY-YasminNeural", "-10%"))
        jobs.append((f"en_{ch}.ogg", ch.upper(), "en-US-AnaNeural", "-10%"))

    if HANZI_INDEX.exists():
        hanzi_items = json.loads(HANZI_INDEX.read_text(encoding="utf-8"))
        for entry in hanzi_items:
            jobs.append((f"zh_{entry['id']}.ogg", entry["glyph"], "zh-CN-XiaoxiaoNeural", "-15%"))

    sem = asyncio.Semaphore(6)
    ok = 0
    fail = 0

    async def run_one(filename, text, voice, rate):
        nonlocal ok, fail
        async with sem:
            success = await generate_tts_clip(edge_tts, text, voice, rate, RAW_DIR / filename)
            if success:
                ok += 1
            else:
                fail += 1

    await asyncio.gather(*(run_one(*j) for j in jobs))
    print(f"Neural voice generation done: {ok} OK, {fail} skipped/failed (fallback to Android TTS).")


def main():
    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg is required")
    generate_sfx()
    asyncio.run(generate_voices())


if __name__ == "__main__":
    main()
