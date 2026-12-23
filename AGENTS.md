# AGENTS.md — ABC & Hanzi Tracing Studio

Projek Android pendidikan kanak-kanak (**`my.abchanzi.studio`**) untuk belajar menyurih huruf Rumi (`a–z`, `A–Z`) dan 32 aksara Cina (Hanzi Simplified) secara 100% luar talian.

## Protokol Sambung Kerja (AI Handoff)
Sebelum membuat sebarang perubahan, **WAJIB** baca tiga fail ini mengikut urutan:
1. `docs/PRD.md` — spesifikasi lengkap v2.0 (skop MVP, peraturan enjin surihan, kriteria A1–A12, tugasan T0–T9).
2. `docs/STATUS.md` — status terkini setiap tugasan (`T0–T9`) dan kriteria penerimaan (`A1–A12`).
3. `docs/DECISIONS.md` — keputusan teknikal, versi pustaka dikunci, dan pelan sandaran yang telah diambil.

## Peraturan Ringkas
- **Persekitaran binaan (wajib)**: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk ANDROID_HOME=/home/walt/.local/android`
- **Urutan kerja**: Ikut `T0 → T9` tanpa melangkau. Kemas kini `docs/STATUS.md` selepas setiap tugasan.
- **Dilarang**: `TODO`, fungsi kosong, butang mati, ujian yang dimatikan, atau menambah `android.permission.INTERNET`.
- **Enjin surihan (`app/src/main/java/my/abchanzi/studio/tracing/`)**: Kotlin tulen sahaja (sifar import `android.*`).
- **Teks UI**: Semua rentetan UI mesti melalui `res/values/`, `res/values-ms/`, dan `res/values-zh-rCN/` (sifar teks *hardcoded*).
- **Komunikasi dengan pemilik (Walter)**: Bahasa Melayu santai + istilah teknikal English, ringkas, elakkan aksara Cina dalam mesej sembang.
- **Keselamatan**: Jangan commit keystore, kata laluan, atau fail `keystore.properties`.
