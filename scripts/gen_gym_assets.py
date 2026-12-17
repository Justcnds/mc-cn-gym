import os
import shutil
from PIL import Image, ImageDraw

RES_ROOT = r"E:\cursorProject\mc-cn-gym\src\shell\resources\assets\cngym"
HUB_ICONS = r"E:\cursorProject\mc-cn-hub\src\shell\resources\assets\cnhub\textures\gui\icons"
GUI_DIR = os.path.join(RES_ROOT, "textures", "gui")
ITEM_DIR = os.path.join(RES_ROOT, "textures", "item")
ENT_DIR = os.path.join(RES_ROOT, "textures", "entity")

for d in (RES_ROOT, GUI_DIR, ITEM_DIR, ENT_DIR):
    os.makedirs(d, exist_ok=True)


def chamfer_rect(d, x0, y0, x1, y1, r, fill, outline=None):
    pts = [
        (x0 + r, y0), (x1 - r, y0), (x1, y0 + r), (x1, y1 - r),
        (x1 - r, y1), (x0 + r, y1), (x0, y1 - r), (x0, y0 + r)
    ]
    d.polygon(pts, fill=fill, outline=outline)


def gen_mod_icon():
    """Draw 16x16 pixel-art Dumbbell + Lightning icon, then NEAREST scale to crisp 64x64 RGBA."""
    s = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(s)
    # Dark fiery arena badge background
    d.rectangle([1, 1, 14, 14], fill=(32, 22, 34, 255), outline=(228, 168, 42, 255))
    d.rectangle([2, 2, 13, 13], fill=(48, 28, 42, 255))
    # Metallic dumbbell diagonal/horizontal across center
    d.rectangle([5, 7, 10, 8], fill=(214, 222, 234, 255))  # chrome bar
    d.rectangle([3, 4, 5, 11], fill=(74, 82, 98, 255), outline=(22, 24, 30, 255))  # left heavy plate
    d.rectangle([10, 4, 12, 11], fill=(74, 82, 98, 255), outline=(22, 24, 30, 255))  # right heavy plate
    d.line([(4, 5), (4, 10)], fill=(138, 148, 166, 255))
    d.line([(11, 5), (11, 10)], fill=(138, 148, 166, 255))
    # Gold collar accents & energy sparks
    d.rectangle([5, 6, 5, 9], fill=(250, 198, 46, 255))
    d.rectangle([10, 6, 10, 9], fill=(250, 198, 46, 255))
    d.point((7, 3), fill=(255, 226, 92, 255))
    d.point((8, 2), fill=(255, 142, 48, 255))
    d.point((9, 3), fill=(255, 226, 92, 255))

    big = s.resize((64, 64), Image.NEAREST)
    out = os.path.join(RES_ROOT, "icon.png")
    big.save(out)
    # Mandatory F9 Hub icon sync!
    if os.path.isdir(HUB_ICONS):
        shutil.copyfile(out, os.path.join(HUB_ICONS, "cngym.png"))


def gen_item_icon():
    """Crisp 16x16 inventory item icon for the Dumbbell."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Chrome bar
    d.rectangle([4, 7, 11, 8], fill=(216, 224, 236, 255), outline=(58, 64, 76, 255))
    # Left & right double plates
    d.rectangle([2, 3, 5, 12], fill=(66, 72, 86, 255), outline=(20, 22, 28, 255))
    d.rectangle([10, 3, 13, 12], fill=(66, 72, 86, 255), outline=(20, 22, 28, 255))
    d.rectangle([1, 5, 2, 10], fill=(92, 98, 114, 255))
    d.rectangle([13, 5, 14, 10], fill=(92, 98, 114, 255))
    # Specular bevels & gold rings
    d.line([(3, 4), (3, 11)], fill=(124, 134, 152, 255))
    d.line([(11, 4), (11, 11)], fill=(124, 134, 152, 255))
    d.line([(5, 6), (5, 9)], fill=(248, 196, 48, 255))
    d.line([(10, 6), (10, 9)], fill=(248, 196, 48, 255))
    img.save(os.path.join(ITEM_DIR, "dumbbell.png"))


def gen_dumbbell_mesh_texture():
    """
    128x128 UV texture matching Blender's exact 3 UV islands:
    - Top-Left  (x 0..63,   y 0..63  -> Blender v 0.5..1.0): Brushed Knurled Chrome Steel
    - Top-Right (x 64..127, y 0..63  -> Blender v 0.5..1.0): Polished Championship Gold Trim
    - Bottom    (x 0..127,  y 64..127-> Blender v 0.0..0.5): Heavy Matte Cast-Iron Rubber Plates
    """
    img = Image.new("RGBA", (128, 128), (40, 44, 52, 255))
    d = ImageDraw.Draw(img)

    # Top-Left: Brushed Chrome Steel with subtle diamond knurling
    for y in range(0, 64):
        shade = 196 + int(28 * abs((y % 16) - 8) / 8.0)
        d.line([(0, y), (63, y)], fill=(shade - 4, shade, shade + 8, 255))
    for y in range(0, 64, 4):
        for x in range(0, 64, 4):
            d.point((x + (y % 8 == 0), y), fill=(138, 146, 160, 255))

    # Top-Right: Championship Gold
    for y in range(0, 64):
        t = y / 63.0
        r = int(252 - 36 * t)
        g = int(214 - 58 * t)
        b = int(76 - 42 * t)
        d.line([(64, y), (127, y)], fill=(r, g, b, 255))

    # Bottom: Heavy Cast-Iron Rubberized Plates with metallic edge sheen
    for y in range(64, 128):
        t = (y - 64) / 63.0
        v = int(58 - 18 * abs(t - 0.5) * 2.0)
        d.line([(0, y), (127, y)], fill=(v, v + 3, v + 10, 255))
    for y in range(66, 126, 6):
        for x in range(2, 126, 6):
            d.point((x, y), fill=(74, 80, 92, 255))

    img.save(os.path.join(ENT_DIR, "dumbbell_tex.png"))


def gen_gui_textures():
    # Config panel (320x268)
    w, h = 320, 268
    p = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(p)
    chamfer_rect(d, 0, 0, w - 1, h - 1, 5, fill=(24, 16, 14, 255))
    chamfer_rect(d, 1, 1, w - 2, h - 2, 4, fill=(214, 148, 38, 255))
    d.line([(5, 1), (w - 6, 1)], fill=(255, 232, 128, 255))
    chamfer_rect(d, 4, 4, w - 5, h - 5, 3, fill=(32, 26, 36, 248))
    chamfer_rect(d, 7, 7, w - 8, 32, 2, fill=(58, 38, 32, 255), outline=(168, 114, 34, 255))
    p.save(os.path.join(GUI_DIR, "gym_panel.png"))

    # Top HUD badge (160x36)
    hw, hh = 160, 36
    hb = Image.new("RGBA", (hw, hh), (0, 0, 0, 0))
    hd = ImageDraw.Draw(hb)
    chamfer_rect(hd, 0, 0, hw - 1, hh - 1, 5, fill=(22, 16, 18, 242))
    chamfer_rect(hd, 1, 1, hw - 2, hh - 2, 4, fill=(212, 148, 40, 248))
    hd.line([(5, 1), (hw - 6, 1)], fill=(255, 230, 128, 255))
    chamfer_rect(hd, 3, 3, hw - 4, hh - 4, 3, fill=(34, 26, 36, 242))
    hb.save(os.path.join(GUI_DIR, "hud_badge.png"))

    # Buttons (78x24)
    for name, c_out, c_mid, c_hi, c_sh in [
        ("btn_gold",       (26, 18, 10, 255), (218, 152, 28, 255), (255, 228, 112, 255), (144, 92, 14, 255)),
        ("btn_gold_hover", (26, 18, 10, 255), (242, 178, 44, 255), (255, 244, 168, 255), (168, 112, 18, 255)),
        ("btn_max",        (16, 28, 22, 255), (42, 118, 78, 255),  (86, 186, 128, 255),  (24, 72, 48, 255)),
        ("btn_locked",     (20, 18, 24, 255), (56, 52, 64, 255),   (84, 78, 96, 255),    (36, 32, 44, 255)),
        ("btn_red",        (34, 12, 14, 255), (168, 46, 52, 255),  (228, 94, 98, 255),   (104, 24, 28, 255)),
    ]:
        bi = Image.new("RGBA", (78, 24), (0, 0, 0, 0))
        bd = ImageDraw.Draw(bi)
        chamfer_rect(bd, 0, 0, 77, 23, 3, fill=c_out)
        chamfer_rect(bd, 1, 1, 76, 22, 2, fill=c_mid)
        bd.line([(3, 1), (74, 1)], fill=c_hi)
        bd.line([(3, 22), (74, 22)], fill=c_sh)
        bi.save(os.path.join(GUI_DIR, f"{name}.png"))


def main():
    gen_mod_icon()
    gen_item_icon()
    gen_dumbbell_mesh_texture()
    gen_gui_textures()
    print("Generated all mc-cn-gym pixel-art icons, textures, and synced F9 Hub icon!")


if __name__ == "__main__":
    main()
