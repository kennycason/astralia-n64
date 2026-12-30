"""Build the shared projectile sheet with Python 3 and Pillow."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
from math import cos, sin, pi

sheet = Image.new("RGBA", (12*5, 48))
ink, white = "#191231", "#fffce6"
# Petal, pearl, cinder, thorn, spore, icicle, solar cross, returning eye.
colors = ["#ff5276","#38f8ef","#ff922d","#ff4440","#ff68ae","#7faaff","#ffdb58","#ff52a4"]
for frame in range(20):
    tile = Image.new("RGBA", (12, 12))
    d = ImageDraw.Draw(tile)
    k, phase = frame % 8, frame // 8
    if phase == 2:
        d.ellipse((3,3,8,8), ["#ffcd45","#54ffd8","#ff76df","#83bdff"][k])
    else:
        tint = colors[k]
        if k in (1,4):
            d.ellipse((1,1,10,10),tint)
            d.ellipse((2,2,9,9),ink)
            d.arc((2,2,9,9),190+phase*160,272+phase*160,white)
            if k == 4:
                d.line((1,5,10,5),tint)
                d.line((5,1,5,10),tint)
        elif k == 7:
            d.polygon((1,5,4,2+phase,7,2+phase,10,5,7,9-phase,4,9-phase),tint)
            d.rectangle((4,3,7,8),ink)
        else:
            rays = [5,0,3,6,0,4,4][k]
            points = []
            for j in range(rays*2):
                a = (j+phase)*pi/rays
                radius = 2.6 if j%2 else 5
                points.append((round(5.5+radius*cos(a)),round(5.5+radius*sin(a))))
            d.polygon(points,tint)
            if k in (2,6):
                d.ellipse((3,3,8,8),"#ff6044")
            if k == 5:
                d.line((3,3,8,8),white)
    d.rectangle((5,5,6,6),white)
    border = Image.new("RGBA",tile.size,ink)
    border.putalpha(tile.getchannel("A").filter(ImageFilter.MaxFilter(3)))
    border.alpha_composite(tile)
    sheet.paste(border,(frame%5*12,frame//5*12))
sheet.save(Path(__file__).resolve().parents[1]/"assets/petals.png")
