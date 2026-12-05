#!/usr/bin/env python3
"""Generate the README banner for KMP WinGet Package Manager."""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "static" / "kmp-winget-git-banner.png"
LOGO = ROOT / "composeApp" / "src" / "commonMain" / "composeResources" / "drawable" / "kmp_winget.png"
FONT_BOLD = ROOT / "composeApp" / "src" / "commonMain" / "composeResources" / "font" / "Lato-Bold.ttf"
FONT_REGULAR = ROOT / "composeApp" / "src" / "commonMain" / "composeResources" / "font" / "Lato-Regular.ttf"

W, H = 1500, 500
BG_TOP = (5, 7, 16)
BG_BOTTOM = (15, 12, 32)
VIOLET = (124, 92, 255)
CYAN = (34, 211, 238)
TEXT = (248, 250, 252)
MUTED = (148, 163, 184)
SOFT = (196, 181, 253)
GREEN = (52, 211, 153)
AMBER = (251, 191, 36)
BLUE = (96, 165, 250)


def font(path: Path, size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(path), size)


def vertical_gradient(size: tuple[int, int], top: tuple[int, int, int], bottom: tuple[int, int, int]) -> Image.Image:
    image = Image.new("RGB", size)
    draw = ImageDraw.Draw(image)
    for y in range(size[1]):
        t = y / max(1, size[1] - 1)
        color = tuple(round(top[i] + (bottom[i] - top[i]) * t) for i in range(3))
        draw.line((0, y, size[0], y), fill=color)
    return image.convert("RGBA")


def glow(size: tuple[int, int], points: list[tuple[int, int, int, tuple[int, int, int, int]]]) -> Image.Image:
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    for x, y, radius, color in points:
        draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=color)
    return layer.filter(ImageFilter.GaussianBlur(120))


def rounded(draw: ImageDraw.ImageDraw, box, radius, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def text(draw, xy, value, fnt, fill, anchor=None):
    draw.text(xy, value, font=fnt, fill=fill, anchor=anchor)


def main() -> None:
    canvas = vertical_gradient((W, H), BG_TOP, BG_BOTTOM)
    canvas = Image.alpha_composite(
        canvas,
        glow(
            (W, H),
            [
                (250, 80, 240, (91, 77, 255, 105)),
                (1320, 80, 260, (34, 211, 238, 55)),
                (980, 430, 260, (124, 92, 255, 55)),
            ],
        ),
    )

    # Subtle dot grid.
    grid = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gdraw = ImageDraw.Draw(grid)
    for x in range(0, W, 28):
        for y in range(0, H, 28):
            gdraw.ellipse((x, y, x + 1.4, y + 1.4), fill=(255, 255, 255, 13))
    canvas = Image.alpha_composite(canvas, grid)

    draw = ImageDraw.Draw(canvas)

    # Logo tile.
    rounded(draw, (78, 94, 158, 174), 18, (22, 20, 44, 235), (124, 92, 255, 110), 1)
    if LOGO.exists():
        logo = Image.open(LOGO).convert("RGBA")
        logo.thumbnail((52, 52), Image.Resampling.LANCZOS)
        canvas.alpha_composite(logo, (92, 108))
        draw = ImageDraw.Draw(canvas)

    title_bold = font(FONT_BOLD, 54)
    title_medium = font(FONT_BOLD, 38)
    subtitle = font(FONT_REGULAR, 18)
    chip_font = font(FONT_BOLD, 12)
    tiny = font(FONT_REGULAR, 13)

    text(draw, (182, 88), "WinGet", title_bold, SOFT)
    text(draw, (182, 148), "Package Manager", title_medium, TEXT)
    text(
        draw,
        (182, 212),
        "Windows package, driver & cleanup control center",
        subtitle,
        MUTED,
    )

    # Feature chips.
    chips = [
        ("Package Engine", VIOLET),
        ("Batch Updates", CYAN),
        ("Cleanup", GREEN),
        ("In-App Updates", AMBER),
    ]
    x = 182
    y = 252
    for label, color in chips:
        width = int(draw.textlength(label, font=chip_font)) + 34
        rounded(draw, (x, y, x + width, y + 30), 15, (20, 18, 40, 220), (45, 41, 78, 230), 1)
        draw.ellipse((x + 11, y + 12, x + 18, y + 19), fill=color)
        text(draw, (x + 24, y + 8), label, chip_font, (226, 232, 240))
        x += width + 9

    text(
        draw,
        (182, 315),
        "Windows 10 / 11   ·   Kotlin Multiplatform   ·   Compose Desktop",
        tiny,
        (100, 116, 139),
    )

    # Right-side glass panel.
    panel = (760, 54, 1430, 446)
    rounded(draw, panel, 26, (15, 14, 28, 236), (53, 48, 92, 210), 1)
    rounded(draw, (782, 76, 1408, 424), 20, (20, 19, 36, 150), (38, 34, 66, 160), 1)

    text(draw, (806, 92), "Package Operations", font(FONT_BOLD, 17), TEXT)
    rounded(draw, (1290, 90, 1382, 116), 13, (10, 42, 64, 220), (56, 189, 248, 90), 1)
    draw.ellipse((1302, 100, 1309, 107), fill=BLUE)
    text(draw, (1316, 96), "180 APPS", font(FONT_BOLD, 10), BLUE)

    # Updates card.
    rounded(draw, (806, 132, 1086, 240), 14, (24, 22, 43, 235), (45, 41, 78, 220), 1)
    text(draw, (824, 148), "UPDATES AVAILABLE", font(FONT_BOLD, 10), SOFT)
    text(draw, (824, 170), "40", font(FONT_BOLD, 32), TEXT)
    text(draw, (866, 184), "ready to install", font(FONT_REGULAR, 12), MUTED)
    rounded(draw, (824, 218, 1068, 224), 3, (40, 36, 68, 255))
    rounded(draw, (824, 218, 906, 224), 3, VIOLET)
    text(draw, (824, 228), "WinGet + local packages", font(FONT_REGULAR, 10), (100, 116, 139))

    # Cleanup card.
    rounded(draw, (1100, 132, 1382, 240), 14, (24, 22, 43, 235), (45, 41, 78, 220), 1)
    text(draw, (1118, 148), "CLEANUP", font(FONT_BOLD, 10), GREEN)
    text(draw, (1118, 170), "453", font(FONT_BOLD, 32), TEXT)
    text(draw, (1196, 184), "safe to remove", font(FONT_REGULAR, 12), MUTED)
    rounded(draw, (1118, 214, 1176, 232), 9, (10, 50, 40, 230), (52, 211, 153, 70), 1)
    text(draw, (1126, 217), "Safe 453", font(FONT_BOLD, 9), GREEN)
    rounded(draw, (1184, 214, 1244, 232), 9, (60, 44, 12, 230), (251, 191, 36, 70), 1)
    text(draw, (1192, 217), "Review 338", font(FONT_BOLD, 9), AMBER)

    # Package rows.
    rows = [
        ("Adobe Creative Cloud", "v6.11.0  ·  WinGet", "Update", VIOLET),
        ("Windows Terminal", "1.22.1  ·  WinGet", "Update", CYAN),
        ("7-Zip 24.09", "Update ready  ·  26.06", "Update", GREEN),
    ]
    row_y = 258
    for name, meta, action, accent in rows:
        rounded(draw, (806, row_y, 1382, row_y + 46), 11, (23, 21, 40, 230), (42, 38, 70, 190), 1)
        rounded(draw, (818, row_y + 9, 846, row_y + 37), 8, (accent[0] // 4, accent[1] // 4, accent[2] // 4, 255), (accent[0], accent[1], accent[2], 90), 1)
        text(draw, (834, row_y + 19), name[:1], font(FONT_BOLD, 11), accent)
        text(draw, (858, row_y + 9), name, font(FONT_BOLD, 13), TEXT)
        text(draw, (858, row_y + 26), meta, font(FONT_REGULAR, 10), (100, 116, 139))
        button_w = int(draw.textlength(action, font=font(FONT_BOLD, 10))) + 26
        rounded(draw, (1370 - button_w, row_y + 12, 1370, row_y + 34), 8, (30, 27, 54, 240), (accent[0], accent[1], accent[2], 90), 1)
        text(draw, (1370 - button_w + 13, row_y + 17), action, font(FONT_BOLD, 10), accent)
        row_y += 55

    # Footer accent line.
    rounded(draw, (78, 430, 690, 434), 2, (124, 92, 255, 120))
    text(draw, (78, 444), "Clean architecture · MVI · Native Windows integration", font(FONT_REGULAR, 11), (71, 85, 105))

    OUT.parent.mkdir(parents=True, exist_ok=True)
    canvas.convert("RGB").save(OUT, "PNG", optimize=True)
    print(OUT)


if __name__ == "__main__":
    main()
