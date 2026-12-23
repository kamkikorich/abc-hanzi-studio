#!/usr/bin/env python3
"""Gemini 3.8 Flash TTS batch generation for ABC Hanzi Studio audio assets.

Reads the API key from env GEMINI_API_KEY or ~/.config/gemini-key (never committed).
Uses the REST interactions endpoint directly — no SDK dependency.

Usage:
  python3 gen.py test                       # one tiny probe generation
  python3 gen.py job <spec.json>            # run one job spec file
  python3 gen.py batch <dir>                # run all specs in a directory
"""
from __future__ import annotations

import base64
import json
import os
import sys
import time
import urllib.request
import urllib.error
from pathlib import Path

MODEL = "gemini-3.8-flash-tts"
ENDPOINT = f"https://generativelanguage.googleapis.com/v1beta/interactions"
VOICE_CIKGU = "voice_brprlaub968z"  # Cikgu Jelas 1 (custom Voice Design persona)

STYLE_BASE = (
    "A young female teacher with a bright, crisp, crystal-clear voice. "
    "Sharp precise consonants, clean vowels, articulate and distinctly audible "
    "even at low volume. Warm encouraging tone for young children learning to read. "
    "Steady measured pace, never rushed, never breathy or muddy. "
    "High clarity treble presence, studio-clean quality."
)


def load_key() -> str:
    key = os.environ.get("GEMINI_API_KEY", "").strip()
    if key:
        return key
    p = Path.home() / ".config" / "gemini-key"
    if p.exists():
        return p.read_text().strip()
    raise SystemExit("ERROR: no API key — set GEMINI_API_KEY or write ~/.config/gemini-key")


def generate(text: str, style: str, voice: str, key: str, timeout: int = 180) -> bytes:
    """One TTS generation. Returns WAV bytes."""
    payload = {
        "model": MODEL,
        "input": [{
            "type": "user_input",
            "content": [{
                "type": "text",
                "text": text,
                "annotations": [{
                    "type": "speech_metadata",
                    "style": style,
                }],
            }],
        }],
        "response_format": {"type": "audio"},
        "generation_config": {
            "speech_config": [{"voice": voice}],
        },
    }
    req = urllib.request.Request(
        ENDPOINT,
        data=json.dumps(payload).encode(),
        headers={
            "x-goog-api-key": key,
            "Content-Type": "application/json",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            body = json.loads(resp.read())
    except urllib.error.HTTPError as e:
        detail = e.read().decode(errors="replace")[:800]
        raise RuntimeError(f"HTTP {e.code}: {detail}")

    # extract last audio block: steps[].content[] where type==audio
    audios = []
    for step in body.get("steps", []):
        if step.get("type") != "model_output":
            continue
        for content in step.get("content", []):
            if content.get("type") == "audio" and content.get("data"):
                audios.append(content["data"])
    if not audios:
        raise RuntimeError("no audio in response: " + json.dumps(body)[:600])
    return base64.b64decode(audios[-1])


def run_spec(spec_path: Path, key: str, outdir: Path) -> dict:
    spec = json.loads(spec_path.read_text())
    name = spec["name"]
    text = spec["text"]
    style = spec.get("style", STYLE_BASE)
    voice = spec.get("voice", VOICE_CIKGU)
    t0 = time.time()
    wav = generate(text, style, voice, key)
    outdir.mkdir(parents=True, exist_ok=True)
    out = outdir / f"{name}.wav"
    out.write_bytes(wav)
    return {"name": name, "bytes": len(wav), "secs": round(time.time() - t0, 1), "out": str(out)}


def cmd_test(key: str) -> None:
    wav = generate(
        "e. bi. si. di.",
        STYLE_BASE + " Pronounce each letter name separately with a clear one-second pause between letters.",
        VOICE_CIKGU, key,
    )
    out = Path(__file__).parent / "probe_test.wav"
    out.write_bytes(wav)
    print(json.dumps({"written": str(out), "bytes": len(wav)}))


def main() -> None:
    key = load_key()
    args = sys.argv[1:]
    if not args or args[0] == "test":
        cmd_test(key)
        return
    if args[0] == "job":
        result = run_spec(Path(args[1]), key, Path(args[2]) if len(args) > 2 else Path(__file__).parent / "out")
        print(json.dumps(result))
        return
    if args[0] == "batch":
        specdir = Path(args[1])
        outdir = Path(args[2]) if len(args) > 2 else Path(__file__).parent / "out"
        results = []
        for spec in sorted(specdir.glob("*.json")):
            try:
                results.append(run_spec(spec, key, outdir))
            except Exception as exc:  # keep going, report per-job
                results.append({"name": spec.stem, "error": str(exc)[:400]})
            time.sleep(2)  # be gentle with rate limits
        print(json.dumps(results, indent=1))
        return
    raise SystemExit(f"unknown command: {args[0]}")


if __name__ == "__main__":
    main()
