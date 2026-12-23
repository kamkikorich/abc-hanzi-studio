#!/usr/bin/env python3
"""
Generate and review offline audio assets for ABC & Hanzi Tracing Studio.

Build-time only: credentials are read from environment variables and are never
written into the APK or this repository. Supported credential environment variables:
- GOOGLE_APPLICATION_CREDENTIALS: path to a Google service-account JSON file
- GOOGLE_CLOUD_CREDENTIALS_JSON: service-account JSON content (kept only in memory)
- GOOGLE_CLOUD_ACCESS_TOKEN: short-lived OAuth access token

Main commands:
  python3 tools/generate_audio.py list-voices
  python3 tools/generate_audio.py generate-samples
  python3 tools/generate_audio.py generate --force
  python3 tools/generate_audio.py generate --only ms_a,en_a,zh_u4e00
  python3 tools/generate_audio.py build-review
  python3 tools/generate_audio.py validate
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import html
import json
import math
import os
import re
import shutil
import struct
import subprocess
import sys
import tempfile
import time
import wave
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
TOOLS_DIR = ROOT / "tools"
RAW_DIR = ROOT / "app/src/main/res/raw"
MANIFEST_PATH = TOOLS_DIR / "audio_manifest.csv"
VOICES_JSON_PATH = TOOLS_DIR / "voices_list.json"
VOICE_SELECTION_PATH = TOOLS_DIR / "voice_selection.json"
REPORT_PATH = TOOLS_DIR / "audio_generation_report.json"
REVIEW_HTML_PATH = TOOLS_DIR / "review.html"
SAMPLE_DIR = TOOLS_DIR / "audio_samples"

SAMPLE_RATE = 44100
SPEAKING_RATE = 0.88
TARGET_LOUDNESS_LUFS = -18.0
TARGET_TRUE_PEAK_DB = -1.5
LOUDNESS_RANGE_LU = 11.0
LANGUAGES = ("ms-MY", "en-US", "cmn-CN")
LANGUAGE_PREFIX = {"ms-MY": "ms", "en-US": "en", "cmn-CN": "zh"}
REQUIRED_MANIFEST_COLUMNS = ["id", "bahasa", "teks_paparan", "teks_sebutan", "pinyin"]
RESOURCE_ID_RE = re.compile(r"^[a-z0-9_]+$")

MS_ALPHABET_SAMPLE = (
    "e, bi, si, di, i, ef, ji, ec, ai, je, ke, el, em, en, o, pi, "
    "kiu, ar, es, ti, yu, vi, dabliu, eks, wai, zet. "
    "Ayam, bola, cawan."
)

ZH_SAMPLE_PINYIN = [
    ("一", "yi1"),
    ("二", "er4"),
    ("三", "san1"),
    ("四", "si4"),
    ("五", "wu3"),
    ("水", "shui3"),
    ("马", "ma3"),
    ("鱼", "yu2"),
]


def log(message: str) -> None:
    print(message, flush=True)


def fail(message: str, code: int = 2) -> None:
    raise SystemExit(f"ERROR: {message}")


def require_ffmpeg() -> None:
    if not shutil.which("ffmpeg") or not shutil.which("ffprobe"):
        fail("ffmpeg and ffprobe are required on PATH")


def import_texttospeech():
    try:
        from google.cloud import texttospeech  # type: ignore
        return texttospeech
    except ImportError:
        fail(
            "Python package google-cloud-texttospeech is missing. Install with: "
            "python3 -m pip install -r tools/requirements-audio.txt"
        )


def make_tts_client():
    """Create a Google Cloud TTS client from environment-provided credentials only."""
    texttospeech = import_texttospeech()
    scopes = ["https://www.googleapis.com/auth/cloud-platform"]

    credentials_json = os.environ.get("GOOGLE_CLOUD_CREDENTIALS_JSON")
    if credentials_json:
        try:
            from google.oauth2 import service_account  # type: ignore
            info = json.loads(credentials_json)
            credentials = service_account.Credentials.from_service_account_info(
                info, scopes=scopes
            )
            return texttospeech.TextToSpeechClient(credentials=credentials)
        except json.JSONDecodeError:
            fail("GOOGLE_CLOUD_CREDENTIALS_JSON is not valid JSON")

    access_token = os.environ.get("GOOGLE_CLOUD_ACCESS_TOKEN")
    if access_token:
        from google.oauth2.credentials import Credentials  # type: ignore
        return texttospeech.TextToSpeechClient(
            credentials=Credentials(token=access_token)
        )

    credentials_path = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS")
    if credentials_path:
        expanded = Path(credentials_path).expanduser()
        if not expanded.is_file():
            fail(f"GOOGLE_APPLICATION_CREDENTIALS points to a missing file: {expanded}")
        return texttospeech.TextToSpeechClient()

    fail(
        "No Google Cloud credential environment variable found. Set one of: "
        "GOOGLE_APPLICATION_CREDENTIALS (recommended path to service-account JSON), "
        "GOOGLE_CLOUD_CREDENTIALS_JSON, or GOOGLE_CLOUD_ACCESS_TOKEN. "
        "Do not paste credential values into chat or commit them."
    )


def voice_gender_name(texttospeech: Any, gender_value: Any) -> str:
    try:
        return texttospeech.SsmlVoiceGender(gender_value).name
    except Exception:
        return str(gender_value)


def command_list_voices(_args: argparse.Namespace) -> int:
    texttospeech = import_texttospeech()
    client = make_tts_client()
    payload: dict[str, Any] = {
        "retrieved_at_unix": int(time.time()),
        "source": "Google Cloud Text-to-Speech voices.list API",
        "languages": {},
    }

    for language in LANGUAGES:
        response = client.list_voices(language_code=language)
        voices = []
        for voice in response.voices:
            voices.append(
                {
                    "name": voice.name,
                    "languageCodes": list(voice.language_codes),
                    "ssmlGender": voice_gender_name(texttospeech, voice.ssml_gender),
                    "naturalSampleRateHertz": int(voice.natural_sample_rate_hertz),
                }
            )
        voices.sort(key=lambda item: item["name"])
        payload["languages"][language] = voices
        log(f"{language}: {len(voices)} voices from voices.list")
        for item in voices:
            log(
                f"  {item['name']} | {item['ssmlGender']} | "
                f"{item['naturalSampleRateHertz']} Hz"
            )

    VOICES_JSON_PATH.write_text(
        json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    log(f"Wrote {VOICES_JSON_PATH.relative_to(ROOT)}")
    return 0


def voice_rank(name: str) -> tuple[int, str]:
    upper = name.upper()
    if "CHIRP3-HD" in upper:
        group = 0
    elif "NEURAL2" in upper:
        group = 1
    elif "WAVENET" in upper:
        group = 2
    elif "STUDIO" in upper:
        group = 3
    elif "STANDARD" in upper:
        group = 4
    else:
        group = 5
    return group, name.lower()


def select_sample_voices(voices: list[dict[str, Any]], count: int) -> list[dict[str, Any]]:
    ordered = sorted(voices, key=lambda item: voice_rank(item["name"]))
    selected: list[dict[str, Any]] = []
    used_names: set[str] = set()

    # Prefer one female and one male first when available, then fill remaining slots.
    for wanted_gender in ("FEMALE", "MALE", "NEUTRAL"):
        for voice in ordered:
            if len(selected) >= count:
                return selected
            if voice["name"] in used_names:
                continue
            if voice["ssmlGender"] == wanted_gender:
                selected.append(voice)
                used_names.add(voice["name"])
                break

    for voice in ordered:
        if len(selected) >= count:
            break
        if voice["name"] not in used_names:
            selected.append(voice)
            used_names.add(voice["name"])
    return selected


def en_alphabet_sample_ssml() -> str:
    letters = " ".join("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
    return (
        "<speak>"
        f"<say-as interpret-as=\"verbatim\">{letters}</say-as>"
        "<break time=\"250ms\"/>apple, ball, cat."
        "</speak>"
    )


def zh_sample_ssml() -> str:
    parts = []
    for glyph, pinyin in ZH_SAMPLE_PINYIN:
        parts.append(
            f'<phoneme alphabet="pinyin" ph="{pinyin}">{html.escape(glyph)}</phoneme>'
        )
    return "<speak>" + '<break time="180ms"/>'.join(parts) + "</speak>"


def synthesize_bytes(
    client: Any,
    texttospeech: Any,
    *,
    language_code: str,
    voice_name: str,
    spoken_input: str,
    speaking_rate: float = SPEAKING_RATE,
) -> bytes:
    is_ssml = spoken_input.lstrip().lower().startswith("<speak")
    synthesis_input = (
        texttospeech.SynthesisInput(ssml=spoken_input)
        if is_ssml
        else texttospeech.SynthesisInput(text=spoken_input)
    )
    voice = texttospeech.VoiceSelectionParams(
        language_code=language_code,
        name=voice_name,
    )
    audio_config = texttospeech.AudioConfig(
        audio_encoding=texttospeech.AudioEncoding.OGG_OPUS,
        speaking_rate=speaking_rate,
    )
    request = texttospeech.SynthesizeSpeechRequest(
        input=synthesis_input,
        voice=voice,
        audio_config=audio_config,
    )
    response = client.synthesize_speech(request=request, timeout=90)
    return response.audio_content


def run_process(command: list[str], *, capture: bool = True) -> subprocess.CompletedProcess[str]:
    return subprocess.run(
        command,
        stdout=subprocess.PIPE if capture else None,
        stderr=subprocess.PIPE if capture else None,
        text=True,
        check=True,
    )


def ffprobe_duration(path: Path) -> float:
    proc = run_process(
        [
            "ffprobe",
            "-v",
            "error",
            "-show_entries",
            "format=duration",
            "-of",
            "csv=p=0",
            str(path),
        ]
    )
    try:
        return float(proc.stdout.strip())
    except ValueError:
        return 0.0


def measure_volume(path: Path) -> tuple[float, float]:
    proc = subprocess.run(
        ["ffmpeg", "-hide_banner", "-i", str(path), "-af", "volumedetect", "-f", "null", "-"],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.PIPE,
        text=True,
        check=True,
    )
    mean = -91.0
    maximum = -91.0
    for line in proc.stderr.splitlines():
        if "mean_volume:" in line:
            mean = float(line.split("mean_volume:")[1].strip().split()[0])
        elif "max_volume:" in line:
            maximum = float(line.split("max_volume:")[1].strip().split()[0])
    return mean, maximum


def trim_and_normalize_vorbis(src: Path, out_ogg: Path) -> dict[str, Any]:
    """Trim leading/trailing silence, equalize loudness, and encode Ogg Vorbis mono."""
    require_ffmpeg()
    out_ogg.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="abc-audio-") as td:
        work = Path(td)
        trimmed = work / "trimmed.wav"
        untrimmed = work / "untrimmed.wav"

        trim_filter = (
            "silenceremove=start_periods=1:start_threshold=-48dB:start_silence=0.04,"
            "areverse,"
            "silenceremove=start_periods=1:start_threshold=-48dB:start_silence=0.08,"
            "areverse"
        )
        base_cmd = [
            "ffmpeg",
            "-y",
            "-hide_banner",
            "-loglevel",
            "error",
            "-i",
            str(src),
            "-ar",
            str(SAMPLE_RATE),
            "-ac",
            "1",
        ]
        try:
            run_process(
                base_cmd
                + ["-af", trim_filter, "-c:a", "pcm_s16le", str(trimmed)]
            )
        except subprocess.CalledProcessError:
            trimmed = untrimmed

        if not trimmed.exists() or ffprobe_duration(trimmed) < 0.12:
            run_process(base_cmd + ["-c:a", "pcm_s16le", str(untrimmed)])
            trimmed = untrimmed

        mean_db, peak_db = measure_volume(trimmed)
        gain_db = None
        filter_chain = (
            f"loudnorm=I={TARGET_LOUDNESS_LUFS}:TP={TARGET_TRUE_PEAK_DB}:"
            f"LRA={LOUDNESS_RANGE_LU}"
        )

        temp_out = out_ogg.with_name(out_ogg.name + ".tmp.ogg")
        temp_out.unlink(missing_ok=True)
        try:
            run_process(
                [
                    "ffmpeg",
                    "-y",
                    "-hide_banner",
                    "-loglevel",
                    "error",
                    "-i",
                    str(trimmed),
                    "-af",
                    filter_chain,
                    "-ar",
                    str(SAMPLE_RATE),
                    "-ac",
                    "1",
                    "-c:a",
                    "libvorbis",
                    "-q:a",
                    "4",
                    "-vn",
                    str(temp_out),
                ]
            )
            os.replace(temp_out, out_ogg)
        finally:
            temp_out.unlink(missing_ok=True)

    final_mean, final_peak = measure_volume(out_ogg)
    return {
        "duration_seconds": round(ffprobe_duration(out_ogg), 3),
        "input_mean_db": round(mean_db, 2),
        "input_peak_db": round(peak_db, 2),
        "gain_db": gain_db,
        "mean_db": round(final_mean, 2),
        "peak_db": round(final_peak, 2),
        "size_bytes": out_ogg.stat().st_size,
        "sha256": hashlib.sha256(out_ogg.read_bytes()).hexdigest(),
    }


def safe_sample_filename(language_code: str, voice_name: str) -> str:
    prefix = LANGUAGE_PREFIX.get(language_code, language_code.lower())
    safe_voice = re.sub(r"[^a-z0-9_]+", "_", voice_name.lower()).strip("_")
    return f"sample_{prefix}_{safe_voice}.ogg"


def write_sample_review(sample_rows: list[dict[str, Any]]) -> None:
    rows_json = json.dumps(sample_rows, ensure_ascii=False)
    html_doc = """<!doctype html>
<html lang="ms">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Sampel Suara Google Cloud TTS</title>
<style>
body{font-family:system-ui,-apple-system,Segoe UI,sans-serif;margin:24px;background:#fffaf2;color:#263238}
main{max-width:980px;margin:auto}.card{background:white;border:1px solid #eadfd2;border-radius:16px;padding:16px;margin:14px 0;box-shadow:0 1px 4px #0001}
h1{font-size:1.7rem}h2{font-size:1.15rem;margin:0 0 8px}.meta{color:#607d8b;font-size:.92rem}audio{width:100%;margin-top:10px}code{background:#f4f4f4;padding:2px 5px;border-radius:5px}
</style>
</head>
<body><main>
<h1>Sampel suara untuk dipilih</h1>
<p>Setiap fail dijana daripada nama suara sebenar yang dipulangkan oleh <code>voices.list</code>. Pilih satu suara untuk setiap bahasa, kemudian beritahu nama suara tepat.</p>
<div id="rows"></div>
<script>
const ROWS = __ROWS_JSON__;
const root = document.getElementById('rows');
for (const row of ROWS) {
  const card = document.createElement('section'); card.className='card';
  card.innerHTML = `<h2>${row.language} — ${row.voice}</h2>
    <div class="meta">${row.gender} · ${row.sample_rate} Hz · fail: <code>${row.file}</code></div>
    <audio controls preload="none" src="${row.file}"></audio>
    <p><strong>Teks ujian:</strong> ${row.label}</p>`;
  root.appendChild(card);
}
</script>
</main></body></html>
"""
    html_doc = html_doc.replace("__ROWS_JSON__", rows_json)
    (SAMPLE_DIR / "index.html").write_text(html_doc, encoding="utf-8")


def command_generate_samples(args: argparse.Namespace) -> int:
    require_ffmpeg()
    texttospeech = import_texttospeech()
    client = make_tts_client()
    SAMPLE_DIR.mkdir(parents=True, exist_ok=True)

    count = max(1, min(3, args.count))
    sample_inputs = {
        "ms-MY": ("text", MS_ALPHABET_SAMPLE, "Nama huruf Malaysia + ayam/bola/cawan"),
        "en-US": ("ssml", en_alphabet_sample_ssml(), "English letter names + apple/ball/cat"),
        "cmn-CN": ("ssml", zh_sample_ssml(), "Hanzi numerals + shui3/ma3/yu2 with pinyin SSML"),
    }
    all_rows: list[dict[str, Any]] = []

    for language in LANGUAGES:
        response = client.list_voices(language_code=language)
        voices = []
        for voice in response.voices:
            voices.append(
                {
                    "name": voice.name,
                    "languageCodes": list(voice.language_codes),
                    "ssmlGender": voice_gender_name(texttospeech, voice.ssml_gender),
                    "naturalSampleRateHertz": int(voice.natural_sample_rate_hertz),
                }
            )
        selected = select_sample_voices(voices, count)
        if len(selected) < count:
            log(f"WARNING: only {len(selected)} voices available for {language}")

        input_kind, spoken_input, label = sample_inputs[language]
        for voice in selected:
            filename = safe_sample_filename(language, voice["name"])
            out = SAMPLE_DIR / filename
            log(f"Sample {language}: {voice['name']} -> {filename}")
            try:
                content = synthesize_bytes(
                    client,
                    texttospeech,
                    language_code=language,
                    voice_name=voice["name"],
                    spoken_input=spoken_input,
                )
                with tempfile.NamedTemporaryFile(suffix=".ogg", delete=False) as tf:
                    temp_src = Path(tf.name)
                    temp_src.write_bytes(content)
                try:
                    stats = trim_and_normalize_vorbis(temp_src, out)
                finally:
                    temp_src.unlink(missing_ok=True)
                all_rows.append(
                    {
                        "language": language,
                        "voice": voice["name"],
                        "gender": voice["ssmlGender"],
                        "sample_rate": voice["naturalSampleRateHertz"],
                        "file": filename,
                        "label": label,
                        "input_kind": input_kind,
                        "duration_seconds": stats["duration_seconds"],
                        "status": "ok",
                    }
                )
            except Exception as exc:
                all_rows.append(
                    {
                        "language": language,
                        "voice": voice["name"],
                        "gender": voice["ssmlGender"],
                        "sample_rate": voice["naturalSampleRateHertz"],
                        "file": "",
                        "label": label,
                        "input_kind": input_kind,
                        "status": f"failed: {exc}",
                    }
                )
                log(f"WARNING: sample failed for {voice['name']}: {exc}")

    write_sample_review([row for row in all_rows if row.get("file")])
    (SAMPLE_DIR / "sample_manifest.json").write_text(
        json.dumps(all_rows, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    log("Wrote tools/audio_samples/index.html")
    log("Open tools/audio_samples/index.html or serve the repo with: python3 -m http.server 8000")
    return 0


def read_manifest_rows(path: Path = MANIFEST_PATH) -> list[dict[str, str]]:
    if not path.is_file():
        fail(f"Manifest not found: {path}")
    with path.open(newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        if reader.fieldnames != REQUIRED_MANIFEST_COLUMNS:
            fail(
                f"Manifest columns must be exactly {REQUIRED_MANIFEST_COLUMNS}; got {reader.fieldnames}"
            )
        rows = [dict(row) for row in reader]
    validate_manifest_rows(rows)
    return rows


def validate_manifest_rows(rows: list[dict[str, str]]) -> None:
    seen: set[str] = set()
    errors: list[str] = []
    for index, row in enumerate(rows, start=2):
        rid = row.get("id", "")
        lang = row.get("bahasa", "")
        display = row.get("teks_paparan", "")
        spoken = row.get("teks_sebutan", "")
        pinyin = row.get("pinyin", "")
        if not RESOURCE_ID_RE.fullmatch(rid):
            errors.append(f"line {index}: invalid resource id {rid!r}")
        if rid in seen:
            errors.append(f"line {index}: duplicate id {rid!r}")
        seen.add(rid)
        if lang not in LANGUAGES:
            errors.append(f"line {index}: unsupported language {lang!r}")
        if not display:
            errors.append(f"line {index}: teks_paparan is empty")
        if not spoken:
            errors.append(f"line {index}: teks_sebutan is empty")
        if lang == "cmn-CN" and rid.startswith("zh_u") and not re.fullmatch(r"[a-zü]+[0-5]( [a-zü]+[0-5])*", pinyin):
            errors.append(f"line {index}: cmn-CN Hanzi pinyin must use tone numbers, got {pinyin!r}")
    if errors:
        fail("Manifest validation failed:\n" + "\n".join(errors[:40]))


def load_voice_selection() -> dict[str, str]:
    selection: dict[str, str] = {}
    if VOICE_SELECTION_PATH.is_file():
        try:
            raw = json.loads(VOICE_SELECTION_PATH.read_text(encoding="utf-8"))
            for lang in LANGUAGES:
                if isinstance(raw.get(lang), str):
                    selection[lang] = raw[lang]
        except json.JSONDecodeError:
            fail(f"Invalid JSON in {VOICE_SELECTION_PATH}")

    env_map = {
        "ms-MY": "TTS_VOICE_MS",
        "en-US": "TTS_VOICE_EN",
        "cmn-CN": "TTS_VOICE_ZH",
    }
    for lang, env_name in env_map.items():
        if os.environ.get(env_name):
            selection[lang] = os.environ[env_name].strip()

    missing = [lang for lang in LANGUAGES if not selection.get(lang)]
    if missing:
        fail(
            "No selected voice for " + ", ".join(missing) + ". Create "
            "tools/voice_selection.json after listening to samples, for example:\n"
            '{\n  "ms-MY": "<voice from voices.list>",\n'
            '  "en-US": "<voice from voices.list>",\n'
            '  "cmn-CN": "<voice from voices.list>"\n}'
        )

    for lang, voice_name in selection.items():
        expected_prefix = lang.lower()
        if not voice_name.lower().startswith(expected_prefix.lower()):
            fail(f"Selected voice {voice_name!r} does not match language {lang}")
    return selection


def ids_from_review_failures(path: Path) -> list[str]:
    data = json.loads(path.read_text(encoding="utf-8"))
    if isinstance(data, dict) and isinstance(data.get("results"), dict):
        return sorted(
            key for key, value in data["results"].items()
            if str(value).lower() in {"fail", "failed", "gagal"}
        )
    if isinstance(data, list):
        return sorted(str(item) for item in data)
    fail(f"Unsupported review results format in {path}")
    return []


def command_generate(args: argparse.Namespace) -> int:
    require_ffmpeg()
    rows = read_manifest_rows()
    selection = load_voice_selection()
    texttospeech = import_texttospeech()
    client = make_tts_client()

    only: set[str] | None = None
    if args.only:
        only = {item.strip() for item in args.only.split(",") if item.strip()}
    if args.failures_file:
        only = set(ids_from_review_failures(Path(args.failures_file)))

    selected_rows = [row for row in rows if only is None or row["id"] in only]
    if only is not None:
        known = {row["id"] for row in rows}
        unknown = sorted(only - known)
        if unknown:
            fail("Unknown id(s) requested: " + ",".join(unknown))
    if not selected_rows:
        fail("No manifest rows selected")

    REPORT_PATH.parent.mkdir(parents=True, exist_ok=True)
    report_rows: list[dict[str, Any]] = []
    ok = skipped = failed = 0
    force_selected = args.force or only is not None

    for index, row in enumerate(selected_rows, start=1):
        rid = row["id"]
        lang = row["bahasa"]
        out = RAW_DIR / f"{rid}.ogg"
        entry: dict[str, Any] = {
            "id": rid,
            "bahasa": lang,
            "teks_paparan": row["teks_paparan"],
            "voice": selection[lang],
        }
        if out.exists() and not force_selected:
            entry["status"] = "skipped_exists"
            entry.update(measure_existing_audio(out))
            skipped += 1
        else:
            try:
                log(f"[{index}/{len(selected_rows)}] {rid} via {selection[lang]}")
                content = synthesize_bytes(
                    client,
                    texttospeech,
                    language_code=lang,
                    voice_name=selection[lang],
                    spoken_input=row["teks_sebutan"],
                )
                with tempfile.NamedTemporaryFile(suffix=".ogg", delete=False) as tf:
                    temp_src = Path(tf.name)
                    temp_src.write_bytes(content)
                try:
                    stats = trim_and_normalize_vorbis(temp_src, out)
                finally:
                    temp_src.unlink(missing_ok=True)
                entry["status"] = "generated"
                entry.update(stats)
                ok += 1
            except Exception as exc:
                entry["status"] = "failed"
                entry["error"] = str(exc)
                failed += 1
                log(f"WARNING: failed {rid}: {exc}")
        report_rows.append(entry)

    write_generation_report(report_rows)
    log(f"Generation summary: {ok} generated, {skipped} skipped existing, {failed} failed")
    return 1 if failed else 0


def measure_existing_audio(path: Path) -> dict[str, Any]:
    mean, peak = measure_volume(path)
    return {
        "duration_seconds": round(ffprobe_duration(path), 3),
        "mean_db": round(mean, 2),
        "peak_db": round(peak, 2),
        "size_bytes": path.stat().st_size,
        "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
    }


def write_generation_report(rows: list[dict[str, Any]]) -> None:
    payload = {
        "generated_at_unix": int(time.time()),
        "speaking_rate": SPEAKING_RATE,
        "target_loudness_lufs": TARGET_LOUDNESS_LUFS,
        "target_true_peak_db": TARGET_TRUE_PEAK_DB,
        "loudness_range_lu": LOUDNESS_RANGE_LU,
        "rows": rows,
    }
    REPORT_PATH.write_text(json.dumps(payload, ensure_ascii=False, indent=2), encoding="utf-8")


def command_validate(_args: argparse.Namespace) -> int:
    rows = read_manifest_rows()
    missing = []
    invalid = []
    for row in rows:
        path = RAW_DIR / f"{row['id']}.ogg"
        if not path.is_file() or path.stat().st_size < 500:
            missing.append(row["id"])
            continue
        duration = ffprobe_duration(path)
        if duration < 0.10:
            invalid.append(f"{row['id']} duration={duration:.3f}s")
    for idx in range(1, 6):
        path = RAW_DIR / f"sfx_chime_{idx}.ogg"
        if not path.is_file() or path.stat().st_size < 500:
            missing.append(f"sfx_chime_{idx}")
    path = RAW_DIR / "sfx_win.ogg"
    if not path.is_file() or path.stat().st_size < 500:
        missing.append("sfx_win")

    if missing or invalid:
        if missing:
            log("Missing/too small: " + ",".join(missing))
        if invalid:
            log("Invalid duration: " + ",".join(invalid))
        return 1
    log(f"Audio validation PASS: {len(rows)} speech clips + 6 SFX present")
    return 0


def command_build_review(_args: argparse.Namespace) -> int:
    rows = read_manifest_rows()
    write_review_html(rows)
    log(f"Wrote {REVIEW_HTML_PATH.relative_to(ROOT)}")
    return 0


def write_review_html(rows: list[dict[str, str]]) -> None:
    payload_rows = []
    for row in rows:
        audio_rel = f"../app/src/main/res/raw/{row['id']}.ogg"
        disk_path = RAW_DIR / f"{row['id']}.ogg"
        payload_rows.append(
            {
                "id": row["id"],
                "bahasa": row["bahasa"],
                "teks_paparan": row["teks_paparan"],
                "teks_sebutan": row["teks_sebutan"],
                "pinyin": row["pinyin"],
                "audio": audio_rel,
                "exists": disk_path.is_file() and disk_path.stat().st_size >= 500,
            }
        )

    rows_json = json.dumps(payload_rows, ensure_ascii=False)
    html_doc = r"""<!doctype html>
<html lang="ms">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Semakan Audio ABC & Hanzi</title>
<style>
:root{color-scheme:light;--pass:#177245;--fail:#b43b3b;--muted:#61747f;--card:#fff;--line:#eadfd2;--bg:#fff8ec}
body{font-family:system-ui,-apple-system,"Segoe UI",sans-serif;margin:0;background:var(--bg);color:#263238}
main{max-width:1120px;margin:auto;padding:22px}.toolbar{position:sticky;top:0;background:var(--bg);padding:10px 0;z-index:2;border-bottom:1px solid var(--line)}
input,select,button,textarea{font:inherit}input,select{padding:9px 10px;border:1px solid #cbbfae;border-radius:10px;background:white}button{border:0;border-radius:10px;padding:9px 13px;cursor:pointer;background:#e8eef2;color:#263238}button.pass{background:var(--pass);color:white}button.fail{background:var(--fail);color:white}button.copy{background:#294f6d;color:white}.card{background:var(--card);border:1px solid var(--line);border-radius:16px;padding:15px;margin:13px 0;box-shadow:0 1px 4px #0001}.grid{display:grid;grid-template-columns:1fr auto;gap:10px;align-items:start}.id{font-family:ui-monospace,SFMono-Regular,Consolas,monospace;color:#5a6770;font-size:.92rem}.display{font-size:1.5rem;font-weight:750;margin:5px 0}.meta{color:var(--muted);font-size:.94rem}.spoken{margin-top:7px;padding:9px;background:#f7f3ed;border-radius:10px;overflow-wrap:anywhere}audio{width:100%;margin-top:10px}.status{font-weight:800;text-transform:uppercase;font-size:.8rem;letter-spacing:.04em}.status.pass{color:var(--pass)}.status.fail{color:var(--fail)}.missing{color:var(--fail);font-weight:800}.actions{display:flex;gap:8px;margin-top:10px;flex-wrap:wrap}.summary{display:flex;gap:14px;align-items:center;flex-wrap:wrap;margin:10px 0}textarea{width:100%;min-height:70px;margin-top:10px;border-radius:10px;border:1px solid #cbbfae;padding:9px;box-sizing:border-box}.small{font-size:.87rem;color:var(--muted)}
</style>
</head>
<body><main>
<h1>Semakan audio — dengar sebelum lulus</h1>
<p>Alat ini tidak menilai sebutan secara automatik. Tekan <strong>Lulus</strong> atau <strong>Gagal</strong> selepas mendengar. Status disimpan dalam <code>localStorage</code> browser ini.</p>
<p class="small">Cadangan: dari root repo jalankan <code>python3 -m http.server 8000</code>, kemudian buka <code>http://localhost:8000/tools/review.html</code>.</p>
<div class="toolbar">
  <input id="q" placeholder="Cari id/teks…" size="24">
  <select id="lang"><option value="">Semua bahasa</option><option>ms-MY</option><option>en-US</option><option>cmn-CN</option></select>
  <select id="state"><option value="">Semua status</option><option value="unreviewed">Belum semak</option><option value="pass">Lulus</option><option value="fail">Gagal</option></select>
  <button class="copy" onclick="copyFailedIds()">Salin ID gagal</button>
  <button class="copy" onclick="downloadResults()">Muat turun review_results.json</button>
  <div class="summary"><span id="counts"></span></div>
  <textarea id="failedOut" readonly placeholder="ID gagal untuk generate semula akan muncul di sini"></textarea>
</div>
<div id="rows"></div>
<script>
const ROWS = __ROWS_JSON__;
const KEY='abc-hanzi-audio-review-v1';
let state={}; try{state=JSON.parse(localStorage.getItem(KEY)||'{}')}catch(e){state={}}
function save(){localStorage.setItem(KEY,JSON.stringify(state));renderCounts()}
function statusOf(id){return state[id]||'unreviewed'}
function esc(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
function setStatus(id,val){state[id]=val;save();render()}
function clearStatus(id){delete state[id];save();render()}
function failedIds(){return ROWS.filter(r=>statusOf(r.id)==='fail').map(r=>r.id)}
function copyFailedIds(){
 const ids=failedIds().join(',');
 document.getElementById('failedOut').value=ids?`python3 tools/generate_audio.py generate --only ${ids}`:'Tiada ID gagal';
 if(ids&&navigator.clipboard) navigator.clipboard.writeText(ids);
}
function downloadResults(){
 const payload={exported_at:new Date().toISOString(),results:state};
 const blob=new Blob([JSON.stringify(payload,null,2)],{type:'application/json'});
 const a=document.createElement('a');a.href=URL.createObjectURL(blob);a.download='review_results.json';a.click();URL.revokeObjectURL(a.href);
}
function renderCounts(){
 const pass=ROWS.filter(r=>statusOf(r.id)==='pass').length;
 const fail=ROWS.filter(r=>statusOf(r.id)==='fail').length;
 const un=ROWS.length-pass-fail;
 document.getElementById('counts').innerHTML=`<strong>${pass}</strong> lulus · <strong>${fail}</strong> gagal · <strong>${un}</strong> belum semak / ${ROWS.length}`;
 copyFailedIds();
}
function render(){
 const q=document.getElementById('q').value.trim().toLowerCase();
 const lang=document.getElementById('lang').value;
 const st=document.getElementById('state').value;
 const root=document.getElementById('rows');root.innerHTML='';
 for(const row of ROWS){
   const status=statusOf(row.id);
   if(lang&&row.bahasa!==lang)continue;
   if(st&&status!==st)continue;
   const hay=(row.id+' '+row.teks_paparan+' '+row.teks_sebutan+' '+row.pinyin).toLowerCase();
   if(q&&!hay.includes(q))continue;
   const card=document.createElement('section');card.className='card';
   const spoken=row.teks_sebutan.length>140?`<details><summary>teks_sebutan / SSML</summary><div class="spoken">${esc(row.teks_sebutan)}</div></details>`:`<div class="spoken">${esc(row.teks_sebutan)}</div>`;
   card.innerHTML=`<div class="grid"><div>
     <div class="id">${esc(row.id)} · ${esc(row.bahasa)} ${row.exists?'':'· <span class="missing">FAIL AUDIO TIADA</span>'}</div>
     <div class="display">${esc(row.teks_paparan)}</div>
     <div class="meta">${row.pinyin?('pinyin: '+esc(row.pinyin)):'&nbsp;'}</div>
     ${spoken}
     <audio controls preload="none" src="${row.audio}"></audio>
     <div class="actions">
       <button class="pass" onclick="setStatus('${row.id}','pass')">Lulus</button>
       <button class="fail" onclick="setStatus('${row.id}','fail')">Gagal</button>
       <button onclick="clearStatus('${row.id}')">Reset</button>
     </div>
     </div><div class="status ${status==='pass'?'pass':status==='fail'?'fail':''}">${status==='unreviewed'?'Belum semak':status==='pass'?'Lulus':'Gagal'}</div></div>`;
   root.appendChild(card);
 }
 renderCounts();
}
document.getElementById('q').addEventListener('input',render);
document.getElementById('lang').addEventListener('change',render);
document.getElementById('state').addEventListener('change',render);
render();
</script>
</main></body></html>
"""
    html_doc = html_doc.replace("__ROWS_JSON__", rows_json)
    REVIEW_HTML_PATH.write_text(html_doc, encoding="utf-8")


def write_wav_to_ogg(samples: list[float], out_ogg: Path) -> None:
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tf:
        wav_path = Path(tf.name)
    try:
        with wave.open(str(wav_path), "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(SAMPLE_RATE)
            frames = bytearray()
            for sample in samples:
                clamped = max(-0.98, min(0.98, sample))
                frames.extend(struct.pack("<h", int(clamped * 32767)))
            wf.writeframes(bytes(frames))
        trim_and_normalize_vorbis(wav_path, out_ogg)
    finally:
        wav_path.unlink(missing_ok=True)


def synth_note(freq: float, duration: float, volume: float = 0.5) -> list[float]:
    count = int(SAMPLE_RATE * duration)
    output = []
    for index in range(count):
        t = index / SAMPLE_RATE
        attack = min(1.0, t / 0.012)
        decay = math.exp(-t * 6.5)
        value = (
            0.70 * math.sin(2 * math.pi * freq * t)
            + 0.22 * math.sin(2 * math.pi * freq * 2 * t)
            + 0.08 * math.sin(2 * math.pi * freq * 3 * t)
        )
        output.append(value * attack * decay * volume)
    return output


def command_generate_sfx(_args: argparse.Namespace) -> int:
    require_ffmpeg()
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    pentatonic = [523.25, 587.33, 659.25, 783.99, 880.00]
    for index, freq in enumerate(pentatonic, start=1):
        write_wav_to_ogg(synth_note(freq, 0.35, 0.88), RAW_DIR / f"sfx_chime_{index}.ogg")

    total_duration = 0.95
    buffer = [0.0] * int(SAMPLE_RATE * total_duration)
    for start, freq in [(0.00, 523.25), (0.10, 659.25), (0.20, 783.99), (0.30, 1046.50)]:
        note = synth_note(freq, 0.65, 0.55)
        offset = int(start * SAMPLE_RATE)
        for pos, sample in enumerate(note):
            if offset + pos < len(buffer):
                buffer[offset + pos] += sample
    write_wav_to_ogg(buffer, RAW_DIR / "sfx_win.ogg")
    log("Generated 6 synthetic pentatonic SFX OGG files")
    return 0


def build_parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)

    sub.add_parser("list-voices", help="List real voices using voices.list for ms-MY, en-US and cmn-CN")

    samples = sub.add_parser("generate-samples", help="Generate up to 3 voice samples per language")
    samples.add_argument("--count", type=int, default=3, help="Samples per language, max 3")

    generate = sub.add_parser("generate", help="Generate speech clips from tools/audio_manifest.csv")
    generate.add_argument("--force", action="store_true", help="Regenerate even if target exists")
    generate.add_argument("--only", default="", help="Comma-separated manifest ids to regenerate")
    generate.add_argument("--failures-file", default="", help="review_results.json exported by tools/review.html")

    sub.add_parser("build-review", help="Rebuild tools/review.html from the manifest")
    sub.add_parser("validate", help="Validate that every manifest clip and SFX exists locally")
    sub.add_parser("generate-sfx", help="Regenerate synthetic chime/win sound effects")
    return parser


def main(argv: list[str] | None = None) -> int:
    args = build_parser().parse_args(argv)
    if args.command == "list-voices":
        return command_list_voices(args)
    if args.command == "generate-samples":
        return command_generate_samples(args)
    if args.command == "generate":
        return command_generate(args)
    if args.command == "build-review":
        return command_build_review(args)
    if args.command == "validate":
        return command_validate(args)
    if args.command == "generate-sfx":
        return command_generate_sfx(args)
    fail(f"Unknown command: {args.command}")
    return 2


if __name__ == "__main__":
    sys.exit(main())
