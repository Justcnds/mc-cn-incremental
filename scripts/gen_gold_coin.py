import os
from PIL import Image, ImageDraw

OUT_PATH = r"E:\cursorProject\mc-cn-incremental\src\shell\resources\assets\cninc\textures\item\gold_coin.png"
os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)


def main():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)

    # Outer dark bronze rim (crisp 14x14 octagonal coin silhouette)
    d.ellipse([1, 1, 14, 14], fill=(98, 56, 8, 255))
    # Main gold ring
    d.ellipse([2, 2, 13, 13], fill=(238, 178, 32, 255))
    # Top-left bright specular arc
    d.arc([2, 2, 13, 13], start=200, end=330, fill=(255, 240, 148, 255))
    # Bottom-right deep gold shadow arc
    d.arc([2, 2, 13, 13], start=20, end=140, fill=(166, 102, 14, 255))
    # Inner recessed coin face
    d.ellipse([4, 4, 11, 11], fill=(255, 214, 68, 255), outline=(188, 126, 20, 255))

    # Crisp 4-point star emblem in center of coin
    d.line([(7, 5), (7, 10)], fill=(255, 250, 210, 255))
    d.line([(8, 5), (8, 10)], fill=(255, 244, 178, 255))
    d.line([(5, 7), (10, 7)], fill=(255, 250, 210, 255))
    d.line([(5, 8), (10, 8)], fill=(255, 244, 178, 255))
    # Subtle inner shadow under star
    d.point((9, 9), fill=(202, 138, 24, 255))
    # Top-left glint sparkle
    d.point((4, 3), fill=(255, 255, 238, 255))
    d.point((3, 4), fill=(255, 252, 218, 255))

    img.save(OUT_PATH)
    print("Generated gold coin texture:", OUT_PATH)


if __name__ == "__main__":
    main()
