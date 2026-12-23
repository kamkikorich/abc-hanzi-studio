#!/usr/bin/env python3
"""Build batch job specs for Gemini TTS generation from tools/audio_manifest.csv.

Output: specs/*.json — each with name, text (verbatim items with separators),
style, voice, and the ordered item id list used later for splitting.
"""
import csv
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MANIFEST = ROOT / "tools" / "audio_manifest.csv"
SPECDIR = Path(__file__).parent / "specs"

STYLE_BASE = (
    "A young female teacher with a bright, crisp, crystal-clear voice. "
    "Sharp precise consonants, clean vowels, articulate and distinctly audible "
    "even at low volume. Warm encouraging tone for young children learning to read. "
    "Steady measured pace, never rushed, never breathy or muddy. "
    "High clarity treble presence, studio-clean quality."
)

PAUSE_NOTE = (
    " Read each item separately and distinctly, with a clear pause of about "
    "one second between items. Do not read any punctuation aloud."
)

LANG_STYLE = {
    "ms-MY": STYLE_BASE + " Pronounce everything in standard Bahasa Melayu (Malaysian Malay) as taught in Malaysian schools." + PAUSE_NOTE,
    "en-US": STYLE_BASE + " Pronounce everything in clear standard English." + PAUSE_NOTE,
    "cmn-CN": STYLE_BASE + " Pronounce everything in standard Mandarin Chinese (Putonghua) with correct tones." + PAUSE_NOTE,
}


def rows():
    with MANIFEST.open(newline="", encoding="utf-8") as f:
        yield from csv.DictReader(f)


def plain_text(row):
    """Verbatim speakable text for one item — strip SSML if present."""
    t = row["teks_sebutan"]
    if t.startswith("<speak>"):
        # for SSML rows the actual glyph is teks_paparan (letters/hanzi)
        return row["teks_paparan"].split()[0]
    return t


def join_items(items):
    # verbatim transcript: "item. item. item." — periods create natural gaps;
    # the style note instructs one-second pauses.
    return "".join(f"{it}. " for it in items).strip()


def main():
    SPECDIR.mkdir(parents=True, exist_ok=True)
    all_rows = list(rows())

    ms_alpha = [r for r in all_rows if r["id"].startswith("ms_") and len(r["id"]) == 4]
    en_alpha = [r for r in all_rows if r["id"].startswith("en_") and len(r["id"]) == 4]
    ms_words = [r for r in all_rows if r["id"].startswith("ms_word_")]
    en_words = [r for r in all_rows if r["id"].startswith("en_word_")]
    hanzi = [r for r in all_rows if r["id"].startswith("zh_u")]
    praises = [r for r in all_rows if r["id"].endswith("_great")]

    jobs = []

    def add(name, group, style_lang):
        items = [plain_text(r) for r in group]
        jobs.append({
            "name": name,
            "text": join_items(items),
            "style": LANG_STYLE[style_lang],
            "items_ids": [r["id"] for r in group],
            "items_text": items,
        })

    add("ms_abjad", ms_alpha, "ms-MY")
    add("en_abjad", en_alpha, "en-US")
    add("ms_words", ms_words, "ms-MY")
    add("en_words", en_words, "en-US")
    # hanzi split into two halves to stay well under the ~60s output cap
    add("zh_hanzi_1", hanzi[:16], "cmn-CN")
    add("zh_hanzi_2", hanzi[16:], "cmn-CN")
    # praises as one job each (different languages, will need review per voice fit)
    for r in praises:
        lang = r["bahasa"]
        jobs.append({
            "name": r["id"],
            "text": plain_text(r),
            "style": LANG_STYLE[lang].replace(PAUSE_NOTE, ""),
            "items_ids": [r["id"]],
            "items_text": [plain_text(r)],
        })

    for job in jobs:
        (SPECDIR / f"{job['name']}.json").write_text(json.dumps(job, indent=1, ensure_ascii=False))
    print(json.dumps({"written": len(jobs), "names": [j["name"] for j in jobs], "dir": str(SPECDIR)}))


if __name__ == "__main__":
    sys.exit(main())
