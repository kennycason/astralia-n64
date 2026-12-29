"""Rebuild the 24px pickup and inventory atlas with Python 3 and Pillow."""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

INK, INDIGO, BLUE = "#111225", "#413679", "#5673d9"
TEAL, MINT, SKY = "#249fb9", "#54ffdd", "#88dcff"
PALE, CREAM, GOLD = "#eefff9", "#fff4ac", "#ffca54"
ORANGE, RED, PINK, ROSE = "#fe753f", "#c83265", "#ff52a4", "#ffadd3"
LEAF, LIME = "#38bf8c", "#c4ff71"
SIZE = 24


def glint(d, x, y, color=PALE):
    d.line((x-2, y, x+2, y), color)
    d.line((x, y-3, x, y+3), color)


def booster(d):
    for y, end in [(7, 5), (11, 9), (12, 9), (16, 5)]:
        d.line((2, y, end, y), MINT if y in (11, 12) else SKY)
    for x, hi, mid, low in [(4, MINT, TEAL, BLUE), (11, PALE, MINT, TEAL)]:
        d.polygon((x, 3, x+4, 3, x+11, 11, x+11, 12, x+4, 20, x, 20,
                   x+6, 12, x+6, 11), low)
        d.polygon((x, 3, x+4, 3, x+11, 11, x+7, 12), mid)
        d.line((x+1, 3, x+4, 3, x+11, 11, x+7, 12, x+1, 20), hi)


def firefly(d):
    for s in (-1, 1):
        def wing(x, y):
            return (11+(s+1)//2+s*x, y)
        d.line([wing(1, 7), wing(3, 3), wing(4, 3)], GOLD)
        d.polygon([wing(1, 11), wing(8, 5), wing(10, 5), wing(9, 10),
                   wing(6, 13), wing(1, 13)], PINK)
        d.line([wing(2, 11), wing(8, 5), wing(10, 5), wing(9, 8)], PALE, 2)
        d.line([wing(4, 11), wing(7, 9)], ROSE)
        d.polygon([wing(3, 14), wing(9, 15), wing(6, 18), wing(4, 18)], ROSE)
        d.line([wing(4, 14), wing(8, 15)], PALE)
    d.ellipse((9, 7, 14, 13), INDIGO)
    d.line((10, 9, 13, 9), MINT)
    d.ellipse((8, 12, 15, 21), ORANGE, INK)
    d.ellipse((9, 13, 14, 18), GOLD)
    glint(d, 11, 16)


def ward(d):
    d.polygon((3, 5, 11, 2, 12, 2, 20, 5, 20, 13, 17, 18, 12, 21,
               11, 21, 6, 18, 3, 13), GOLD)
    d.line((3, 12, 3, 5, 11, 2, 12, 2, 20, 5), PALE)
    d.polygon((5, 6, 11, 4, 12, 4, 18, 6, 18, 13, 15, 17, 12, 19,
               11, 19, 8, 17, 5, 13), INDIGO)
    d.polygon((6, 7, 11, 5, 11, 18, 6, 13), BLUE)
    for x in (8, 15):
        d.line((x, 8, x, 14), GOLD)
    d.line((7, 11, 16, 11), CREAM)
    d.rectangle((11, 6, 12, 16), CREAM)
    d.ellipse((8, 8, 15, 14), GOLD)
    d.ellipse((10, 9, 13, 12), PALE)


def coil(d):
    for y in (2, 19):
        d.rectangle((4, y, 19, y+2), ORANGE)
        d.line((4, y, 19, y), GOLD)
        d.line((6, y, 10, y), PALE)
    for y in (6, 11, 16):
        d.line((5, y-2, 18, y+2), INDIGO, 3)
        d.line((5, y+3, 18, y-1), TEAL, 4)
        d.line((5, y+2, 18, y-2), MINT, 2)
        d.line((6, y+1, 11, y), PALE, 2)


def echo(d):
    d.rectangle((18, 3, 21, 20), INDIGO)
    d.rectangle((18, 4, 19, 19), SKY)
    for y in (3, 19):
        d.rectangle((17, y, 21, y+1), GOLD)
    d.line((3, 4, 16, 11, 3, 19), PINK, 4)
    d.line((3, 4, 16, 11, 3, 19), PALE, 2)
    d.polygon((2, 20, 4, 12, 10, 20), GOLD)
    d.line((2, 20, 4, 12), CREAM)
    glint(d, 16, 11)


def slide(d):
    d.rectangle((11, 4, 21, 9), INDIGO)
    d.rectangle((11, 4, 21, 5), SKY)
    d.line((11, 6, 11, 9, 21, 9), TEAL)
    for x in (13, 17):
        d.line((x, 6, x+2, 8), GOLD, 2)
    d.line((2, 20, 21, 20), SKY)
    d.line((1, 12, 8, 12), MINT)
    d.line((3, 17, 13, 17), TEAL)
    d.polygon((5, 14, 14, 14, 13, 11, 21, 15, 13, 18, 14, 16, 5, 16), MINT)
    d.line((2, 14, 15, 14, 14, 12, 21, 15), PALE)


def halo(d):
    d.polygon((2, 13, 7, 9, 15, 6, 20, 6, 22, 8, 21, 12, 16, 16,
               8, 19, 3, 19, 1, 17), ORANGE)
    d.polygon((2, 13, 7, 9, 15, 6, 20, 6, 22, 8, 19, 12, 11, 16,
               5, 18, 1, 17), GOLD)
    d.polygon((5, 14, 11, 10, 17, 8, 19, 9, 16, 12, 8, 15, 5, 15), (0, 0, 0, 0))
    d.line((2, 13, 7, 9, 15, 6, 20, 6), CREAM)
    d.line((6, 17, 14, 14, 19, 11), PALE)
    glint(d, 17, 6)
    glint(d, 5, 17)
    glint(d, 9, 5, MINT)


def lance(d):
    d.line((3, 20, 14, 9), INDIGO, 4)
    d.line((3, 20, 14, 9), PINK, 2)
    d.polygon((6, 13, 12, 6, 21, 2, 17, 11, 10, 17), SKY)
    d.polygon((6, 13, 12, 6, 21, 2, 8, 15), PALE)
    d.line((11, 15, 21, 2), TEAL)
    d.line((4, 11, 12, 19), INK, 4)
    d.line((4, 11, 12, 19), GOLD, 2)
    d.rectangle((7, 14, 9, 16), PINK)
    d.rectangle((2, 19, 4, 21), GOLD)


def jets(d):
    for i in range(3):
        x, y = 1+i, 4+i*5
        for s, edge in ((1, 0), (-1, 23)):
            d.polygon((edge+s*x, y, edge+s*9, 8+i*3, edge+s*9, 12+i*3,
                       edge+s*(x+2), y+4), [SKY, MINT, TEAL][i])
            d.line((edge+s*x, y, edge+s*9, 8+i*3), PALE)
    d.polygon((9, 13, 14, 13, 12, 21, 11, 21), ORANGE)
    d.line((11, 14, 11, 19), CREAM, 2)
    d.polygon((8, 13, 9, 7, 11, 4, 12, 4, 14, 7, 15, 13), BLUE, INK)
    d.rectangle((11, 6, 12, 10), PALE)
    d.rectangle((9, 13, 14, 14), GOLD)


def breaker(d):
    d.rectangle((3, 4, 20, 20), ORANGE)
    d.rectangle((3, 4, 18, 18), GOLD)
    d.line((3, 18, 3, 4, 18, 4), CREAM, 2)
    for y in (9, 14):
        d.line((3, y, 20, y), RED)
    for x, y in [(7, 5), (17, 10), (6, 15)]:
        d.line((x, y, x, y+3), ORANGE)
    d.polygon((12, 3, 17, 3, 12, 10, 16, 10, 8, 21, 10, 13, 7, 13), INK)
    d.line((17, 4, 13, 9, 17, 9), PALE)
    glint(d, 4, 6)
    glint(d, 19, 17)


def pinion(d):
    d.polygon((5, 17, 5, 11, 9, 6, 15, 3, 21, 2, 19, 10, 15, 14,
               9, 17), PINK)
    d.polygon((5, 16, 5, 11, 9, 6, 15, 3, 21, 2), ROSE)
    d.line((5, 13, 9, 7, 15, 3, 21, 2), PALE)
    for x, y in [(5, 10), (9, 6), (11, 15), (15, 11)]:
        d.line((x, y, x+4, y), INK)
    d.line((3, 21, 18, 5), GOLD, 2)
    d.line((3, 20, 18, 5), CREAM)
    glint(d, 18, 17, MINT)


def kinetic(d):
    d.polygon((16, 2, 5, 13, 10, 13, 7, 21, 19, 9, 13, 9), ORANGE)
    d.polygon((15, 2, 4, 12, 11, 12, 7, 21, 18, 9, 12, 9), GOLD)
    d.line((4, 12, 15, 2, 10, 10, 16, 10, 8, 19), PALE)
    for x, y in [(5, 5), (19, 17)]:
        glint(d, x, y, MINT)


def ripple(d):
    for x, y, light, dark in [(4, 6, ROSE, PINK), (11, 3, MINT, TEAL), (18, 6, ROSE, PINK)]:
        path = [(x-2, y), (x+1, y+3), (x+1, 11), (x-1, 14), (x-1, 20-y+3), (x+1, 23-y)]
        d.line(path, dark, 4)
        d.line([(a-1, b) for a, b in path], light, 2)
        d.line((x-2, y, x, y+2), PALE, 2)


def seeker(d, tip, fin, glow):
    d.polygon((8, 15, 8, 8, 11, 2, 12, 2, 15, 8, 15, 15), SKY, INK)
    d.polygon((9, 8, 11, 2, 12, 2, 14, 8), tip)
    d.line((10, 7, 11, 4), PALE)
    d.line((9, 9, 14, 9), INDIGO)
    d.rectangle((9, 10, 11, 14), PALE)
    d.rectangle((9, 15, 14, 16), fin)
    d.rectangle((10, 17, 13, 19), tip)
    d.rectangle((11, 18, 12, 21), glow)


def tide(d):
    for x in (5, 18):
        d.polygon((x, 7, x-3, 14, x-3, 16, x, 18, x+3, 16, x+3, 14), BLUE)
        d.ellipse((x-2, 12, x+2, 16), MINT)
        d.line((x-1, 13, x-1, 15), PALE)
    seeker(d, MINT, TEAL, PALE)


def ash(d):
    d.polygon((2, 18, 3, 8, 5, 12, 6, 6, 11, 13, 17, 6, 18, 12,
               20, 8, 21, 18, 12, 14), ORANGE)
    for x in (5, 18):
        d.rectangle((x-1, 12, x+1, 16), GOLD)
        d.line((x, 14, x, 19), CREAM)
    seeker(d, ORANGE, RED, GOLD)


def spore(d):
    for x, s in ((2, 1), (21, -1)):
        d.polygon((x, 7, x+s*6, 10, x+s*7, 15, x+s, 13), LEAF)
        d.line((x, 7, x+s*5, 12), LIME, 2)
        d.polygon((x, 18, x+s*3, 15, x+s*8, 14, x+s*5, 18), LIME)
        d.ellipse((x+s*2-1, 3, x+s*2+1, 5), LIME)
    seeker(d, LIME, LEAF, PALE)


def rime(d):
    for x, s in ((2, 1), (21, -1)):
        d.polygon((x, 11, x+s*5, 6, x+s*4, 11, x+s*8, 12, x+s*3, 19), BLUE)
        d.line((x, 11, x+s*5, 6, x+s*4, 11, x+s*7, 12), PALE)
        d.line((x, 11, x+s*3, 19, x+s*4, 12, x, 11), SKY)
        d.line((x+s, 5, x+s, 3), PALE)
    seeker(d, SKY, INDIGO, PALE)


def high_jump(d):
    for x in (7, 11, 15):
        d.line((x, 13, x, 21 if x == 11 else 18), TEAL, 2)
        d.line((x, 13, x, 19 if x == 11 else 16), MINT)
    for y, color, hi in [(10, TEAL, MINT), (3, GOLD, PALE)]:
        d.polygon((3, y+6, 11, y, 12, y, 20, y+6, 20, y+10, 12, y+5,
                   11, y+5, 3, y+10), color)
        d.line((3, y+6, 11, y, 12, y, 20, y+6), hi, 2)


# Match the bits in Atlas.kt's Gear. The outline separates lit edges from scenery.
if __name__ == "__main__":
    sheet = Image.new("RGBA", (6*SIZE, 3*SIZE))
    for frame, draw in enumerate([
        booster, firefly, ward, coil, echo, slide,
        halo, lance, jets, breaker, pinion, kinetic,
        ripple, tide, ash, spore, rime, high_jump,
    ]):
        art = Image.new("RGBA", (SIZE, SIZE))
        draw(ImageDraw.Draw(art))
        outline = Image.new("RGBA", art.size, INK)
        outline.putalpha(art.getchannel("A").filter(ImageFilter.MaxFilter(3)))
        outline.alpha_composite(art)
        sheet.paste(outline, (frame%6*SIZE, frame//6*SIZE))
    sheet.save(Path(__file__).resolve().parents[1] / "assets/gear.png")
