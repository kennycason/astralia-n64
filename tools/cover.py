"""Rebuild the three Astra 64 album covers with Python, NumPy and Pillow.

Run python3 tools/cover.py from the game checkout. The 375px grid scales by
eight to keep the original pixel edges. Audio files are left untouched.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageCms
import random
import math
import numpy as np
from math import sin, cos, pi
root = Path(__file__).resolve().parents[1]
album = root / 'music'
artwork = album / 'artwork'
artwork.mkdir(parents=True, exist_ok=True)
S=375
H=237
cx,cy,R=238,170,54
rng=random.Random(6419)
ri=rng.randint
pick=rng.choice
def rgb(col):
    return tuple(bytes.fromhex(col)) if isinstance(col,str) else col
def mix(a,b,f):return tuple(round(x+(y-x)*f) for x,y in zip(rgb(a),rgb(b)))
Y,X=np.mgrid[0:S,0:S]
rad=np.hypot(X-cx,Y-cy)
def gradient(z,stops):
    return np.stack([np.interp(z,list(stops),[rgb(c)[ch] for c in stops.values()]) for ch in range(3)],axis=-1)
def glow(array,color,f):array+=np.array(rgb(color))*f[...,None]
def image(a):return Image.fromarray(np.clip(a,0,255).astype('uint8'))
sky=gradient(Y,{0:'080d29',38:'121338',75:'242050',110:'543876',148:'a14d8c',179:'ec6e92',210:'ff9c82',236:'ffcd85',237:'8b4f87',260:'613d7f',300:'373070',340:'191842',375:'100d26'})
sun=Y<H
glow(sky,'ff6634',np.exp(-((rad/94)**2))*sun*.52)
glow(sky,'fff47b',np.exp(-((rad/65)**4))*sun*.45)
glow(sky,'6615ac',.17*np.exp(-((X-22)/73)**2-((Y-136)/90)**2))
# A dusting of stars above the same rose-colored horizon as the final frame.
im=image(sky)
d=ImageDraw.Draw(im)
def dot(x,y,c):d.point((round(x),round(y)),rgb(c))
def lin(pts,col,w=1):d.line(pts,rgb(col),width=w)
def poly(pts,col):d.polygon(pts,rgb(col))
def rect(x,y,w,h,c):
    if w>0 and h>0:d.rectangle((x,y,x+w-1,y+h-1),rgb(c))
def star(x,y,n,c,core='fffde5'):
    for dx,dy in [(0,1),(0,-1),(1,0),(-1,0)]:
        lin([x,y,x+dx*int(n*.8),y+dy*n],c)
    if n>=4:
        rect(x-1,y-1,3,3,c)
    if n>=6:
        lin((x-1,y,x+1,y),core);lin((x,y-2,x,y+2),core)
    dot(x,y,core)
def halo(x,y,size,c,level=.4):
    a=np.array(im,dtype=float)
    glow(a,c,np.exp(-((X-x)**2+(Y-y)**2)/(size**2))*level)
    im.paste(image(a))
for i in range(650):
    x=ri(0,S-1); y=ri(0,165)
    if 43<x<332 and 21<y<94:continue
    if ((x-cx)**2+(y-cy)**2)<68**2:continue
    dot(x,y,mix(im.getpixel((x,y)),pick(['ac9dfb','89ebff','ffc2ef','fffadd']),rng.uniform(.1,.92)))
for x,y,n,c in [(21,49,4,'7dd4ff'),(57,104,3,'ffd3dd'),(115,14,2,'bdefff'),(324,20,3,'c59afd'),(339,87,4,'ffc1ca'),(150,116,4,'ffcdc3'),(314,130,2,'ffe6ce'),(87,154,3,'e0d2ff'),(67,19,2,'ffe6ce'),(180,97,2,'a6cfff'),(355,27,2,'fff1c8')]:
    halo(x,y,n*1.8,c,.18);star(x,y,n,c)
for x,y,w in [(25,101,32),(87,125,27),(285,110,52),(319,117,24),(144,92,16)]:
    for i in range(w):
        yy=y-i//2;xx=x+i
        dot(xx,yy,mix(im.getpixel((xx,yy)),'ffe3eb',(1-i/w)**2))
    star(x,y,1,'fff5db')
def cloud(x,y,w,h,colors):
    # banks of long, ragged, backlit clouds
    for j in range(w//3):
        offset=ri(-w//2,w//2)
        q=max(0,1-(offset/(w*.53))**2)
        width=ri(4,max(5,int(w*.32)))
        a=x+offset-width//2
        b=y-int(h*rng.random()**1.5*q)
        rect(a,b,width,ri(1,3),colors[0 if b<y-h*.6 else 1])
    for i in range(w//9):
        rect(x+ri(-w//2,w//2),y+ri(1,4),ri(5,w//3),1,pick(colors[2:]))
for spec in [(-3,133,123,16,['48336c','593775','b55c99','ef879e']),(74,147,90,8,['904785','ad5089','f58498','ffadb1']),(35,168,115,14,['9a4883','b8528c','ff8f9b','ffc196']),(140,186,89,4,['ee808f','fa8b8a','ffd196']),(365,156,89,20,['794180','904585','f47892','ffa098']),(361,172,132,14,['b45088','dd6182','ff9b83','ffc495']),(37,192,118,10,['d76285','e87086','ffac8d'])]:
    cloud(*spec)
# Eclipse and the pink and mint fragments in Finale.horizon
disc=gradient(Y,{cy-R:'fffde6',cy-1:'fff0b3',cy:'ffe78d',cy+R:'ffb548'})
arr=np.array(im)
arr[rad<=R]=disc[rad<=R]
im.paste(image(arr))
for x,y,w in [(169,148,36),(269,187,54),(185,194,23),(165,200,51),(219,212,63),(284,181,27),(180,153,20)]:
    rect(x,y,w,1,'ffe5a0')
def orbit(t):
    return (round(cx+89*cos(t)),round(cy-33*cos(t)+18*sin(t)))
for j in range(288):
    t=2*pi*j/288
    x,y=orbit(t)
    if sin(t)<0 and rad[y,x]<R+1:continue
    if j%3==0:dot(x,y,mix(im.getpixel((x,y)),'ffeec4',.43))
for j in range(22):
    t=2*pi*(j+.28)/22
    x,y=orbit(t)
    if sin(t)<0 and rad[y,x]<R+1:continue
    c='ff4488' if sin(t)>0 else '57ffe6'
    a=ri(1,2) if sin(t)<0 else ri(2,3)
    poly([(x-a,y+1),(x-1,y-a+1),(x+a,y-1),(x+1,y+a-1)],c)
    if a>=2:dot(x-1,y,'feffc3' if sin(t)<0 else 'ffab93')
# Cut slopes into stepped spurs and light just their east or west faces.
def mountains(ridge,shadow,lit,shade,grain):
    top=[]
    for (x,y),(u,v) in zip(ridge,ridge[1:]):
        for i in range(x,u):
            h=int(y+(v-y)*(i-x)/(u-x)+grain*(.65*sin(i*.42)+.39*sin(i*.93)+.31*sin(i*.17)))
            if i>=0 and i<S:top.append(h)
    for x,y in enumerate(top):
        tone=shadow
        if x>3 and x<371 and ((top[x+3]-top[x-3])*(cx-x)>0):tone=lit
        rect(x,y,1,H-y,tone)
    for x,y in enumerate(top):
        if rng.random()<.72:
            length=ri(2,16)
            u=x+round((1 if x<cx else -1)*length*.57)
            lin([x,y+2,u,min(y+length,H-1)],pick([shadow,shade,lit]))
    for i in range(40):
        x=ri(0,374);y=ri(H-12,H-1)
        if y>top[x]:rect(x,y,ri(3,17),1,lit)
mountains([(0,180),(56,205),(75,185),(113,210),(144,190),(161,202),(181,194),(207,213),(227,217),(249,224),(286,200),(303,205),(345,177),(375,185)],'d56789','fb9382','ffaf7c',2)
mountains([(0,171),(20,179),(43,205),(54,200),(85,219),(151,208),(184,219),(191,217),(228,232),(261,230),(278,219),(315,211),(332,192),(339,198),(360,179),(375,185)],'85457f','c85b83','ea8087',2.1)
mountains([(0,183),(48,215),(68,210),(98,232),(145,223),(166,230),(187,232),(216,237),(260,237),(310,223),(328,219),(360,195),(375,199)],'443167','703975','ab4a79',1.5)
# Backlit machine valley
for x in range(0,S,3):
    dist=abs(x-cx)
    h=int((dist/155)*ri(2,22))
    rect(x,H-h,ri(2,6),h,'3d295e')
    if ri(0,3)==0:rect(x,H-h-4,1,5,'3d295e')
    if h>6 and ri(0,1):rect(x+1,H-h+2,1,2,'ffb177')
# Six district beacons.
def tower(x,y,w,c):
    left=x-w//2
    side=1 if x<cx else -1
    bottom=H-y
    rect(left,y+16,w,bottom-16,'211c46')
    rect(x-1,y,3,19,'161637')
    rect(left+2,y+12,w-4,5,'1a173a')
    rect(left+2,y+12,w-4,1,'e68393')
    rect(x+side*(w//2-1),y+17,1,bottom-17,'f18c8c')
    rect(x-2,y+18,3,bottom-18,'503062')
    for t in range(y+23,H-2,10):
        rect(left-1,t,w+2,3,'302150')
        rect(left+2,t,2,1,pick(['eab883','eb7397','3f2d60']))
        if ri(0,1):rect(left+w-4,t,1,2,'75c3e7')
    for s in [-1,1]:
        rect(x+s*(w//2+1),y+int(bottom*.55),3,int(bottom*.45),'231940')
        rect(x+s*(w//2+1),y+int(bottom*.55)-7,1,8,'392359')
    rect(x-3,y+5,7,2,'312150')
    halo(x,y,9,c,.48);star(x,y,6,c)
for spec in [(14,151,17,'ff67ad'),(64,186,13,'4dffde'),(155,202,9,'ff7a52'),(288,211,9,'cc9dff'),(327,191,13,'b6e27c'),(361,154,19,'83ccff')]:
    tower(*spec)
for x0,y0,x1,y1 in [(0,182,14,174),(14,174,64,206),(327,214,361,178),(361,177,375,174)]:
    for slack in [3,9]:
        pts=[]
        for i in range(x0,x1+1):
            t=(i-x0)/(x1-x0);pts.append((i,round(y0+(y1-y0)*t+slack*4*t*(1-t))))
        lin(pts,'362152')
# Water
for y in range(H,375):
    t=y-H
    w=int(5+t*.13)
    for x in range(0,375,w):
        xx=min(374,max(0,x+ri(-9,9)))
        col=im.getpixel((xx,max(0,H-1-t+ri(-3,2))))
        fade=.6*math.exp(-t/48)
        rect(x,y,w,1,mix(im.getpixel((x,y)),col,fade))
    for j in range(9):
        x=ri(0,S-1)
        rect(x,y,ri(1,w*2),1,mix(im.getpixel((x,y)),pick(['aa79d0','fc90bb','221744']),rng.uniform(.1,.5)))
    width=int(42-18*min(1,t/91)+ri(-10,10))
    if ri(0,4):
        x=cx+ri(-10,10)
        co=pick(['ffbf7c','fff2b0','ffdc8b']) if t<23 else pick(['ff7e93','ffbf79','ff627d']) if t<52 else pick(['ff4787','ff8da3','f0548a'])
        rect(x-width//2,y,width,1,co)
        for j in range(2):rect(x+ri(-44,44),y,ri(2,10),1,co)
for i in range(40):
    rect(ri(0,370),ri(237,250),ri(5,20),1,'f98b99')
# Dark foreground shelf, its upper strata catch the first light.
def shelf(coords,depth):
    poly(coords+[(375,400),(0,400)],'0c0d26')
    for (x,y),(u,v) in zip(coords,coords[1:]):
        for i in range(x,u,2):
            f=(i-x)/(u-x)
            h=round(y+(v-y)*f)
            j=ri(0,4)
            rect(i,h-j,2,j+2,'14122e')
            if ri(0,2)==0:rect(i,h-j-1,ri(1,4),1,pick(['eb638f','944387','ff9b83']))
            if ri(0,2):
                w=ri(1,5)
                poly([(i,h),(i+w,h+1),(i+w-depth,h+ri(9,35)),(i-depth//2,h+11)],pick(['121333','241a46','1b1941']))
            if ri(0,2)==1:
                hh=ri(5,16)
                poly([(i,h),(i+3,h+1),(i-hh//2,h-hh)],'161333')
                if ri(0,1):dot(i-hh//2,h-hh,'ff8d88')
shelf([(0,293),(34,300),(59,310),(110,313),(146,312),(157,316),(160,327),(181,336),(205,355),(227,356),(237,364),(269,358),(285,347),(302,343),(322,330),(348,317),(375,308)],5)
for x,y in [(3,274),(32,293),(336,298),(365,275),(187,326),(305,323),(54,269)]:
    for i in range(11):
        u=x+ri(-18,18); v=y+ri(-13,30)
        rect(u,v,ri(1,3),ri(1,2),pick(['ff618d','f99799','ffcc8a']))
        if not i%7:star(u,v,2,'ffa478')
# The walk home. Project the actual unmask draw calls on the ridge.
px=105;py=314;scale=3
rect(41,py,126,15,'100e2a')
rect(41,py,126,2,'ff527e');rect(101,py,66,1,'ffdf94')
rect(159,py+3,8,9,'34204d')
rect(48,py+5,101,1,'3e2258')
rect(152,py+5,2,15,'8f3e6d')
rect(57,py+8,84,2,'241b47')
for x in [61,65,69,73,77,141,145]:rect(x,py+5,2,1,'ffb484')
poly([(47,328),(91,327),(125,348),(139,346),(162,354),(157,372),(121,369),(92,350),(50,348)],'0c0d26')
# Echo at Astra's eye level
ex,ey=163,163
halo(ex,ey,19,'29fce2',.3)
star(ex,ey,17,'71fff1')
rect(ex-10,ey-8,21,17,'191638')
rect(ex-8,ey-6,17,13,'19aeb5')
rect(ex-8,ey-6,17,11,'54ffdd')
rect(ex-8,ey-6,17,1,'c7fff5')
rect(ex+1,ey-3,5,6,'fffef5')
rect(ex+6,ey-2,1,4,'acfff3')
for u,v in [(-18,11),(-24,0),(-12,-13),(14,10)]:rect(ex+u,ey+v,2,2,'7bffde')
hero=Image.new('RGBA',im.size)
hd=ImageDraw.Draw(hero)
def ax(x):return px+(x-85)*scale
def ay(y):return py+(y-169)*scale
sheet=Image.open(root / 'assets/dawn.png').convert('RGBA')
# Draw commands from Pilgrim.unmask(85, 169, 163) in v0.25.
part = """7 85 141 85 144 -6008065 71 152
7 85 141 71 152 -6008065 71 148
7 71 148 71 152 -6008065 60 156
7 85 144 71 138 -12367361 69 144
7 71 138 69 144 -12367361 56 145
7 71 138 83 142 -12367361 85 144
7 71 138 56 145 -6008065 76 140
7 79 152 85 152 -11786970 78 160
7 78 160 84 160 -11786970 85 152
7 79 160 83 160 -11786970 78 166
7 78 166 82 166 -11786970 83 160
2 79 159 5 3 -11786970 0 0
2 78 164 5 5 -14347759 0 0
2 79 163 2 3 -2228396 0 0
2 78 168 6 1 -11220225 0 0
7 85 152 91 152 -14347759 86 160
7 86 160 92 160 -14347759 91 152
7 87 160 91 160 -14347759 88 166
7 88 166 92 166 -14347759 91 160
2 87 159 5 3 -14347759 0 0
2 88 164 5 5 -14347759 0 0
2 89 163 2 3 -2228396 0 0
2 88 168 6 1 -11220225 0 0
7 80 153 79 142 -14347759 90 142
7 90 142 90 153 -14347759 80 153
7 79 152 90 152 -8898759 77 158
7 90 152 77 158 -11786970 92 156
7 79 152 77 158 -2393225 81 153
2 80 150 11 2 -12367361 0 0
2 85 150 3 2 -11220225 0 0
2 79 142 12 2 -12367361 0 0
7 78 145 82 145 -11786970 74 150
7 74 150 78 150 -11786970 82 145
7 74 150 78 150 -8898759 76 154
7 76 154 80 154 -8898759 78 150
2 76 143 6 4 -8898759 0 0
2 76 143 6 1 -2393225 0 0
2 76 146 6 1 -11220225 0 0
2 76 152 4 4 -2228396 0 0
7 88 145 92 145 -11786970 92 150
7 92 150 96 150 -11786970 92 145
7 92 150 96 150 -8898759 93 154
7 93 154 97 154 -8898759 96 150
2 88 143 6 4 -8898759 0 0
2 88 143 6 1 -2393225 0 0
2 88 146 6 1 -11220225 0 0
2 93 152 4 4 -2228396 0 0
5 62 131 36 32 -1 -489846708 6
2 92 154 12 10 -14347759 0 0
7 89 162 97 150 -8898759 107 156
7 92 158 97 151 -2393225 96 155
7 100 155 94 148 -1245216 102 153
7 100 155 108 147 -11220225 104 154
7 98 158 105 157 -2228396 102 161
2 99 158 5 1 -2228396 0 0
2 102 158 2 1 -1245216 0 0
2 94 158 2 2 -11220225 0 0
2 92 163 12 2 -12367361 0 0"""
for row in part.splitlines():
    k,x,y,w,h,t,u,v=map(int,row.split(' ',8)[:8])
    fg=t&255,(t>>8)&255,(t>>16)&255,255
    if k==2:hd.rectangle((ax(x),ay(y),ax(x+w)-1,ay(y+h)-1),fg)
    elif k==7:hd.polygon([(ax(x),ay(y)),(ax(w),ay(h)),(ax(u),ay(v))],fg)
    elif k==5:
        a=v%4*36;b=v//4*32
        # Remove the sprite's dark keyline at its original resolution.
        rgba=np.array(sheet.crop((a,b,a+36,b+32)))
        rgba[(rgba[:,:,:3]==[36,25,56]).all(axis=2)]=0
        hair=Image.fromarray(rgba).resize((36*scale,32*scale),0)
        hero.alpha_composite(hair,(ax(x),ay(y)))
# Carry the rim light onto the shoulder and taper the last locks.

im.paste(hero,mask=hero)
poly([(122,236),(123,235),(128,235),(131,237),(131,243),(129,245),(123,245)],'3b3778')
poly([(122,236),(123,235),(127,235),(131,237),(127,237),(123,240)],'797bdd')
lin((123,235,127,235,131,237,131,241),'ffc48e')
lin((131,242,128,243),'feac5f')
poly([(121,232),(121,247),(124,250),(123,240)],'ff9ab0')
lin((126,227,122,234,122,241,125,249),'ffd8b5')
# Soft ends on hair ribbons that originally had a thick sprite outline.
poly([(65,245),(71,251),(55,269),(44,274),(51,269)],'472575')
poly([(74,253),(73,267),(60,277),(53,279),(57,274)],'383189')
poly([(77,246),(71,258),(67,263),(60,266),(53,269),(63,262),(69,252)],'617bff')
lin((72,255,65,262,57,266),'9dd1ff')
poly([(67,268),(73,268),(72,276),(74,286),(69,283),(64,279)],'155487')
poly([(78,273),(72,277),(73,284),(80,290),(84,294),(85,291)],'29d5ef')
poly([(79,278),(85,276),(83,281),(85,288),(91,295),(84,293),(78,288)],'ad514d')
poly([(81,282),(86,278),(84,286),(89,294),(83,291)],'ffc741')
lin((66,275,66,278,70,284),'368dfb')
lin((76,283,79,288,85,292),'61efc4')
poly([(94,272),(87,283),(89,291),(84,286),(86,277)],'ad514d')
lin((90,275,86,282,87,287),'ff734c')
poly([(73,275),(76,279),(82,275),(79,282),(80,288),(75,282)],'36d8ce')
# Dusk light caught in the same set of seven locks
def streak(coords,c):
    lin(coords,c)
def sparkle(x,y,c):
    lin((x-1,y,x+1,y),c)
    lin((x,y-2,x,y+2),c);dot(x,y,'fffef2')
streak([89,204,98,200,111,200,119,202,126,204,131,209,132,217],'ffcf9d')
streak([103,200,113,200,117,202,122,203,129,208,129,215],'fff5c3')
streak([124,206,129,210,129,218,126,225,120,232,119,237],'ffedcb')
streak([125,224,117,233,115,239,115,245,120,255,119,260,115,265],'fff2d8')
streak([111,218,106,226,103,235,103,244,108,253,108,258,103,263,96,266],'ff9968')
streak([112,232,111,241,114,248,114,253],'ff5793')
streak([90,239,91,251,87,259,71,272,69,280],'37c3ce')
streak([80,266,76,269,74,276,75,281,79,284],'42dcba')
streak([78,219,71,230,67,244,58,253,50,259],'7335b3')
streak([83,234,83,245,80,251,75,255,68,258],'7ea4ff')
streak([95,215,90,218,83,228,82,232],'6ff9ff')
streak([98,238,98,251,95,259,89,264,82,266],'ffd56b')
streak([101,223,101,228,99,234,99,240],'f77c62')
streak([90,272,85,276,82,284,83,292],'ff9c46')
streak([88,210,85,214,81,216],'817aff')
streak([76,226,70,244,61,255,54,259],'554cd0')
streak([86,227,87,234,85,243],'21b9e6')
streak([110,206,111,211,108,216],'ffb469')
streak([117,213,115,220,112,223],'ff93b6')
for x,y,c in [(81,228,'84f5ff'),(68,258,'d5fafd'),(121,208,'fff9e3'),(118,252,'ffffff'),(97,260,'fff3ae'),(114,267,'ffd1ab')]:sparkle(x,y,c)
# Fabric creases
poly([(21,241),(60,223),(66,226),(44,231)],'ff8c96')
poly([(32,240),(67,230),(66,238)],'df254f')
lin((52,236,60,233),'fe685e')
# Winged helmet
poly([(124,263),(132,260),(139,266),(143,272),(135,278),(123,280),(117,287)],'24264f')
poly([(121,276),(131,265),(137,270),(133,277),(123,283),(118,287)],'44498d')
lin((130,261,130,268,124,275),'aaa2ff')
poly([(149,270),(173,245),(159,269)],'ffca54')
poly([(150,270),(170,248),(173,245),(162,263)],'ffca54')
lin((132,251,150,270,173,245),'ffffcf')
lin((151,270,160,266,166,257),'ff9753')
lin((168,253,173,245),'ffdd75')
lin((165,254,173,245),'fffca2')
lin((161,269,169,273),'ff9276')
lin((162,268,169,272),'ffdf92')
lin((144,281,156,290,165,279),'77fbee')
lin((146,281,163,279),'d3ffff')
rect(157,281,4,1,'ffffff')
rect(157,290,5,1,'305c80')
poly([(136,293),(144,285),(154,292),(161,286),(161,295),(131,295)],'1f1a43')
lin((144,285,156,292,161,287),'314576')
lin((162,284,162,295),'5664a2')
rect(132,281,6,5,'f59548')
rect(132,281,6,3,'ffde76')
rect(132,281,2,2,'fff6ba')
rect(136,285,2,1,'ffdf85')
rect(126,296,36,1,'ff9277')
rect(126,301,36,1,'c42758')
rect(150,297,10,1,'ffc98c')
sparkle(161,279,'e5fff9')
# Boots catching the water light
for i in (0,30):
    rect(84+i,296,2,14,'312d60')
    poly([(85+i,306),(87+i,300),(90+i,303),(95+i,303),(98+i,308),(89+i,308)],'1f1c41')
    rect(86+i,296,5,1,'cffff6')
    rect(87+i,297,1,5,'8af9ff')
    rect(86+i,301,5,2,'219bad')
    rect(84+i,311,18,1,'ffda8b')
    rect(85+i,313,17,1,'f6864c')
    rect(97+i,309,4,1,'7757a5')
    lin((99+i,306,101+i,308),'e88281')
# extra mint fragments passing behind the sun
for x,y in [(219,157),(235,151),(253,144),(273,137)]:
    lin((x-1,y+1,x+1,y-1),'37cec8',2);dot(x-1,y-1,'e9ffff')

# The cartridge font and title screen colors.
glyphs = {
    'A': [14, 17, 17, 31, 17, 17, 17],
    'S': [14, 17, 16, 14, 1, 17, 14],
    'T': [31, 4, 4, 4, 4, 4, 4],
    'R': [30, 17, 17, 30, 20, 18, 17],
    ' ': [0, 0, 0, 0, 0, 0, 0],
    '6': [6, 8, 16, 30, 17, 17, 14],
    '4': [2, 6, 10, 18, 31, 2, 2],
}

def title(y, color=None):
    wordmark = 'ASTRA 64'
    x = (S - len(wordmark) * 35 + 10) // 2
    for ch in wordmark:
        for row, mask in enumerate(glyphs[ch]):
            if ch.isdigit():
                tint = 'ffcb54' if row > 2 else 'ffdf78'
            else:
                tint = 'c1edff' if row > 4 else 'e0ffec'
            for k in range(5):
                if mask & (16 >> k):
                    rect(x + k * 5, y + row * 5, 5, 5, color or tint)
        x += 35


profile = ImageCms.ImageCmsProfile(ImageCms.createProfile('sRGB')).tobytes()

def export():
    return im.resize((3000, 3000), Image.Resampling.NEAREST)


export().save(artwork / 'Astra-64-Textless.png', icc_profile=profile)
title(37, '090e27')
title(35, '564584')
title(32)
cover = export()
cover.save(artwork / 'Astra-64.png', icc_profile=profile)
cover.save(album / 'cover.jpg', quality=96, subsampling=0, optimize=True, icc_profile=profile)
