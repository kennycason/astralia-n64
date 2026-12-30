"""Bake Astra's windblown hair. Each lock follows the gust with a different delay."""
from math import sin, cos, tau, sqrt
from pathlib import Path
from PIL import Image, ImageFilter

W, H = 36, 32
sheet = Image.new("RGBA", (W*4, H*3))
# Shadow, body and sunlight on each ribbon, from the trailing edge to the sun.
locks = [
    ("472575", "ae55fe", "eea8ff"),
    ("383189", "617bff", "b5dcff"),
    ("155487", "29d5ef", "beffff"),
    ("137272", "50f1ab", "d3ffd2"),
    ("ad514d", "ffc741", "fff6ad"),
    ("a52a56", "ff734c", "ffda84"),
    ("8a2364", "ff4787", "ffb3bb"),
]
for frame in range(12):
    img = Image.new("RGBA", (W,H))
    phase = tau*(frame-4)/8
    length = [9,14,19,25][frame] if frame < 4 else 31
    for i, palette in enumerate(locks):
        colors = [bytes.fromhex(c) for c in palette]
        end = length - int((i-3)**2*.65 + (2 if i%2 else 0) + sin(phase+i))
        for y in range(end):
            flow = max(0, y-5)/24
            theta = phase - y*.41 + i*.30
            crown = sqrt(max(0,1-(max(0,5-y)/5.3)**2))
            center = 23 - 10*flow + (2.1*flow+.15*y**.5)*sin(theta)
            x = center + (i-3)*(2.05+flow)*crown + 1.8*flow*cos(phase+i*1.8)
            radius = min(1, (end-y)/5) * (1.8+.65*flow)*crown
            for u in range(round(x-radius),round(x+radius)+1):
                if not 0 <= u < W: continue
                gleam = y == 0 or (y in (3,4) and i>1) or (cos(theta)>.77 and y>6)
                tone = 0 if u < x-.75 or (sin(theta)<-.80 and y>6) else 1
                if gleam and u >= x-.5 or i==6 and u >= x+.5: tone = 2
                img.putpixel((u,y), (*colors[tone],255))
    outline = Image.new("RGBA", img.size, "#241938")
    outline.putalpha(img.getchannel("A").filter(ImageFilter.MaxFilter(3)))
    outline.alpha_composite(img)
    sheet.paste(outline, ((frame%4)*W, (frame//4)*H))
sheet.save(Path(__file__).resolve().parents[1]/"assets/dawn.png")
