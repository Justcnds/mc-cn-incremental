import os
from PIL import Image

OUT_ICON = r"E:\cursorProject\mc-cn-incremental\src\shell\resources\assets\cninc\icon.png"
os.makedirs(os.path.dirname(OUT_ICON), exist_ok=True)


def build_icon():
    # Crisp 16x16 pixel art upscaled 4x with NEAREST -> 64x64 RGBA
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()

    # Darkroom obsidian badge with vibrant gold border
    for y in range(16):
        for x in range(16):
            if x == 0 or x == 15 or y == 0 or y == 15:
                px[x, y] = (255, 206, 64, 255)
            elif x == 1 or x == 14 or y == 1 or y == 14:
                px[x, y] = (34, 40, 56, 255)
            else:
                px[x, y] = (18, 22, 32, 255)

    # Squashed bouncy "jelly" grass block in center (x=4..11, y=5..10)
    for y in range(5, 11):
        for x in range(4, 12):
            if y <= 6:
                c = (104, 214, 82) if (x + y) % 2 == 0 else (82, 186, 62)
            elif y == 7 and x in (4, 6, 9, 11):
                c = (78, 174, 58)
            else:
                c = (150, 102, 64) if (x * 3 + y) % 3 != 0 else (122, 80, 50)
            if x == 11:
                c = (int(c[0] * 0.78), int(c[1] * 0.78), int(c[2] * 0.78))
            px[x, y] = (*c, 255)

    # Dual Steve fists punching from bottom-left and bottom-right (y=11..13)
    for y in range(11, 14):
        for x in (2, 3, 4, 11, 12, 13):
            c = (232, 182, 142) if y <= 12 else (60, 158, 184)
            if x in (4, 11):
                c = (int(c[0] * 0.88), int(c[1] * 0.88), int(c[2] * 0.88))
            px[x, y] = (*c, 255)

    # Golden coin / "+$$" sparks popping above the jelly block!
    sparks = [
        (7, 2, (255, 232, 86)), (8, 2, (255, 210, 52)),
        (7, 3, (255, 210, 52)), (8, 3, (238, 172, 36)),
        (3, 3, (255, 240, 130)), (12, 3, (255, 240, 130)),
        (2, 6, (104, 236, 255)), (13, 6, (104, 236, 255)),
    ]
    for x, y, c in sparks:
        px[x, y] = (*c, 255)

    out = img.resize((64, 64), Image.NEAREST)
    out.save(OUT_ICON, "PNG")
    print(f"[IncAssets] Saved 64x64 NEAREST icon: {OUT_ICON}")


if __name__ == "__main__":
    build_icon()
