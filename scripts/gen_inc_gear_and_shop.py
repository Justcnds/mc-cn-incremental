import json
import os
from PIL import Image, ImageDraw

RES_ROOT = r"E:\cursorProject\mc-cn-incremental\src\shell\resources\assets\cninc"
ITEM_TEX_DIR = os.path.join(RES_ROOT, "textures", "item")
GUI_TEX_DIR = os.path.join(RES_ROOT, "textures", "gui")
ITEM_MODEL_DIR = os.path.join(RES_ROOT, "models", "item")

os.makedirs(ITEM_TEX_DIR, exist_ok=True)
os.makedirs(GUI_TEX_DIR, exist_ok=True)
os.makedirs(ITEM_MODEL_DIR, exist_ok=True)

TIERS = {
    "leather":   ((86, 46, 22, 255),  (166, 100, 52, 255), (212, 146, 88, 255), (120, 68, 32, 255)),
    "iron":      ((64, 68, 76, 255),  (196, 202, 212, 255),(242, 246, 252, 255),(132, 138, 150, 255)),
    "gold":      ((116, 72, 12, 255), (242, 188, 42, 255), (255, 238, 134, 255),(184, 124, 18, 255)),
    "diamond":   ((18, 92, 108, 255), (66, 226, 222, 255), (176, 255, 252, 255),(34, 156, 168, 255)),
    "netherite": ((26, 22, 28, 255),  (78, 70, 82, 255),   (134, 118, 136, 255),(48, 42, 52, 255)),
}


def draw_gauntlet(tier_name, palette):
    """Draw a crisp 16x16 pixel-art RPG boxing gauntlet."""
    out_c, mid_c, hi_c, sh_c = palette
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Boxing fist silhouette
    d.rectangle([3, 3, 12, 10], fill=mid_c, outline=out_c)
    # Knuckle ridge highlight
    d.line([(4, 4), (11, 4)], fill=hi_c)
    d.point((5, 3), fill=hi_c)
    d.point((8, 3), fill=hi_c)
    d.point((10, 3), fill=hi_c)
    # Thumb tucked on left
    d.rectangle([2, 6, 4, 10], fill=mid_c, outline=out_c)
    d.point((3, 7), fill=hi_c)
    # Wrist cuff
    d.rectangle([4, 10, 11, 13], fill=sh_c, outline=out_c)
    # Gold/ember trim on netherite & diamond
    if tier_name == "netherite":
        d.line([(5, 11), (10, 11)], fill=(242, 178, 44, 255))
        d.point((6, 6), fill=(255, 112, 48, 255))
        d.point((9, 6), fill=(255, 112, 48, 255))
    elif tier_name == "diamond":
        d.line([(5, 11), (10, 11)], fill=(210, 255, 255, 255))
    else:
        d.line([(5, 11), (10, 11)], fill=hi_c)

    img.save(os.path.join(ITEM_TEX_DIR, f"{tier_name}_gauntlet.png"))


def draw_pickaxe(tier_name, palette):
    """Draw a crisp 16x16 pixel-art incremental pickaxe."""
    out_c, mid_c, hi_c, sh_c = palette
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Diagonal wooden/reinforced handle (bottom-left to top-right)
    for i in range(9):
        x = 2 + i
        y = 13 - i
        d.point((x, y), fill=(122, 78, 36, 255))
        d.point((x + 1, y), fill=(86, 52, 22, 255))
    d.point((2, 13), fill=(62, 36, 14, 255))

    # Pickaxe head arc (top-left to bottom-right around (10, 5))
    head_pts = [
        (4, 2), (5, 2), (6, 2), (7, 2), (8, 2), (9, 3), (10, 3), (11, 4),
        (12, 5), (12, 6), (13, 7), (13, 8), (13, 9), (13, 10), (13, 11)
    ]
    for (x, y) in head_pts:
        d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=out_c)
    for (x, y) in head_pts:
        d.point((x, y), fill=mid_c)
    # Specular edge
    for (x, y) in [(5, 2), (6, 2), (7, 2), (9, 3), (11, 4), (12, 6), (13, 8)]:
        d.point((x, y), fill=hi_c)
    # Inner shadow
    for (x, y) in [(6, 3), (8, 3), (10, 4), (11, 5), (12, 7), (12, 9)]:
        d.point((x, y), fill=sh_c)

    if tier_name == "netherite":
        d.point((10, 4), fill=(255, 198, 56, 255))
        d.point((11, 5), fill=(255, 112, 48, 255))

    img.save(os.path.join(ITEM_TEX_DIR, f"{tier_name}_pickaxe.png"))


def draw_portable_merchant():
    """Draw a cute 16x16 pixel-art Portable Merchant ('随身增量商贩' golden-crowned villager medallion)."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Golden halo / bag backing
    d.ellipse([1, 1, 14, 14], fill=(46, 36, 52, 255), outline=(228, 174, 44, 255))
    # Villager head
    d.rectangle([5, 5, 10, 11], fill=(198, 142, 108, 255), outline=(92, 56, 38, 255))
    # Golden crown on top of head!
    d.rectangle([5, 3, 10, 5], fill=(250, 202, 48, 255))
    d.point((5, 2), fill=(255, 240, 140, 255))
    d.point((7, 2), fill=(255, 240, 140, 255))
    d.point((10, 2), fill=(255, 240, 140, 255))
    # Eyes & iconic villager nose
    d.point((6, 7), fill=(36, 98, 52, 255))
    d.point((9, 7), fill=(36, 98, 52, 255))
    d.rectangle([7, 8, 8, 10], fill=(176, 116, 86, 255))
    # Emerald robe collar
    d.rectangle([4, 11, 11, 13], fill=(38, 152, 86, 255))
    d.rectangle([7, 11, 8, 13], fill=(246, 196, 48, 255))

    img.save(os.path.join(ITEM_TEX_DIR, "portable_merchant.png"))


def draw_shop_panel(w=320, h=296):
    """Ornate emerald-and-gold RPG shop panel for the Merchant UI."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    def chamfer(x0, y0, x1, y1, r, fill, outline=None):
        pts = [
            (x0 + r, y0), (x1 - r, y0), (x1, y0 + r), (x1, y1 - r),
            (x1 - r, y1), (x0 + r, y1), (x0, y1 - r), (x0, y0 + r)
        ]
        d.polygon(pts, fill=fill, outline=outline)

    chamfer(0, 0, w - 1, h - 1, 5, fill=(20, 24, 22, 255))
    chamfer(1, 1, w - 2, h - 2, 4, fill=(198, 150, 48, 255))
    d.line([(5, 1), (w - 6, 1)], fill=(255, 232, 132, 255))
    d.line([(5, h - 2), (w - 6, h - 2)], fill=(118, 80, 20, 255))

    chamfer(4, 4, w - 5, h - 5, 3, fill=(24, 34, 34, 248))
    for y in range(6, h - 6):
        t = (y - 6) / max(1, (h - 12))
        d.line([(6, y), (w - 7, y)], fill=(int(30 - 8 * t), int(44 - 12 * t), int(42 - 10 * t), 246))

    # Emerald-gold header ribbon
    chamfer(7, 7, w - 8, 34, 2, fill=(32, 66, 54, 255), outline=(176, 132, 42, 255))
    d.line([(9, 8), (w - 10, 8)], fill=(66, 128, 98, 255))

    # Center emerald gem divider
    dy = 37
    d.line([(12, dy), (w - 13, dy)], fill=(186, 140, 44, 255))
    mx = w // 2
    d.polygon([(mx, dy - 3), (mx + 4, dy), (mx, dy + 3), (mx - 4, dy)], fill=(86, 238, 146, 255), outline=(22, 84, 48, 255))

    img.save(os.path.join(GUI_TEX_DIR, "shop_panel.png"))


def write_item_model(item_name):
    data = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"cninc:item/{item_name}"}
    }
    with open(os.path.join(ITEM_MODEL_DIR, f"{item_name}.json"), "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


def main():
    all_items = ["portable_merchant"]
    for tier, pal in TIERS.items():
        draw_gauntlet(tier, pal)
        draw_pickaxe(tier, pal)
        all_items.append(f"{tier}_gauntlet")
        all_items.append(f"{tier}_pickaxe")
    draw_portable_merchant()
    draw_shop_panel()
    for name in all_items:
        write_item_model(name)
    print(f"Generated {len(all_items)} pixel-art items, models, and shop_panel.png!")


if __name__ == "__main__":
    main()
