# ABC & Hanzi Tracing Studio (`my.abchanzi.studio`)

Aplikasi Android pendidikan luar talian (**100% offline, sifar iklan, sifar kebenaran `INTERNET`**) untuk kanak-kanak berumur **4–6 tahun** belajar menyurih dan mendengar huruf **Rumi (`a–z`, `A–Z`)** serta **32 aksara Cina (Hanzi Simplified)**.

## Ciri-Ciri Utama (MVP v2.0)
- **3 Bahasa Antara Muka**: Bahasa Melayu (`ms`), English (`en`), dan 中文 Simplified (`zh-CN`) dengan pilihan bahasa pada pelancaran pertama dan kekal disimpan.
- **84 Item Latihan**: 26 huruf kecil (`a–z`), 26 huruf besar (`A–Z`), dan 32 aksara Hanzi teras (Nombor, Badan, Arah & Saiz, Alam, Keluarga, Haiwan).
- **Enjin Surihan Kotlin Tulen (`tracing/`)**: grid `1000×1000`, sampel semula ~30 unit, semakan urutan & arah strok, 3 tahap kesukaran (`Mudah 120`, `Biasa 90`, `Sukar 60`), toleransi strok pendek (`i`/`j`), dan demo automatik lembut selepas 2 kesilapan.
- **Game Feel 60fps**: demo strok komet bercahaya, titik mula bernombor berdenyut, zarah bintang, konfeti ganjaran, getaran haptik lembut, dan nada pentatonik sintetik.
- **Audio Luar Talian**: 93 klip OGG terbina (`res/raw/`) — 6 SFX pentatonik + 87 suara neural (`ms`, `en`, `zh-CN`) dengan *fallback* automatik kepada Android `TextToSpeech`.
- **Pintu Ibu Bapa & Tetapan**: tahan 3 saat + soalan tambah → Bahasa, Bunyi, Kesukaran, Set Semula Kemajuan, Lesen, dan Pratonton Strok (`debug` sahaja).

## Arahan Binaan & Ujian
Gunakan persekitaran SDK & JDK rasmi:
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
export ANDROID_HOME=/home/walt/.local/android

# Ujian unit (A2–A6, A8–A10)
./gradlew testDebugUnitTest

# Semakan Lint + Ujian + APK Debug
./gradlew lintDebug testDebugUnitTest assembleDebug

# Binaan AAB Release (A12)
./gradlew bundleRelease
```

### Penjanaan Semula Aset
- `python3 tools/generate_latin_json.py` — menjana `assets/latin/lower.json` & `upper.json` (grid `1000×1000`).
- `node tools/fetch_hanzi_data.mjs` — memuat turun tepat 32 aksara Hanzi daripada `hanzi-writer-data@2.0.1` + lesen Arphic.
- `python3 tools/generate_audio.py` — menjana 6 SFX pentatonik + suara neural OGG ke `res/raw/`.

### Tandatangan Release (Tanpa Commit Keystore)
Simpan fail keystore di luar repositori ini dan **jangan commit** `*.jks`, `*.keystore`, atau `keystore.properties`. Konfigurasikan `signingConfigs` secara tempatan atau melalui Google Play App Signing sebelum muat naik AAB ke Play Console.

## Dokumentasi & Sambung Kerja (AI Handoff)
- [`AGENTS.md`](AGENTS.md) — panduan pantas untuk ejen AI.
- [`docs/PRD.md`](docs/PRD.md) — spesifikasi lengkap v2.0.
- [`docs/STATUS.md`](docs/STATUS.md) — status terkini `T0–T9` dan matriks penerimaan `A1–A12`.
- [`docs/DECISIONS.md`](docs/DECISIONS.md) — log keputusan teknikal dan versi dikunci.

## Lesen & Atribusi
Data strok aksara Cina (Hanzi) berasal daripada **`hanzi-writer-data@2.0.1`** (*Make Me a Hanzi*) di bawah **Arphic Public License** — lihat [`LICENSES/ARPHIC-PUBLIC-LICENSE.txt`](LICENSES/ARPHIC-PUBLIC-LICENSE.txt) atau skrin **Lesen** dalam aplikasi.
