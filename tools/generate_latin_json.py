#!/usr/bin/env python3
"""
Generates preschool-print Latin letter stroke definitions on a 1000x1000 grid (top-left origin).
- Every curved stroke is sampled with >= 12 points.
- Short dot strokes (i, j) are < 80 units so a single tap completes them per PRD Section 7.
- Word rules per PRD Section 6:
  - ms: starts with the letter (empty string "" if no natural kid BM word exists).
  - en: starts with the letter for all 26.
  - zh: Simplified Chinese translation + English word in parentheses.
"""
import json
import math
from pathlib import Path

OUT_DIR = Path(__file__).resolve().parent.parent / "app/src/main/assets/latin"
OUT_DIR.mkdir(parents=True, exist_ok=True)


def r(val: float) -> float:
    return round(val, 1)


def line(x1: float, y1: float, x2: float, y2: float, steps: int = 2) -> list[list[float]]:
    return [[r(x1 + (x2 - x1) * i / steps), r(y1 + (y2 - y1) * i / steps)] for i in range(steps + 1)]


def arc(cx: float, cy: float, rx: float, ry: float, start_deg: float, end_deg: float, steps: int = 16) -> list[list[float]]:
    pts = []
    for i in range(steps + 1):
        deg = start_deg + (end_deg - start_deg) * i / steps
        rad = math.radians(deg)
        pts.append([r(cx + rx * math.cos(rad)), r(cy + ry * math.sin(rad))])
    return pts


def quad(p0, p1, p2, steps: int = 14) -> list[list[float]]:
    pts = []
    for i in range(steps + 1):
        t = i / steps
        u = 1 - t
        x = u * u * p0[0] + 2 * u * t * p1[0] + t * t * p2[0]
        y = u * u * p0[1] + 2 * u * t * p1[1] + t * t * p2[1]
        pts.append([r(x), r(y)])
    return pts


def join(*segments) -> list[list[float]]:
    out = []
    for seg in segments:
        for pt in seg:
            if not out or math.hypot(pt[0] - out[-1][0], pt[1] - out[-1][1]) > 0.5:
                out.append(pt)
    return out


WORDS = {
    "a": {"ms": "ayam", "en": "apple", "zh": "苹果 (apple)", "emoji": "🍎"},
    "b": {"ms": "bola", "en": "ball", "zh": "球 (ball)", "emoji": "⚽"},
    "c": {"ms": "cawan", "en": "cat", "zh": "猫 (cat)", "emoji": "🐱"},
    "d": {"ms": "daun", "en": "duck", "zh": "鸭子 (duck)", "emoji": "🦆"},
    "e": {"ms": "epal", "en": "elephant", "zh": "大象 (elephant)", "emoji": "🐘"},
    "f": {"ms": "feri", "en": "fish", "zh": "鱼 (fish)", "emoji": "🐟"},
    "g": {"ms": "gajah", "en": "grape", "zh": "葡萄 (grape)", "emoji": "🍇"},
    "h": {"ms": "harimau", "en": "house", "zh": "房子 (house)", "emoji": "🏠"},
    "i": {"ms": "ikan", "en": "ice cream", "zh": "冰淇淋 (ice cream)", "emoji": "🍦"},
    "j": {"ms": "jagung", "en": "juice", "zh": "果汁 (juice)", "emoji": "🧃"},
    "k": {"ms": "kucing", "en": "kite", "zh": "风筝 (kite)", "emoji": "🪁"},
    "l": {"ms": "lebah", "en": "lion", "zh": "狮子 (lion)", "emoji": "🦁"},
    "m": {"ms": "monyet", "en": "moon", "zh": "月亮 (moon)", "emoji": "🌙"},
    "n": {"ms": "nanas", "en": "nest", "zh": "鸟巢 (nest)", "emoji": "🪺"},
    "o": {"ms": "oren", "en": "orange", "zh": "橙子 (orange)", "emoji": "🍊"},
    "p": {"ms": "pisang", "en": "panda", "zh": "熊猫 (panda)", "emoji": "🐼"},
    "q": {"ms": "", "en": "queen", "zh": "女王 (queen)", "emoji": "👑"},
    "r": {"ms": "roket", "en": "rabbit", "zh": "兔子 (rabbit)", "emoji": "🐰"},
    "s": {"ms": "sotong", "en": "sun", "zh": "太阳 (sun)", "emoji": "☀️"},
    "t": {"ms": "topi", "en": "tree", "zh": "树 (tree)", "emoji": "🌳"},
    "u": {"ms": "ular", "en": "umbrella", "zh": "雨伞 (umbrella)", "emoji": "☂️"},
    "v": {"ms": "van", "en": "van", "zh": "面包车 (van)", "emoji": "🚐"},
    "w": {"ms": "wau", "en": "whale", "zh": "鲸鱼 (whale)", "emoji": "🐳"},
    "x": {"ms": "", "en": "xylophone", "zh": "木琴 (xylophone)", "emoji": "🎵"},
    "y": {"ms": "yoyo", "en": "yoyo", "zh": "悠悠球 (yoyo)", "emoji": "🪀"},
    "z": {"ms": "zirafah", "en": "zebra", "zh": "斑马 (zebra)", "emoji": "🦓"},
}

# Preschool print LOWERCASE (a-z) — cap/x-height roughly 380..800, ascender 180, descender 920
LOWER = {
    "a": [
        arc(470, 590, 175, 195, 320, 40, 22),  # counter-clockwise bowl
        line(645, 395, 645, 790),
    ],
    "b": [
        line(360, 180, 360, 790),
        arc(520, 590, 165, 195, 200, 530, 20),
    ],
    "c": [
        arc(520, 590, 185, 200, 315, 45, 18),
    ],
    "d": [
        arc(470, 590, 165, 195, 320, 40, 20),
        line(635, 180, 635, 790),
    ],
    "e": [
        line(320, 580, 690, 580),
        arc(505, 590, 185, 200, 355, 45, 22),
    ],
    "f": [
        join(arc(565, 275, 95, 95, -20, -180, 12), line(470, 275, 470, 790)),
        line(340, 440, 620, 440),
    ],
    "g": [
        arc(485, 540, 165, 165, 320, 40, 20),
        join(line(650, 375, 650, 770), arc(490, 770, 160, 145, 0, 155, 14)),
    ],
    "h": [
        line(360, 180, 360, 790),
        join(arc(510, 520, 150, 130, 190, 360, 14), line(660, 520, 660, 790)),
    ],
    "i": [
        line(500, 390, 500, 790),
        line(500, 235, 500, 255),  # short dot stroke (< 80)
    ],
    "j": [
        join(line(560, 390, 560, 770), arc(440, 770, 120, 130, 0, 155, 14)),
        line(560, 235, 560, 255),  # short dot stroke (< 80)
    ],
    "k": [
        line(370, 180, 370, 790),
        line(640, 400, 380, 600),
        line(460, 540, 660, 790),
    ],
    "l": [
        line(500, 180, 500, 790),
    ],
    "m": [
        line(240, 390, 240, 790),
        join(arc(370, 510, 130, 120, 185, 360, 14), line(500, 510, 500, 790)),
        join(arc(630, 510, 130, 120, 185, 360, 14), line(760, 510, 760, 790)),
    ],
    "n": [
        line(350, 390, 350, 790),
        join(arc(505, 520, 155, 130, 185, 360, 14), line(660, 520, 660, 790)),
    ],
    "o": [
        arc(500, 590, 195, 200, -90, -450, 24),
    ],
    "p": [
        line(360, 390, 360, 910),
        arc(520, 570, 165, 175, 200, 525, 20),
    ],
    "q": [
        arc(475, 565, 165, 175, 320, 40, 20),
        line(640, 390, 640, 910),
    ],
    "r": [
        line(390, 390, 390, 790),
        arc(525, 515, 135, 125, 190, 330, 14),
    ],
    "s": [
        join(
            arc(510, 485, 155, 100, -25, -265, 14),
            arc(510, 685, 160, 105, -90, 155, 14),
        )
    ],
    "t": [
        line(500, 180, 500, 790),
        line(350, 400, 650, 400),
    ],
    "u": [
        join(line(340, 390, 340, 640), arc(495, 640, 155, 150, 180, 0, 16), line(650, 640, 650, 390)),
        line(650, 390, 650, 790),
    ],
    "v": [
        line(310, 390, 500, 790),
        line(500, 790, 690, 390),
    ],
    "w": [
        line(210, 390, 345, 790),
        line(345, 790, 500, 490),
        line(500, 490, 655, 790),
        line(655, 790, 790, 390),
    ],
    "x": [
        line(330, 390, 670, 790),
        line(670, 390, 330, 790),
    ],
    "y": [
        line(330, 390, 500, 710),
        join(line(670, 390, 455, 860), quad((455, 860), (410, 920), (340, 900), 12)),
    ],
    "z": [
        line(320, 400, 680, 400),
        line(680, 400, 320, 790),
        line(320, 790, 680, 790),
    ],
}

# Preschool print UPPERCASE (A-Z) — cap height 180..800
UPPER = {
    "A": [
        line(500, 180, 260, 800),
        line(500, 180, 740, 800),
        line(350, 580, 650, 580),
    ],
    "B": [
        line(320, 180, 320, 800),
        join(line(320, 180, 520, 180), arc(520, 335, 165, 155, -90, 90, 14), line(520, 490, 320, 490)),
        join(line(320, 490, 540, 490), arc(540, 645, 180, 155, -90, 90, 14), line(540, 800, 320, 800)),
    ],
    "C": [
        arc(535, 490, 250, 310, 320, 40, 20),
    ],
    "D": [
        line(310, 180, 310, 800),
        join(line(310, 180, 480, 180), arc(480, 490, 255, 310, -90, 90, 18), line(480, 800, 310, 800)),
    ],
    "E": [
        line(310, 180, 310, 800),
        line(310, 180, 690, 180),
        line(310, 490, 620, 490),
        line(310, 800, 690, 800),
    ],
    "F": [
        line(320, 180, 320, 800),
        line(320, 180, 700, 180),
        line(320, 490, 620, 490),
    ],
    "G": [
        arc(520, 490, 255, 310, 325, 15, 22),
        line(540, 520, 770, 520),
    ],
    "H": [
        line(300, 180, 300, 800),
        line(700, 180, 700, 800),
        line(300, 490, 700, 490),
    ],
    "I": [
        line(500, 180, 500, 800),
        line(350, 180, 650, 180),
        line(350, 800, 650, 800),
    ],
    "J": [
        join(line(620, 180, 620, 635), arc(465, 635, 155, 165, 0, 170, 16)),
        line(430, 180, 760, 180),
    ],
    "K": [
        line(320, 180, 320, 800),
        line(690, 180, 330, 510),
        line(435, 435, 700, 800),
    ],
    "L": [
        line(320, 180, 320, 800),
        line(320, 800, 700, 800),
    ],
    "M": [
        line(230, 800, 230, 180),
        line(230, 180, 500, 590),
        line(500, 590, 770, 180),
        line(770, 180, 770, 800),
    ],
    "N": [
        line(280, 800, 280, 180),
        line(280, 180, 720, 800),
        line(720, 800, 720, 180),
    ],
    "O": [
        arc(500, 490, 255, 310, -90, -450, 24),
    ],
    "P": [
        line(320, 180, 320, 800),
        join(line(320, 180, 535, 180), arc(535, 345, 180, 165, -90, 90, 16), line(535, 510, 320, 510)),
    ],
    "Q": [
        arc(500, 480, 250, 300, -90, -450, 24),
        line(540, 620, 750, 820),
    ],
    "R": [
        line(320, 180, 320, 800),
        join(line(320, 180, 530, 180), arc(530, 340, 175, 160, -90, 90, 16), line(530, 500, 320, 500)),
        line(485, 500, 710, 800),
    ],
    "S": [
        join(
            arc(510, 330, 200, 150, -25, -265, 15),
            arc(500, 640, 215, 160, -90, 160, 15),
        )
    ],
    "T": [
        line(240, 180, 760, 180),
        line(500, 180, 500, 800),
    ],
    "U": [
        join(line(290, 180, 290, 575), arc(500, 575, 210, 225, 180, 0, 18), line(710, 575, 710, 180)),
    ],
    "V": [
        line(260, 180, 500, 800),
        line(500, 800, 740, 180),
    ],
    "W": [
        line(170, 180, 330, 800),
        line(330, 800, 500, 360),
        line(500, 360, 670, 800),
        line(670, 800, 830, 180),
    ],
    "X": [
        line(270, 180, 730, 800),
        line(730, 180, 270, 800),
    ],
    "Y": [
        line(270, 180, 500, 495),
        line(730, 180, 500, 495),
        line(500, 495, 500, 800),
    ],
    "Z": [
        line(270, 180, 730, 180),
        line(730, 180, 270, 800),
        line(270, 800, 730, 800),
    ],
}


def build_pack(strokes_map: dict, is_upper: bool) -> list[dict]:
    items = []
    for ch in "abcdefghijklmnopqrstuvwxyz":
        key = ch.upper() if is_upper else ch
        w = WORDS[ch]
        items.append({
            "char": key,
            "strokes": strokes_map[key],
            "word": {
                "ms": w["ms"],
                "en": w["en"],
                "zh": w["zh"],
            },
            "emoji": w["emoji"],
        })
    return items


def main():
    lower_data = build_pack(LOWER, False)
    upper_data = build_pack(UPPER, True)
    (OUT_DIR / "lower.json").write_text(json.dumps(lower_data, ensure_ascii=False, indent=2), encoding="utf-8")
    (OUT_DIR / "upper.json").write_text(json.dumps(upper_data, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Wrote {len(lower_data)} lower + {len(upper_data)} upper letters to {OUT_DIR}")


if __name__ == "__main__":
    main()
