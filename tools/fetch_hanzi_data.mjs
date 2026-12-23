#!/usr/bin/env node
/**
 * Fetches ONLY the 32 PRD Section 6 Hanzi JSON files from pinned hanzi-writer-data@2.0.1
 * (Arphic Public License, sourced from Make Me a Hanzi) and writes:
 * - app/src/main/assets/hanzi/uXXXX.json
 * - app/src/main/assets/hanzi/index.json
 * - LICENSES/ARPHIC-PUBLIC-LICENSE.txt
 * - app/src/main/assets/licenses/arphic_public_license.txt
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, "..");
const HANZI_DIR = path.join(ROOT, "app/src/main/assets/hanzi");
const LIC_ROOT = path.join(ROOT, "LICENSES");
const LIC_ASSET = path.join(ROOT, "app/src/main/assets/licenses");
const VERSION = "2.0.1";
const CDN_BASE = `https://cdn.jsdelivr.net/npm/hanzi-writer-data@${VERSION}`;

// Exact 32 characters defined in PRD Section 6 (using Unicode code points).
const HANZI_ITEMS = [
  // Numbers (10)
  { cp: 0x4e00, pinyin: "yī", theme: "numbers", ms: "satu", en: "one", zh: "一 (1)", emoji: "1️⃣" },
  { cp: 0x4e8c, pinyin: "èr", theme: "numbers", ms: "dua", en: "two", zh: "二 (2)", emoji: "2️⃣" },
  { cp: 0x4e09, pinyin: "sān", theme: "numbers", ms: "tiga", en: "three", zh: "三 (3)", emoji: "3️⃣" },
  { cp: 0x56db, pinyin: "sì", theme: "numbers", ms: "empat", en: "four", zh: "四 (4)", emoji: "4️⃣" },
  { cp: 0x4e94, pinyin: "wǔ", theme: "numbers", ms: "lima", en: "five", zh: "五 (5)", emoji: "5️⃣" },
  { cp: 0x516d, pinyin: "liù", theme: "numbers", ms: "enam", en: "six", zh: "六 (6)", emoji: "6️⃣" },
  { cp: 0x4e03, pinyin: "qī", theme: "numbers", ms: "tujuh", en: "seven", zh: "七 (7)", emoji: "7️⃣" },
  { cp: 0x516b, pinyin: "bā", theme: "numbers", ms: "lapan", en: "eight", zh: "八 (8)", emoji: "8️⃣" },
  { cp: 0x4e5d, pinyin: "jiǔ", theme: "numbers", ms: "sembilan", en: "nine", zh: "九 (9)", emoji: "9️⃣" },
  { cp: 0x5341, pinyin: "shí", theme: "numbers", ms: "sepuluh", en: "ten", zh: "十 (10)", emoji: "🔟" },
  // Body (5)
  { cp: 0x4eba, pinyin: "rén", theme: "body", ms: "orang", en: "person", zh: "人 (person)", emoji: "🧍" },
  { cp: 0x53e3, pinyin: "kǒu", theme: "body", ms: "mulut", en: "mouth", zh: "口 (mouth)", emoji: "👄" },
  { cp: 0x624b, pinyin: "shǒu", theme: "body", ms: "tangan", en: "hand", zh: "手 (hand)", emoji: "✋" },
  { cp: 0x76ee, pinyin: "mù", theme: "body", ms: "mata", en: "eye", zh: "目 (eye)", emoji: "👁️" },
  { cp: 0x8033, pinyin: "ěr", theme: "body", ms: "telinga", en: "ear", zh: "耳 (ear)", emoji: "👂" },
  // Direction & size (4)
  { cp: 0x5927, pinyin: "dà", theme: "size", ms: "besar", en: "big", zh: "大 (big)", emoji: "🦣" },
  { cp: 0x5c0f, pinyin: "xiǎo", theme: "size", ms: "kecil", en: "small", zh: "小 (small)", emoji: "🐜" },
  { cp: 0x4e0a, pinyin: "shàng", theme: "size", ms: "atas", en: "up", zh: "上 (up)", emoji: "⬆️" },
  { cp: 0x4e0b, pinyin: "xià", theme: "size", ms: "bawah", en: "down", zh: "下 (down)", emoji: "⬇️" },
  // Nature (7)
  { cp: 0x65e5, pinyin: "rì", theme: "nature", ms: "matahari", en: "sun", zh: "日 (sun)", emoji: "☀️" },
  { cp: 0x6708, pinyin: "yuè", theme: "nature", ms: "bulan", en: "moon", zh: "月 (moon)", emoji: "🌙" },
  { cp: 0x5c71, pinyin: "shān", theme: "nature", ms: "gunung", en: "mountain", zh: "山 (mountain)", emoji: "⛰️" },
  { cp: 0x6c34, pinyin: "shuǐ", theme: "nature", ms: "air", en: "water", zh: "水 (water)", emoji: "💧" },
  { cp: 0x706b, pinyin: "huǒ", theme: "nature", ms: "api", en: "fire", zh: "火 (fire)", emoji: "🔥" },
  { cp: 0x6728, pinyin: "mù", theme: "nature", ms: "kayu", en: "wood", zh: "木 (wood)", emoji: "🌳" },
  { cp: 0x571f, pinyin: "tǔ", theme: "nature", ms: "tanah", en: "earth", zh: "土 (earth)", emoji: "🌱" },
  // Family (2)
  { cp: 0x7238, pinyin: "bà", theme: "family", ms: "ayah", en: "dad", zh: "爸 (dad)", emoji: "👨" },
  { cp: 0x5988, pinyin: "mā", theme: "family", ms: "ibu", en: "mum", zh: "妈 (mum)", emoji: "👩" },
  // Animals (4)
  { cp: 0x725b, pinyin: "niú", theme: "animals", ms: "lembu", en: "cow", zh: "牛 (cow)", emoji: "🐮" },
  { cp: 0x7f8a, pinyin: "yáng", theme: "animals", ms: "kambing", en: "goat", zh: "羊 (goat)", emoji: "🐐" },
  { cp: 0x9a6c, pinyin: "mǎ", theme: "animals", ms: "kuda", en: "horse", zh: "马 (horse)", emoji: "🐴" },
  { cp: 0x9c7c, pinyin: "yú", theme: "animals", ms: "ikan", en: "fish", zh: "鱼 (fish)", emoji: "🐟" },
];

fs.mkdirSync(HANZI_DIR, { recursive: true });
fs.mkdirSync(LIC_ROOT, { recursive: true });
fs.mkdirSync(LIC_ASSET, { recursive: true });

async function fetchText(url) {
  const res = await fetch(url);
  if (!res.ok) throw new Error(`HTTP ${res.status} for ${url}`);
  return await res.text();
}

async function main() {
  const index = [];
  for (const item of HANZI_ITEMS) {
    const hex = item.cp.toString(16).padStart(4, "0");
    const id = `u${hex}`;
    const glyph = String.fromCodePoint(item.cp);
    const url = `${CDN_BASE}/${encodeURIComponent(glyph)}.json`;
    const rawText = await fetchText(url);
    const parsed = JSON.parse(rawText);
    if (!Array.isArray(parsed.strokes) || !Array.isArray(parsed.medians) || parsed.strokes.length === 0) {
      throw new Error(`Invalid stroke data for ${id} (${glyph})`);
    }
    if (parsed.strokes.length !== parsed.medians.length) {
      throw new Error(`Stroke/median mismatch for ${id}: ${parsed.strokes.length} vs ${parsed.medians.length}`);
    }
    const slim = { strokes: parsed.strokes, medians: parsed.medians };
    fs.writeFileSync(path.join(HANZI_DIR, `${id}.json`), JSON.stringify(slim), "utf8");
    index.push({
      id,
      glyph,
      pinyin: item.pinyin,
      theme: item.theme,
      word: { ms: item.ms, en: item.en, zh: item.zh },
      emoji: item.emoji,
    });
    console.log(`OK ${id} (${parsed.strokes.length} strokes)`);
  }

  fs.writeFileSync(path.join(HANZI_DIR, "index.json"), JSON.stringify(index, null, 2), "utf8");

  // Fetch official Arphic Public License text from makemeaHanzi/hanzi-writer-data repo
  const licenseCandidates = [
    `https://cdn.jsdelivr.net/npm/hanzi-writer-data@${VERSION}/ARPHICPL.TXT`,
    `https://raw.githubusercontent.com/chanind/hanzi-writer-data/master/ARPHICPL.TXT`,
    `https://raw.githubusercontent.com/skishore/makemeahanzi/master/ARPHICPL.TXT`,
  ];
  let licenseText = null;
  for (const url of licenseCandidates) {
    try {
      const txt = await fetchText(url);
      if (txt.length > 200) {
        licenseText = txt;
        console.log(`Fetched license from ${url} (${txt.length} bytes)`);
        break;
      }
    } catch (_) {
      // Try next official source
    }
  }
  if (!licenseText) {
    throw new Error("Could not fetch Arphic Public License text");
  }
  fs.writeFileSync(path.join(LIC_ROOT, "ARPHIC-PUBLIC-LICENSE.txt"), licenseText, "utf8");
  fs.writeFileSync(path.join(LIC_ASSET, "arphic_public_license.txt"), licenseText, "utf8");
  console.log(`DONE: ${index.length} Hanzi items + Arphic license saved.`);
}

main().catch((err) => {
  console.error("ERROR:", err);
  process.exit(1);
});
