#!/usr/bin/env python3
"""딱풀 아이콘 생성 — 쌓기나무 세 개(#70). Pillow만 있으면 된다.

산출:
  1) drawable/ic_launcher_{foreground,background,monochrome}.xml — 적응형 아이콘(벡터)
  2) mipmap-*/ic_launcher{,_round}.webp — 옛 기기용
  3) docs/store/icon-512.png — 플레이스토어
실행: python3 tools/branding/render_icon.py
"""
from pathlib import Path

from PIL import Image, ImageDraw

from blocks import NAVY, draw_logo, faces, logo

REPO = Path(__file__).resolve().parents[2]
RES = REPO / "app/src/main/res"
STORE = REPO / "docs/store"

CANVAS = 108  # 적응형 아이콘 한 변(dp)
EDGE = 15.5  # 나무 모서리 — 바깥 지름이 안전 영역(66dp) 안에 든다
CENTER_Y = 55.5  # 삼각형 모양이라 눈으로 보는 가운데가 조금 아래다
MONO_GAP = 1.5  # 한 색 아이콘에서 면을 가르는 틈
SUPERSAMPLE = 4
VISIBLE = 72  # 화면에 보이는 가운데 영역(dp)
DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!-- {comment} tools/branding/render_icon.py가 만든다. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{c}dp"
    android:height="{c}dp"
    android:viewportWidth="{c}"
    android:viewportHeight="{c}">
"""
PATH = """    <path
        android:fillColor="{color}"
        android:pathData="{data}" />
"""


def path(points):
    return "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in points) + " Z"


def vector(comment, paths):
    body = "".join(PATH.format(color=color, data=data) for color, data in paths)
    return HEADER.format(comment=comment, c=CANVAS) + body + "</vector>\n"


def shrink(points, gap):
    """면을 안쪽으로 줄여 면 사이에 틈을 낸다."""
    mx = sum(p[0] for p in points) / len(points)
    my = sum(p[1] for p in points) / len(points)
    k = 1 - gap / EDGE
    return [(mx + (x - mx) * k, my + (y - my) * k) for x, y in points]


def write_vectors():
    color, mono = [], []
    for x, y, tone in logo(CANVAS / 2, CENTER_Y, EDGE):
        for face, fill in zip(faces(x, y, EDGE), tone):
            color.append((fill, path(face)))
            mono.append(("#1A1A1A", path(shrink(face, MONO_GAP))))
    background = [(NAVY, f"M0,0h{CANVAS}v{CANVAS}h-{CANVAS}z")]
    out = RES / "drawable"
    (out / "ic_launcher_foreground.xml").write_text(vector("런처 아이콘 — 쌓기나무 셋.", color))
    (out / "ic_launcher_monochrome.xml").write_text(vector("한 색 아이콘(테마 아이콘·알림).", mono))
    (out / "ic_launcher_background.xml").write_text(vector("런처 아이콘 바탕.", background))


def render(size):
    unit = size * SUPERSAMPLE / VISIBLE
    off = (CANVAS - VISIBLE) / 2
    img = Image.new("RGB", (size * SUPERSAMPLE,) * 2, NAVY)
    draw_logo(img, (CANVAS / 2 - off) * unit, (CENTER_Y - off) * unit, EDGE * unit)
    return img.resize((size, size), Image.LANCZOS)


def masked(img, radius_ratio):
    big = img.width * SUPERSAMPLE
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, big - 1, big - 1], big * radius_ratio, fill=255)
    out = img.convert("RGBA")
    out.putalpha(mask.resize(img.size, Image.LANCZOS))
    return out


def main():
    write_vectors()
    for density, size in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        masked(render(size), 0.2).save(folder / "ic_launcher.webp", "WEBP", lossless=True)
        masked(render(size), 0.5).save(folder / "ic_launcher_round.webp", "WEBP", lossless=True)
    render(512).save(STORE / "icon-512.png")


if __name__ == "__main__":
    main()
