#!/usr/bin/env python3
"""딱풀 스토어 그림 생성 — 쌓기나무 디자인(#70). 맥의 기본 한글 글꼴과 Pillow를 쓴다.

입력: docs/store/screenshots/{phone,tablet}/*.png (에뮬레이터 원본)
산출: marketing/ss1~5.png(폰 1080x1920) · tab1~3.png(태블릿 2160x1215) · feature-1024x500.png
한 장 넘길 때마다 나무가 하나씩 늘어난다. 그림자·그라데이션·이모지는 쓰지 않는다(docs/DESIGN.md).
실행: python3 docs/store/marketing/gen_store_assets.py
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent
STORE = OUT.parent
sys.path.insert(0, str(STORE.parents[1] / "tools/branding"))
from blocks import CYCLE, HALF_WIDTH, NAVY, draw_blocks, draw_logo  # noqa: E402

FONT = "/System/Library/Fonts/AppleSDGothicNeo.ttc"
BOLD, MEDIUM = 6, 2
INK, BODY, FRAME, WHITE, PALE = "#17191D", "#545A66", "#17191D", "#FFFFFF", "#C9D8F7"
BLUE_SOFT, YELLOW_SOFT, GREEN_SOFT, RED_SOFT = "#E8F0FE", "#FBF2D6", "#E3F6EE", "#FBEAE6"

PROBLEM = ("5분 생각하는\n사고력 문제", "계산 드릴이 아니라\n연습장 펴고 푸는 문제")
NEXT = ("실력 따라\n다음 문제 자동 추천", "단계별 풀이로 이해까지")
REPORT = ("부모를 위한\n성장 리포트", "다음 한 걸음까지 알려 줘요")
AREAS = ("네 영역\n강점과 약점 한눈에", "어디를 더 보면 좋을지 보여요")
TRUST = "믿고 맡기는 학습"
FACTS = ("완전 무료", "광고 없음", "인터넷 없이 학습", "아동 데이터 수집 0")

PHONE = [
    ("02-solve-figure.png", PROBLEM, BLUE_SOFT),
    ("03-result-explanation.png", NEXT, GREEN_SOFT),
    ("04-report-level.png", REPORT, YELLOW_SOFT),
    ("05-report-areas.png", AREAS, RED_SOFT),
]
TABLET = [("02-solve.png", PROBLEM, BLUE_SOFT), ("03-report.png", REPORT, YELLOW_SOFT)]


# 원본에서 시스템 표시줄을 뺀 영역(left, top, right, bottom)
PHONE_CROP = (0, 54, 900, 1600)
TABLET_CROP = (0, 48, 2560, 1478)


def font(size, index=BOLD):
    return ImageFont.truetype(FONT, size, index=index)


def text(img, xy, value, size, color, index=BOLD, leading=1.32):
    """줄바꿈이 든 글을 쓰고 끝난 높이를 돌려준다."""
    d, (x, y) = ImageDraw.Draw(img), xy
    for line in value.split("\n"):
        d.text((x, y), line, font=font(size, index), fill=color)
        y += round(size * leading)
    return y


def tower(img, cx, bottom, count, s):
    draw_blocks(img, [(cx, bottom - s - i * s, CYCLE[i % len(CYCLE)]) for i in range(count)], s)


def framed(img, shot, x, y, width, radius, border):
    """화면 원본을 얇은 테두리에 넣는다. 아래로 넘치는 부분은 잘린다."""
    height = round(width * shot.height / shot.width)
    big = Image.new("L", (width * 2, height * 2), 0)
    ImageDraw.Draw(big).rounded_rectangle([0, 0, width * 2 - 1, height * 2 - 1], radius * 2, fill=255)
    outer = [x - border, y - border, x + width + border - 1, y + height + border - 1]
    ImageDraw.Draw(img).rounded_rectangle(outer, radius + border, fill=FRAME)
    img.paste(shot.resize((width, height), Image.LANCZOS), (x, y), big.resize((width, height), Image.LANCZOS))


def phone_panel(index, name, words, color):
    img = Image.new("RGB", (1080, 1920), color)
    y = text(img, (84, 104), words[0], 88, INK)
    text(img, (86, y + 20), words[1], 42, BODY, MEDIUM)
    tower(img, 930, 448, index, 58)
    shot = Image.open(STORE / "screenshots/phone" / name).convert("RGB").crop(PHONE_CROP)
    framed(img, shot, 120, 520, 840, 56, 12)
    img.save(OUT / f"ss{index}.png")


def phone_trust(index):
    img = Image.new("RGB", (1080, 1920), NAVY)
    draw_logo(img, 540, 560, 170)
    d = ImageDraw.Draw(img)
    d.text((540, 960), TRUST, font=font(92), fill=WHITE, anchor="ma")
    for row, fact in enumerate(FACTS):
        cy = 1200 + row * 124
        draw_blocks(img, [(300, cy, CYCLE[row + 1])], 30)
        d.text((364, cy), fact, font=font(58, MEDIUM), fill=WHITE, anchor="lm")
    img.save(OUT / f"ss{index}.png")


def tablet_panel(index, name, words, color):
    img = Image.new("RGB", (2160, 1215), color)
    tower(img, 172, 430, index, 62)
    y = text(img, (110, 500), words[0], 92, INK)
    text(img, (112, y + 24), words[1], 46, BODY, MEDIUM)
    shot = Image.open(STORE / "screenshots/tablet" / name).convert("RGB").crop(TABLET_CROP)
    framed(img, shot, 800, 170, 1480, 40, 12)
    img.save(OUT / f"tab{index}.png")


def tablet_trust(index):
    img = Image.new("RGB", (2160, 1215), NAVY)
    draw_logo(img, 560, 640, 190)
    text(img, (1060, 300), TRUST, 104, WHITE)
    for row, fact in enumerate(FACTS):
        cy = 560 + row * 122
        draw_blocks(img, [(1094, cy, CYCLE[row + 1])], 32)
        ImageDraw.Draw(img).text((1160, cy), fact, font=font(62, MEDIUM), fill=WHITE, anchor="lm")
    img.save(OUT / f"tab{index}.png")


def feature():
    img = Image.new("RGB", (1024, 500), NAVY)
    text(img, (80, 104), "딱풀", 136, WHITE)
    text(img, (86, 278), "초등 사고력 수학", 50, WHITE, MEDIUM)
    text(img, (86, 352), "딱 맞는 문제로 생각의 힘을", 34, PALE, MEDIUM)
    s = 54
    blocks = []
    for column, height in enumerate((1, 2, 3, 5)):
        x = 640 + column * 2 * HALF_WIDTH * s
        blocks += [(x, 420 - s - level * s, CYCLE[level]) for level in range(height)]
    draw_blocks(img, blocks, s)
    img.save(STORE / "feature-1024x500.png")


def main():
    for index, panel in enumerate(PHONE, 1):
        phone_panel(index, *panel)
    phone_trust(len(PHONE) + 1)
    for index, panel in enumerate(TABLET, 1):
        tablet_panel(index, *panel)
    tablet_trust(len(TABLET) + 1)
    feature()


if __name__ == "__main__":
    main()
