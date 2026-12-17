import os
from PIL import Image, ImageDraw

OUT_DIR = r"E:\cursorProject\mc-cn-incremental\src\shell\resources\assets\cninc\textures\gui"
os.makedirs(OUT_DIR, exist_ok=True)


def chamfer_rect(draw, x0, y0, x1, y1, r, fill, outline=None):
    """Draw a crisp pixel-art chamfered (rounded-corner) rectangle."""
    pts = [
        (x0 + r, y0), (x1 - r, y0),
        (x1, y0 + r), (x1, y1 - r),
        (x1 - r, y1), (x0 + r, y1),
        (x0, y1 - r), (x0, y0 + r),
    ]
    draw.polygon(pts, fill=fill, outline=outline)


def draw_rivet(draw, cx, cy):
    """Draw a shiny 3x3 brass rivet."""
    draw.rectangle([cx - 1, cy - 1, cx + 1, cy + 1], fill=(120, 78, 22, 255))
    draw.point((cx - 1, cy - 1), fill=(255, 232, 138, 255))
    draw.point((cx, cy), fill=(224, 174, 58, 255))


def draw_ornate_panel(w, h, title_bar_h=30):
    """Create a rich, warm-obsidian & antique-gold RPG pixel-art panel with chamfered corners."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Outer dark outline (chamfered r=5)
    chamfer_rect(d, 0, 0, w - 1, h - 1, 5, fill=(28, 20, 14, 255))
    # Antique gold outer bevel frame
    chamfer_rect(d, 1, 1, w - 2, h - 2, 4, fill=(198, 146, 48, 255))
    # Top-left bright gold specular highlight
    d.line([(5, 1), (w - 6, 1)], fill=(255, 228, 125, 255))
    d.line([(1, 5), (1, h - 6)], fill=(238, 194, 82, 255))
    # Bottom-right deep bronze shadow
    d.line([(5, h - 2), (w - 6, h - 2)], fill=(124, 82, 22, 255))
    d.line([(w - 2, 5), (w - 2, h - 6)], fill=(140, 94, 26, 255))

    # Inner dark-mahogany / slate body
    chamfer_rect(d, 4, 4, w - 5, h - 5, 3, fill=(32, 28, 36, 248))
    # Subtle inner recessed groove
    chamfer_rect(d, 5, 5, w - 6, h - 6, 2, fill=(40, 35, 46, 248), outline=(22, 18, 26, 255))

    # Subtle vertical stone-grain shading
    for y in range(6, h - 6):
        t = (y - 6) / max(1, (h - 12))
        r = int(42 - 12 * t)
        g = int(36 - 10 * t)
        b = int(48 - 10 * t)
        d.line([(7, y), (w - 8, y)], fill=(r, g, b, 246))

    # Ornate header ribbon
    chamfer_rect(d, 7, 7, w - 8, 7 + title_bar_h - 4, 2, fill=(58, 44, 34, 255), outline=(146, 102, 34, 255))
    d.line([(9, 8), (w - 10, 8)], fill=(92, 70, 48, 255))
    # Gold divider below header with center diamond gem
    dy = 7 + title_bar_h - 1
    d.line([(12, dy), (w - 13, dy)], fill=(176, 128, 42, 255))
    d.line([(12, dy + 1), (w - 13, dy + 1)], fill=(24, 18, 16, 255))
    mx = w // 2
    d.polygon([(mx, dy - 2), (mx + 4, dy), (mx, dy + 2), (mx - 4, dy)], fill=(255, 220, 96, 255), outline=(110, 72, 18, 255))

    # Corner gold rivets
    draw_rivet(d, 7, 7)
    draw_rivet(d, w - 8, 7)
    draw_rivet(d, 7, h - 8)
    draw_rivet(d, w - 8, h - 8)

    return img


def draw_card(w, h, mode="normal"):
    """Rounded pixel-art upgrade card with recessed left icon medallion."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    if mode == "afford":
        border = (228, 178, 56, 255)
        hi = (255, 232, 130, 255)
        bg_top = (60, 50, 42, 255)
        bg_bot = (42, 35, 34, 255)
    elif mode == "hover":
        border = (158, 132, 92, 255)
        hi = (205, 176, 124, 255)
        bg_top = (56, 50, 64, 255)
        bg_bot = (40, 35, 48, 255)
    else:
        border = (96, 82, 74, 255)
        hi = (128, 110, 98, 255)
        bg_top = (44, 39, 50, 255)
        bg_bot = (32, 28, 38, 255)

    chamfer_rect(d, 0, 0, w - 1, h - 1, 3, fill=(20, 16, 22, 255))
    chamfer_rect(d, 1, 1, w - 2, h - 2, 2, fill=border)
    d.line([(3, 1), (w - 4, 1)], fill=hi)

    for y in range(2, h - 2):
        t = (y - 2) / max(1, (h - 4))
        c = tuple(int(bg_top[i] + (bg_bot[i] - bg_top[i]) * t) for i in range(4))
        d.line([(2, y), (w - 3, y)], fill=c)

    # Recessed icon medallion on left (26x26 at x=6, y=7)
    mx0, my0, mx1, my1 = 6, 7, 31, 32
    chamfer_rect(d, mx0, my0, mx1, my1, 2, fill=(24, 20, 28, 255), outline=(140, 106, 48, 255) if mode == "afford" else (74, 64, 72, 255))
    d.line([(mx0 + 2, my0 + 1), (mx1 - 2, my0 + 1)], fill=(16, 12, 20, 255))

    return img


def draw_button(w, h, style="gold"):
    """3D beveled RPG pixel button."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    palettes = {
        "gold":       ((26, 18, 10, 255), (218, 154, 28, 255), (255, 226, 112, 255), (144, 92, 14, 255)),
        "gold_hover": ((26, 18, 10, 255), (242, 180, 44, 255), (255, 244, 168, 255), (168, 112, 18, 255)),
        "locked":     ((20, 18, 24, 255), (56, 52, 64, 255),   (84, 78, 96, 255),    (36, 32, 44, 255)),
        "max":        ((16, 28, 22, 255), (42, 118, 78, 255),  (86, 186, 128, 255),  (24, 72, 48, 255)),
        "red":        ((34, 12, 14, 255), (168, 46, 52, 255),  (228, 94, 98, 255),   (104, 24, 28, 255)),
        "red_hover":  ((34, 12, 14, 255), (198, 58, 64, 255),  (248, 122, 126, 255), (124, 30, 34, 255)),
    }
    out_c, mid_c, hi_c, sh_c = palettes[style]

    chamfer_rect(d, 0, 0, w - 1, h - 1, 3, fill=out_c)
    chamfer_rect(d, 1, 1, w - 2, h - 2, 2, fill=mid_c)
    # Top bright bevel
    d.line([(3, 1), (w - 4, 1)], fill=hi_c)
    d.line([(2, 2), (w - 3, 2)], fill=hi_c)
    # Bottom shadow bevel
    d.line([(3, h - 2), (w - 4, h - 2)], fill=sh_c)
    d.line([(2, h - 3), (w - 3, h - 3)], fill=sh_c)
    return img


def draw_hud_pill(w=156, h=38):
    """Sleek golden-trimmed pixel-art banner pill for top HUD with coin medallion."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    chamfer_rect(d, 0, 0, w - 1, h - 1, 5, fill=(24, 18, 14, 245))
    chamfer_rect(d, 1, 1, w - 2, h - 2, 4, fill=(196, 146, 46, 248))
    d.line([(5, 1), (w - 6, 1)], fill=(255, 228, 122, 255))
    d.line([(5, h - 2), (w - 6, h - 2)], fill=(122, 82, 20, 255))
    chamfer_rect(d, 3, 3, w - 4, h - 4, 3, fill=(34, 28, 38, 242))

    # Left shiny pixel coin icon (14x14 centered at x=16, y=19)
    cx, cy = 17, h // 2
    d.ellipse([cx - 7, cy - 7, cx + 7, cy + 7], fill=(142, 92, 16, 255))
    d.ellipse([cx - 6, cy - 6, cx + 6, cy + 6], fill=(246, 194, 48, 255))
    d.ellipse([cx - 4, cy - 4, cx + 4, cy + 4], fill=(255, 228, 108, 255))
    d.rectangle([cx - 1, cy - 3, cx + 1, cy + 3], fill=(192, 132, 24, 255))
    d.point((cx - 3, cy - 3), fill=(255, 252, 220, 255))

    return img


def draw_icons_strip():
    """6 crisp 16x16 pixel-art icons side-by-side (96x16): Power, Speed, AoE, Crit/Gold, Magnet, Reach."""
    img = Image.new("RGBA", (96, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # 0: Power - Golden Fiery Gauntlet Fist (x=0..15)
    d.rectangle([4, 5, 12, 12], fill=(224, 156, 36, 255), outline=(64, 36, 10, 255))
    d.rectangle([5, 4, 11, 7], fill=(255, 212, 78, 255))
    d.rectangle([3, 8, 5, 11], fill=(240, 178, 50, 255))
    d.rectangle([5, 12, 11, 14], fill=(164, 96, 22, 255))
    # Flame aura sparks above fist
    d.rectangle([5, 2, 7, 3], fill=(255, 108, 32, 255))
    d.rectangle([8, 1, 10, 3], fill=(255, 186, 48, 255))
    d.point((12, 3), fill=(255, 108, 32, 255))

    # 1: Speed - Twin Cyan Lightning Bolt & Fist (x=16..31)
    ox = 16
    d.polygon([(ox + 9, 1), (ox + 4, 8), (ox + 8, 8), (ox + 6, 14), (ox + 12, 7), (ox + 8, 7)],
              fill=(96, 232, 255, 255), outline=(22, 76, 112, 255))
    d.line([(ox + 8, 3), (ox + 6, 7)], fill=(224, 252, 255, 255))
    d.line([(ox + 2, 5), (ox + 4, 5)], fill=(140, 240, 255, 255))
    d.line([(ox + 12, 11), (ox + 14, 11)], fill=(140, 240, 255, 255))

    # 2: AoE - Shockwave War Hammer (x=32..47)
    ox = 32
    # Handle
    d.line([(ox + 4, 13), (ox + 10, 7)], fill=(148, 96, 46, 255), width=2)
    # Heavy metallic hammer head
    d.polygon([(ox + 6, 3), (ox + 13, 3), (ox + 14, 7), (ox + 9, 9), (ox + 5, 6)],
              fill=(186, 198, 222, 255), outline=(44, 52, 72, 255))
    d.line([(ox + 7, 4), (ox + 12, 4)], fill=(238, 244, 255, 255))
    # Shockwave arcs
    d.point((ox + 2, 10), fill=(255, 206, 72, 255))
    d.point((ox + 3, 14), fill=(255, 206, 72, 255))
    d.point((ox + 13, 11), fill=(255, 206, 72, 255))
    d.point((ox + 14, 13), fill=(255, 160, 44, 255))

    # 3: Crit & Gold - Radiant Star Coin (x=48..63)
    ox = 48
    d.ellipse([ox + 2, 2, ox + 13, 13], fill=(156, 98, 16, 255))
    d.ellipse([ox + 3, 3, ox + 12, 12], fill=(250, 196, 46, 255))
    d.ellipse([ox + 5, 5, ox + 10, 10], fill=(255, 232, 116, 255))
    # 4-point sparkle star in corner
    d.line([(ox + 12, 1), (ox + 12, 5)], fill=(255, 252, 210, 255))
    d.line([(ox + 10, 3), (ox + 14, 3)], fill=(255, 252, 210, 255))

    # 4: Magnet - Red & Blue U-Magnet (x=64..79)
    ox = 64
    # U-body red
    d.rectangle([ox + 3, 3, ox + 6, 11], fill=(224, 54, 58, 255), outline=(72, 16, 20, 255))
    d.rectangle([ox + 10, 3, ox + 13, 11], fill=(58, 132, 236, 255), outline=(18, 42, 86, 255))
    d.rectangle([ox + 4, 10, ox + 12, 13], fill=(184, 68, 152, 255))
    # Silver tips
    d.rectangle([ox + 3, 2, ox + 6, 4], fill=(226, 232, 242, 255))
    d.rectangle([ox + 10, 2, ox + 13, 4], fill=(226, 232, 242, 255))
    # Magnetic field spark
    d.point((ox + 8, 2), fill=(255, 236, 112, 255))
    d.point((ox + 8, 5), fill=(120, 234, 255, 255))

    # 5: Attack Reach - Extended Emerald-Gold Crosshair Arrow (x=80..95)
    ox = 80
    d.ellipse([ox + 3, 3, ox + 12, 12], outline=(94, 240, 212, 255))
    d.line([(ox + 7, 1), (ox + 7, 4)], fill=(255, 224, 96, 255))
    d.line([(ox + 8, 1), (ox + 8, 4)], fill=(255, 224, 96, 255))
    d.line([(ox + 7, 11), (ox + 7, 14)], fill=(255, 224, 96, 255))
    d.line([(ox + 8, 11), (ox + 8, 14)], fill=(255, 224, 96, 255))
    d.line([(ox + 1, 7), (ox + 4, 7)], fill=(255, 224, 96, 255))
    d.line([(ox + 1, 8), (ox + 4, 8)], fill=(255, 224, 96, 255))
    d.line([(ox + 11, 7), (ox + 14, 7)], fill=(255, 224, 96, 255))
    d.line([(ox + 11, 8), (ox + 14, 8)], fill=(255, 224, 96, 255))
    d.rectangle([ox + 7, 7, ox + 8, 8], fill=(255, 96, 96, 255))

    return img


def main():
    draw_ornate_panel(320, 308, 30).save(os.path.join(OUT_DIR, "upgrade_panel.png"))
    draw_ornate_panel(320, 250, 28).save(os.path.join(OUT_DIR, "config_panel.png"))
    draw_card(294, 40, "normal").save(os.path.join(OUT_DIR, "card_normal.png"))
    draw_card(294, 40, "hover").save(os.path.join(OUT_DIR, "card_hover.png"))
    draw_card(294, 40, "afford").save(os.path.join(OUT_DIR, "card_afford.png"))
    draw_button(78, 24, "gold").save(os.path.join(OUT_DIR, "btn_gold.png"))
    draw_button(78, 24, "gold_hover").save(os.path.join(OUT_DIR, "btn_gold_hover.png"))
    draw_button(78, 24, "locked").save(os.path.join(OUT_DIR, "btn_locked.png"))
    draw_button(78, 24, "max").save(os.path.join(OUT_DIR, "btn_max.png"))
    draw_button(88, 22, "red").save(os.path.join(OUT_DIR, "btn_red.png"))
    draw_button(88, 22, "red_hover").save(os.path.join(OUT_DIR, "btn_red_hover.png"))
    draw_hud_pill(156, 38).save(os.path.join(OUT_DIR, "hud_pill.png"))
    draw_icons_strip().save(os.path.join(OUT_DIR, "icons.png"))
    print("Generated all pixel-art GUI sprites in:", OUT_DIR)


if __name__ == "__main__":
    main()
