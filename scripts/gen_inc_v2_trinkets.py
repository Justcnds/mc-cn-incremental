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

TIER_COLORS = [
    ((58, 72, 92, 255),  (124, 178, 224, 255), (206, 236, 255, 255)),  # Tier 1: Rare Sky/Iron
    ((96, 42, 118, 255), (188, 92, 238, 255),  (242, 194, 255, 255)),  # Tier 2: Epic Amethyst
    ((124, 62, 12, 255), (250, 186, 40, 255),  (255, 244, 168, 255)),  # Tier 3: Legendary Gold
]


def draw_chain_core(tier_idx):
    out_c, mid_c, hi_c = TIER_COLORS[tier_idx]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Linked chain rings + glowing center core
    d.rectangle([2, 6, 6, 10], outline=out_c, fill=mid_c)
    d.rectangle([9, 6, 13, 10], outline=out_c, fill=mid_c)
    d.polygon([(8, 2), (13, 8), (8, 14), (3, 8)], fill=mid_c, outline=out_c)
    d.polygon([(8, 4), (11, 8), (8, 12), (5, 8)], fill=hi_c)
    d.rectangle([7, 7, 8, 8], fill=(255, 255, 255, 255))
    img.save(os.path.join(ITEM_TEX_DIR, f"chain_core_{tier_idx + 1}.png"))


def draw_greed_emblem(tier_idx):
    out_c, mid_c, hi_c = TIER_COLORS[tier_idx]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Ornate hexagonal coin crest with crown
    d.ellipse([2, 4, 13, 14], fill=(120, 74, 12, 255))
    d.ellipse([3, 5, 12, 13], fill=(246, 194, 46, 255))
    d.ellipse([5, 7, 10, 11], fill=mid_c, outline=out_c)
    # Little crown on top
    d.polygon([(4, 4), (5, 1), (8, 3), (11, 1), (12, 4)], fill=hi_c, outline=out_c)
    d.point((7, 8), fill=(255, 255, 230, 255))
    img.save(os.path.join(ITEM_TEX_DIR, f"greed_emblem_{tier_idx + 1}.png"))


def draw_crit_ring(tier_idx):
    out_c, mid_c, hi_c = TIER_COLORS[tier_idx]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Golden/silver ring band
    d.ellipse([3, 5, 12, 14], outline=(112, 76, 18, 255), width=2)
    d.ellipse([4, 6, 11, 13], outline=(242, 198, 66, 255), width=1)
    # Crimson / glowing crit gem mounted on top
    gem_col = [(228, 68, 78, 255), (255, 52, 92, 255), (255, 96, 36, 255)][tier_idx]
    d.polygon([(8, 1), (11, 4), (8, 7), (5, 4)], fill=gem_col, outline=out_c)
    d.point((7, 3), fill=hi_c)
    d.point((8, 3), fill=(255, 255, 255, 255))
    img.save(os.path.join(ITEM_TEX_DIR, f"crit_ring_{tier_idx + 1}.png"))


def draw_reach_charm(tier_idx):
    out_c, mid_c, hi_c = TIER_COLORS[tier_idx]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Floating eye/talisman orb with outward target arrows
    d.ellipse([4, 4, 11, 11], fill=mid_c, outline=out_c)
    d.ellipse([6, 6, 9, 9], fill=hi_c)
    d.line([(8, 1), (8, 3)], fill=hi_c)
    d.line([(8, 12), (8, 14)], fill=hi_c)
    d.line([(1, 8), (3, 8)], fill=hi_c)
    d.line([(12, 8), (14, 8)], fill=hi_c)
    d.point((7, 7), fill=(255, 255, 255, 255))
    img.save(os.path.join(ITEM_TEX_DIR, f"reach_charm_{tier_idx + 1}.png"))


def draw_golem_horn(tier_idx):
    out_c, mid_c, hi_c = TIER_COLORS[tier_idx]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Curved Iron Golem war horn with metallic trim
    d.polygon([(3, 12), (6, 9), (10, 6), (13, 3), (14, 7), (10, 11), (5, 14)], fill=mid_c, outline=out_c)
    d.line([(5, 11), (11, 5)], fill=hi_c)
    # Horn bell highlight
    d.rectangle([11, 3, 14, 6], fill=hi_c, outline=out_c)
    d.point((3, 13), fill=(255, 232, 128, 255))
    img.save(os.path.join(ITEM_TEX_DIR, f"golem_horn_{tier_idx + 1}.png"))


def draw_hotbar_5():
    """Sleek 5-slot ornate golden-oak Trinket Hotbar (114x26) + selection glow (22x22)."""
    w, h = 114, 26
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    pts = [(3, 0), (w - 4, 0), (w - 1, 3), (w - 1, h - 4), (w - 4, h - 1), (3, h - 1), (0, h - 4), (0, 3)]
    d.polygon(pts, fill=(24, 18, 14, 245))
    pts2 = [(4, 1), (w - 5, 1), (w - 2, 4), (w - 2, h - 5), (w - 5, h - 2), (4, h - 2), (1, h - 5), (1, 4)]
    d.polygon(pts2, fill=(196, 146, 46, 250))
    d.line([(4, 1), (w - 5, 1)], fill=(255, 230, 128, 255))
    d.rectangle([3, 3, w - 4, h - 4], fill=(32, 26, 36, 242))

    # 5 recessed 18x18 trinket slots spaced by 21px (x = 5, 26, 47, 68, 89)
    for i in range(5):
        sx = 5 + i * 21
        sy = 4
        d.rectangle([sx, sy, sx + 17, sy + 17], fill=(20, 16, 24, 245), outline=(92, 74, 64, 255))
        d.line([(sx + 1, sy + 1), (sx + 16, sy + 1)], fill=(12, 10, 16, 255))
    img.save(os.path.join(GUI_TEX_DIR, "hotbar_5.png"))

    # Glowing golden selected slot frame (22x22)
    sel = Image.new("RGBA", (22, 22), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sel)
    sd.rectangle([0, 0, 21, 21], outline=(255, 226, 102, 255))
    sd.rectangle([1, 1, 20, 20], outline=(232, 166, 34, 255))
    sel.save(os.path.join(GUI_TEX_DIR, "hotbar_5_sel.png"))


def write_model(name):
    data = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": f"cninc:item/{name}"}
    }
    with open(os.path.join(ITEM_MODEL_DIR, f"{name}.json"), "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)


def main():
    names = []
    for i in range(3):
        draw_chain_core(i)
        draw_greed_emblem(i)
        draw_crit_ring(i)
        draw_reach_charm(i)
        draw_golem_horn(i)
        names.extend([
            f"chain_core_{i + 1}",
            f"greed_emblem_{i + 1}",
            f"crit_ring_{i + 1}",
            f"reach_charm_{i + 1}",
            f"golem_horn_{i + 1}",
        ])
    for n in names:
        write_model(n)
    draw_hotbar_5()
    print(f"Generated {len(names)} new Trinket textures/models + hotbar_5.png!")


if __name__ == "__main__":
    main()
