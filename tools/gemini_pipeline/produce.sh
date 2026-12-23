#!/usr/bin/env bash
# produce.sh — pengeluaran penuh audio Gemini selepas sebutan diluluskan Walter.
# Langkah: jana semua batch yang belum ada -> split+fahami bilangan -> finalize ke res/raw.
# Gagal cepat jika mana-mana batch tidak padan bilangan segmen.
set -uo pipefail
cd "$(dirname "$0")"

GREEN='\033[0;32m'; RED='\033[0;31m'; NC='\033[0m'
ok() { echo -e "${GREEN}[OK]${NC} $*"; }
err() { echo -e "${RED}[RALAT]${NC} $*"; }

BATCHES="ms_abjad en_abjad ms_words en_words zh_hanzi_1 zh_hanzi_2 ms_great en_great zh_great"

echo "== Fasa 1: jana batch yang belum wujud =="
for n in $BATCHES; do
  if [ -f "out/$n.wav" ]; then
    echo "  skip $n (sudah ada)"
  else
    echo "  jana $n ..."
    python3 gen.py job "specs/$n.json" out || { err "generasi $n gagal"; exit 1; }
    sleep 2
  fi
done
ok "semua batch wav wujud"

echo "== Fasa 2: semak padanan segmen (dry-run) =="
FAIL=0
for n in ms_abjad en_abjad ms_words en_words zh_hanzi_1 zh_hanzi_2; do
  R=$(python3 finalize_batch.py "out/$n.wav" "specs/$n.json" --dry-run 2>/dev/null | python3 -c "import json,sys; d=json.load(sys.stdin); print(d['segments_found'], '/', d['expected_items'])")
  echo "  $n: $R segmen/item"
  python3 finalize_batch.py "out/$n.wav" "specs/$n.json" --dry-run >/dev/null 2>&1 || { err "$n MISMATCH — semak manual sebelum finalize"; FAIL=1; }
done
[ "$FAIL" = 1 ] && { err "ada mismatch — baiki dahulu"; exit 1; }
ok "semua padanan tepat"

echo "== Fasa 3: finalize ke res/raw =="
for n in ms_abjad en_abjad ms_words en_words zh_hanzi_1 zh_hanzi_2; do
  python3 finalize_batch.py "out/$n.wav" "specs/$n.json" --out-review out/review_ogg >/dev/null \
    && echo "  $n -> res/raw" || { err "finalize $n gagal"; exit 1; }
done
# pujian: klip tunggal tanpa split
python3 - <<'EOF'
import sys, json
sys.path.insert(0, '.')
sys.path.insert(0, '/mnt/Data500GB/GameAndroid/tools')
from pathlib import Path
import generate_audio as ga
RAW = Path('/mnt/Data500GB/GameAndroid/app/src/main/res/raw')
for pid in ['ms_great', 'en_great', 'zh_great']:
    src = Path(f'out/{pid}.wav')
    stats = ga.trim_and_normalize_vorbis(src, RAW / f'{pid}.ogg')
    print(f'  {pid} -> res/raw ({stats["duration_seconds"]}s)')
EOF
ok "semua klip dalam res/raw"

echo "== Fasa 4: statistik akhir =="
ls /mnt/Data500GB/GameAndroid/app/src/main/res/raw/*.ogg | wc -l
echo "Siap — jalankan ujian Android dan bina halaman semakan akhir."
