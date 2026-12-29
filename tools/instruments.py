"""Draw the six upper chambers' instruments. Frames follow Atlas district order."""
from math import cos, sin, pi
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
from gear import (INK, INDIGO, BLUE, TEAL, MINT, SKY, PALE, CREAM, GOLD, ORANGE,
                  RED, PINK, ROSE, LEAF, LIME, glint)

BRASS, COPPER, LILAC = "#bc6336", "#7a3442", "#ae88fd"
SIZE = 56


def disk(d, x, y, radius, color, border=None):
    d.ellipse((x-radius, y-radius, x+radius, y+radius), color, border)


def stand(d, accent):
    d.polygon((18, 37, 37, 37, 42, 48, 13, 48), INDIGO, INK)
    for x in (18, 22, 32, 36):
        d.line((x, 39, x, 47), accent)
    for x, y, w in [(15, 36, 26), (11, 47, 34), (7, 51, 42)]:
        d.rectangle((x, y, x+w-1, y+2), COPPER)
        d.line((x, y, x+w-1, y), GOLD)
        d.line((x+1, y, x+5, y), CREAM)


def telescope(d):
    # A tapered brass tube with stepped bands, on an articulated tripod.
    for end in (8, 27, 47):
        d.line((27, 25, end, 52), INK, 6)
        d.line((27, 25, end, 52), BRASS, 4)
        d.line((26, 25, end-1, 52), GOLD, 1)
        d.rectangle((end-3, 50, end+3, 53), INDIGO)
        d.line((end-3, 50, end+3, 50), GOLD)
    d.line((15, 42, 40, 42), BRASS, 2)
    d.line((3, 30, 45, 10), COPPER, 4)
    d.line((2, 29, 25, 18), CREAM)
    for x, y, w, h, body, light in [
            (8, 28, 13, 3, INDIGO, BLUE), (16, 24, 15, 4, BRASS, GOLD),
            (25, 19, 18, 6, INDIGO, BLUE), (41, 11, 5, 8, BRASS, GOLD)]:
        pts = (x-h//2, y-h, x+w-h//2, y-h-w//2, x+w+h//2, y+h-w//2, x+h//2, y+h)
        d.polygon(pts, body, INK)
        d.line(pts[:4], light, 2)
        d.line((x-h//2+1, y-h+2, x+w-h//2, y-h-w//2+2), light)
        d.line((x-h//2, y-h, x+h//2, y+h), GOLD, 2)
        d.point((x-h//2, y-h), PALE)
    d.polygon((41, 3, 45, 2, 49, 5, 52, 12, 51, 16, 48, 17, 44, 13), TEAL, INK)
    d.line((43, 4, 46, 6, 50, 14), MINT, 3)
    d.line((44, 4, 47, 8), PALE, 2)
    for radius, color in [(7, INK), (6, GOLD), (4, COPPER), (2, MINT)]:
        disk(d, 27, 25, radius, color)
    glint(d, 17, 19)


def wheel(d):
    stand(d, TEAL)
    for radius, color, width in [(21, INDIGO, 6), (20, GOLD, 2), (15, SKY, 2)]:
        d.ellipse((28-radius, 23-radius, 28+radius, 23+radius), outline=color, width=width)
    for i in range(8):
        a = i*pi/4
        u, v = cos(a), sin(a)
        p = (28+round(15*u), 23+round(15*v))
        d.line([(28, 23), p], TEAL, 3)
        d.line([(28, 23), p], MINT)
        disk(d, 28+round(18*u), 23+round(18*v), 2, GOLD, COPPER)
        d.line((28+round(21*u), 23+round(21*v), 28+round(24*u-4*v), 23+round(21*v+4*u)), SKY, 2)
    for radius, color in [(7, INK), (6, GOLD), (5, BLUE), (3, MINT)]:
        disk(d, 28, 23, radius, color)
    glint(d, 27, 22)
    for x, y in [(4, 31), (7, 35), (46, 36), (51, 30)]:
        d.line((x, y, x, 47), TEAL, 3)
        d.line((x-1, y, x-1, 43), MINT)
        d.line((x-2, 47, x+2, 47), PALE)


def forge(d):
    stand(d, ORANGE)
    for x in (7, 41):
        d.rectangle((x, 13, x+7, 45), INDIGO)
        d.polygon((x, 14, x+4, 5, x+7, 14), ORANGE)
        d.rectangle((x+3, 17, x+4, 38), RED)
        for y in (13, 20, 37, 42):
            d.line((x-1, y, x+8, y), GOLD)
    d.polygon((14, 23, 18, 12, 22, 18, 24, 8, 30, 2, 32, 14, 37, 10, 41, 25, 34, 32, 20, 32), RED)
    d.polygon((16, 24, 20, 17, 23, 20, 29, 6, 31, 18, 36, 15, 39, 26, 32, 32, 22, 31), ORANGE)
    d.polygon((19, 25, 23, 21, 25, 23, 29, 13, 34, 25, 36, 21, 36, 29, 23, 32), GOLD)
    d.polygon((23, 27, 28, 19, 33, 27, 29, 31), PALE)
    d.polygon((2, 27, 53, 27, 47, 33, 35, 35, 34, 40, 40, 44, 15, 44,
               21, 40, 20, 34, 9, 32), COPPER, INK)
    d.rectangle((5, 27, 50, 29), ORANGE)
    d.line((4, 27, 51, 27), CREAM)
    for x in (15, 21, 27, 33, 39):
        d.line((x-2, 31, x, 33, x+2, 31), GOLD)
    glint(d, 27, 39, GOLD)


def orrery(d):
    stand(d, LILAC)
    for r, col in [(19, GOLD), (16, INDIGO), (14, LILAC)]:
        d.ellipse((28-r, 22-r, 28+r, 22+r), outline=col)
    for slope, col in [(-1, SKY), (1, ROSE)]:
        points = []
        for i in range(65):
            a = i*pi/32
            points.append((28+round(24*cos(a)), 23+round(12*slope*cos(a)+7*sin(a))))
        d.line(points, col)
    for x, y in [(5, 10), (47, 9), (13, 35), (49, 36), (28, 3)]:
        disk(d, x, y, 3, ORANGE, INK)
        disk(d, x, y-1, 2, GOLD)
        d.point((x-1, y-2), PALE)
    d.polygon((28, 9, 37, 22, 28, 35, 19, 22), LILAC, INK)
    d.polygon((28, 10, 28, 22, 20, 22), PALE)
    d.polygon((28, 22, 36, 22, 28, 34), INDIGO)
    d.polygon((28, 16, 32, 22, 28, 29, 24, 22), MINT)
    glint(d, 28, 22)


def orchid(d):
    stand(d, LEAF)
    d.line((28, 27, 26, 38, 28, 45), TEAL, 5)
    for s in (-1, 1):
        def side(x, y):
            return (28+x*s, y)
        for y in (35, 44):
            d.polygon([side(0, y), side(18, y-7), side(24, y-6), side(13, y+2), side(0, y+2)], LEAF)
            d.line([side(0, y), side(18, y-7)], LIME)
        for x, y, w, h in [(22, 6, 11, 7), (25, 22, 15, 6), (12, 32, 4, 5)]:
            petals = [side(0, 22), side(x-w, y-h+5), side(x, y), side(x-4, y+h), side(8, 25)]
            d.polygon(petals, RED, INK)
            d.polygon(petals[:3]+[side(8, 22)], PINK)
            d.line(petals[1:3], ROSE, 2)
            d.line([side(1, 22), side(x-4, y+2)], ROSE)
    d.polygon((28, 2, 36, 13, 28, 24, 20, 13), PINK, RED)
    d.polygon((28, 2, 28, 20, 22, 13), ROSE)
    disk(d, 28, 22, 6, GOLD, INK)
    disk(d, 28, 22, 4, CREAM)
    glint(d, 27, 21)


def organ(d):
    stand(d, SKY)
    for i, top in enumerate([7, 15, 22, 11, 2, 11, 22, 15, 7]):
        x = 2+6*i
        d.polygon((x, top+5, x+2, top, x+4, top+5, x+4, 39, x, 39), BLUE)
        d.rectangle((x, top+5, x+2, 35), SKY)
        d.line((x+1, top+4, x+1, 33), PALE)
        d.line((x, top+6, x+4, top+6), GOLD)
        d.rectangle((x+1, top+9, x+3, top+12), INDIGO)
        d.line((x, 34, x+4, 34), TEAL)
    d.rectangle((5, 37, 50, 45), INDIGO, GOLD)
    for i in range(14):
        x = 7+i*3
        d.rectangle((x, 39, x+1, 43), PALE)
        if i%7 not in (2, 6):
            d.rectangle((x+1, 39, x+2, 41), INK)
    glint(d, 28, 8)
    glint(d, 4, 29)


if __name__ == "__main__":
    sheet = Image.new("RGBA", (3*SIZE, 2*SIZE))
    for z, draw in enumerate([telescope, wheel, forge, orrery, orchid, organ]):
        art = Image.new("RGBA", (SIZE, SIZE))
        draw(ImageDraw.Draw(art))
        outline = Image.new("RGBA", art.size, INK)
        outline.putalpha(art.getchannel("A").filter(ImageFilter.MaxFilter(3)))
        outline.alpha_composite(art)
        sheet.paste(outline, (z%3*SIZE, z//3*SIZE))
    sheet.save(Path(__file__).resolve().parents[1] / "assets/instruments.png")
