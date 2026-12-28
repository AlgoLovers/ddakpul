"""쌓기나무 그리기 — 아이콘과 스토어 그림이 함께 쓴다.

색은 앱의 core/designsystem/theme/Color.kt(WoodTone)와 같은 값이다. 앱 색을 바꾸면 여기도 바꾼다.
"""
from PIL import Image, ImageDraw

BLUE = ("#A8CBFF", "#5590F0", "#2F62C9")
RED = ("#FFBDAE", "#F58069", "#D25A45")
YELLOW = ("#FFE6A3", "#FAC94B", "#DFA422")
GREEN = ("#ABE5CC", "#55BF97", "#319572")
PLAIN = ("#F7E0B8", "#E0B87C", "#C59755")
CYCLE = (BLUE, RED, YELLOW, GREEN, PLAIN)

NAVY = "#1A3C85"
HALF_WIDTH = 0.8660254
SMOOTH = 4


def faces(cx, cy, s):
    """등각 투영 나무 한 개의 윗면·왼면·오른면 꼭짓점. (cx, cy)는 세 면이 만나는 점, s는 모서리 길이."""
    w = HALF_WIDTH * s
    top, right, low_right = (cx, cy - s), (cx + w, cy - s / 2), (cx + w, cy + s / 2)
    bottom, low_left, left = (cx, cy + s), (cx - w, cy + s / 2), (cx - w, cy - s / 2)
    c = (cx, cy)
    return (top, right, c, left), (left, c, bottom, low_left), (c, right, low_right, bottom)


def draw_blocks(img, blocks, s):
    """나무 여러 개를 차례로 그린다. 그 자리만 크게 그려 줄여서 가장자리가 매끄럽다. blocks = [(x, y, 색)]"""
    xs, ys = [b[0] for b in blocks], [b[1] for b in blocks]
    x0, y0 = int(min(xs) - s) - 2, int(min(ys) - s) - 2
    x1, y1 = int(max(xs) + s) + 3, int(max(ys) + s) + 3
    size = (x1 - x0, y1 - y0)
    part = img.crop((x0, y0, x1, y1)).resize((size[0] * SMOOTH, size[1] * SMOOTH), Image.NEAREST)
    d = ImageDraw.Draw(part)
    for x, y, tone in blocks:
        for face, color in zip(faces((x - x0) * SMOOTH, (y - y0) * SMOOTH, s * SMOOTH), tone):
            d.polygon(face, fill=color)
    img.paste(part.resize(size, Image.LANCZOS), (x0, y0))


def logo(cx, cy, s):
    """딱풀 표지 — 보이는 나무 셋, 그 뒤에 숨은 나무 하나. [(x, y, 색)]"""
    return [
        (cx, cy - s, YELLOW),
        (cx - HALF_WIDTH * s, cy + s / 2, BLUE),
        (cx + HALF_WIDTH * s, cy + s / 2, RED),
    ]


def draw_logo(img, cx, cy, s):
    draw_blocks(img, logo(cx, cy, s), s)
