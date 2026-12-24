"""Build Astralia's original rig, keyframes and the original mono soundtrack. Python 3 only."""
import json
import math
import struct
import sys
import wave
import resonance
from pathlib import Path

assets = Path(__file__).resolve().parents[1] / "assets"
assets.mkdir(exist_ok=True)
nodes, origins, parts = [], [], {}


def bone(name, parent, x, y, z):
    pos = (x, y, z)
    if parent is not None:
        nodes[parent].setdefault("children", []).append(len(nodes))
        local = [a - b for a, b in zip(pos, origins[parent])]
    else:
        local = list(pos)
    nodes.append(dict(name=name, translation=local))
    origins.append(pos)
    return len(nodes) - 1


def face(rgb, joint, points):
    # Keep vertices indexed per material and bone.
    lookup, indices = parts.setdefault(rgb, ({}, []))
    ids = [lookup.setdefault((joint, v), len(lookup)) for v in points]
    for i in range(1, len(ids)-1):
        indices.extend((ids[0], ids[i], ids[i+1]))


def hull(joint, width, color, edge, *profile):
    # Profile coordinates in Y,Z. X gives the part depth.
    x = origins[joint][0]
    left, right = [[(x+s*width, y, z) for y, z in profile] for s in (-1, 1)]
    face(color, joint, left)
    face(color, joint, right[::-1])
    for i in range(len(profile)):
        face(edge, joint, (left[i-1], right[i-1], right[i], left[i]))


def plate(joint, width, color, *profile):
    # Flat inlays and flared lames on both sides of the armor. Keep the
    # silhouette symmetric when the pilot turns toward the other camera side.
    for sign in (-1, 1):
        x = origins[joint][0] + sign*width
        face(color, joint, [(x, y, z) for y, z in profile])


ink, mail, indigo, steel = 0x100e29, 0x242044, 0x393778, 0x777bdb
gold, pearl, arc, red, silk = 0xffbe45, 0xffed99, 0x56ffe1, 0xce1951, 0xff4943
lacquer, armor, light = 0x4a3669, 0x8d70b5, 0xc7b8eb
root = bone("Hips", None, 0, 0, 0)
torso = bone("Spine", root, 0, 0, 0)
head = bone("Head", torso, 0, 9, 0)
scarf = bone("Streamers", torso, 0, 9, -4)
# A lacquered cuirass, split hip guards and the scabbard under the sash.
hull(root, 4, ink, mail, (-4,-4), (2,-4), (2,4), (-4,4))
hull(torso, 4, indigo, ink, (0,-3), (8,-5), (10,2), (7,5), (1,3))
plate(torso, 5, arc, (6,1), (9,2), (7,5), (5,4))
plate(torso, 5.4, lacquer, (9,-5), (11,2), (8,6), (3,2), (3,-4))
plate(torso, 5.6, armor, (9,-3), (10,2), (8,5), (7,1), (7,-3))
plate(torso, 6, light, (9,-3), (10,2), (8,5), (8,2))
plate(torso, 6, arc, (5,1), (5,4), (4,3), (4,1))
hull(root, 5, mail, ink, (0,-3), (0,1), (7,-17), (7,-23))
plate(root, 7, arc, (1,-4), (2,-4), (8,-23), (6,-21))
plate(root, 6, gold, (5,-3), (4,-5), (-2,-2), (-2,0))
plate(root, 6, ink, (1,-4), (3,-4), (6,7), (4,7))
plate(root, 6.7, gold, (4,6), (6,6), (6,8), (4,8))
hull(root, 6, red, silk, (-1,-5), (2,-5), (2,4), (0,5))
plate(root, 7, gold, (0,-2), (2,-2), (2,1), (0,1))
# Overlapping skirt plates silhouette the hips above the narrower boots.
plate(root, 7.2, lacquer, (-2,-5), (-2,4), (-9,6), (-9,-6))
for i in range(3):
    y = -2-2*i
    plate(root, 7.5+i/8, armor, (y,-6), (y,4+i/2), (y-1.25,5+i/2), (y-1.25,-6))
plate(root, 8, gold, (-7,-6), (-7,5), (-8,5), (-8,-6))
# Kabuto with a swept brim, two gold prongs and a continuous light slit.
hull(head, 5, ink, mail, (9,-5), (15,-6), (19,-3), (19,2), (16,6), (11,5), (9,3))
plate(head, 6, indigo, (10,-8), (16,-5), (19,-3), (20,1), (17,5), (15,1), (10,-2))
plate(head, 7, steel, (14,-5), (19,-3), (20,1), (18,-1))
plate(head, 7, mail, (15,-6), (17,5), (16,9), (14,0))
plate(head, 7, pearl, (17,3), (19,3), (25,-4), (20,0))
plate(head, 7, gold, (14,-5), (15,-2), (12,-2), (12,-5))
plate(head, 8, ink, (17,-6), (16,6), (14,11), (13,6), (15,-7))
plate(head, 9, light, (18,-5), (17,6), (15,11), (16,6))
plate(head, 9, arc, (13,0), (14,8), (12,7), (11,3))
plate(head, 7.6, armor, (13,-7), (13,-2), (9,-2), (8,-9))
plate(head, 8, gold, (10,-8), (10,-2), (9,-2), (9,-9))
plate(head, 8, steel, (11,3), (12,7), (9,6), (8,3))
plate(head, 9, gold, (17,3), (19,6), (21,9), (27,11), (22,5), (19,3))
plate(head, 10, pearl, (17,3), (20,2), (19,5))
# Forked vermilion scarf. Its pivot sits under the neck guard.
hull(head, 6, silk, red, (8,-5), (11,-6), (10,5), (8,4))
plate(scarf, 2, red, (8,-3), (10,-5), (7,-17), (3,-25), (3,-17))
plate(scarf, 3, silk, (9,-3), (12,-5), (14,-14), (10,-16))
plate(scarf, 3, silk, (10,-16), (14,-14), (13,-21), (9,-28))
plate(scarf, 4, gold, (10,-23), (13,-19), (10,-21))
legs, arms = [], []
for s in (-1,1):
    name = "L" if s < 0 else "R"
    thigh = bone(name+" Thigh", root, s*2.5, -1, 0)
    shin = bone(name+" Calf", thigh, s*2.5, -9, 0)
    foot = bone(name+" Foot", shin, s*2.5, -16, 0)
    legs.append((thigh, shin, foot))
    hull(thigh, 2, mail, ink, (-1,-3), (0,3), (-10,2), (-10,-2))
    plate(thigh, 3, indigo, (0,-4), (-1,3), (-6,3), (-7,-5))
    plate(thigh, 4, steel, (-4,-4), (-3,3), (-4,3), (-5,-4))
    hull(shin, 2, ink, mail, (-8,-2), (-8,3), (-16,2), (-17,-1), (-11,-3))
    plate(shin, 3, steel, (-9,0), (-8,3), (-15,2), (-14,1))
    plate(shin, 3, arc, (-11,-2), (-10,0), (-14,0))
    hull(foot, 2, mail, ink, (-15,-2), (-16,1), (-18,5), (-19,5), (-19,-2))
    plate(foot, 3, gold, (-18,0), (-18,5), (-19,5), (-19,-2))
    arm = bone(name+" Shoulder", torso, s*5, 7, 0)
    hand = bone(name+" Elbow", arm, s*5, 1, 0)
    arms.append((arm,hand))
    hull(arm, 2, ink, mail, (8,-2), (9,2), (0,2), (0,-1))
    # The console bakes integer positions. Space the shoulder inlays a
    # whole unit above the shell so the gold cords survive quantization.
    plate(arm, 5, ink, (9,-7), (10,2), (7,5), (3,4), (2,-7))
    plate(arm, 6, light, (9,-6), (10,2), (8,4), (8,-4))
    plate(arm, 6, gold, (6,-6), (7,3), (6,4), (5,-6))
    plate(arm, 6, steel, (4,-6), (5,3), (4,4), (3,-6))
    plate(arm, 7, silk, (8,-4), (8,-2), (4,-2), (4,-4))
    hull(hand, 2, mail, ink, (3,-1), (3,5), (0,7), (-1,0))
    plate(hand, 3, steel, (3,-1), (4,4), (1,5), (1,2))
    hull(hand, 2.5, arc, pearl, (3,5), (3,7), (0,8), (-1,5))

blob, views, accessors = bytearray(), [], []


def attr(rows, kind, fmt="f", target=None, bounds=False):
    blob.extend(bytes(-len(blob) % 4))
    payload = b"".join(struct.pack("<"+fmt*len(row), *row) for row in rows)
    view = dict(buffer=0, byteOffset=len(blob), byteLength=len(payload))
    if target:
        view["target"] = target
    blob.extend(payload)
    spec = dict(bufferView=len(views), componentType={"f":5126, "H":5123, "B":5121}[fmt],
                count=len(rows), type=kind)
    if bounds:
        spec.update(min=list(map(min, zip(*rows))), max=list(map(max, zip(*rows))))
    views.append(view)
    accessors.append(spec)
    return len(accessors)-1


primitives, materials = [], []
for rgb, (lookup, indices) in parts.items():
    colors = [((rgb >> shift & 255) / 255)**2.2 for shift in (16,8,0)]
    attrs = dict(POSITION=attr([v for j,v in lookup], "VEC3", target=34962, bounds=True),
                 JOINTS_0=attr([(j,0,0,0) for j,v in lookup], "VEC4", "B", 34962),
                 WEIGHTS_0=attr([(1,0,0,0)]*len(lookup), "VEC4", target=34962))
    primitives.append(dict(attributes=attrs, indices=attr([(v,) for v in indices],"SCALAR","H",34963),
                           material=len(materials)))
    materials.append(dict(doubleSided=True, pbrMetallicRoughness=dict(baseColorFactor=colors+[1])))
bind = attr([(1,0,0,0, 0,1,0,0, 0,0,1,0, -x,-y,-z,1) for x,y,z in origins], "MAT4")
animations = []


def pose(drop, lean, front, rear, reach=0, swing=-25, trail=0, tilt=0):
    # Upper-leg angles are relative to the pelvis. Lower-leg angles are relative to the knee.
    angles = {torso:lean, head:-lean+tilt, scarf:trail-lean}
    for (hip,knee,ankle), (a,b) in zip(legs,(front,rear)):
        angles.update({hip:a, knee:b, ankle:-a-b})
    for (shoulder, elbow), angle in zip(arms,(reach,swing)):
        angles[shoulder] = angle - lean
        angles[elbow] = -angle + (0 if reach == -54 else 44)
    return (drop,angles)


def clip(name, frames, step=False):
    times = attr([(i/16,) for i in range(len(frames))],"SCALAR",bounds=True)
    channels, samplers = [], []

    def channel(node,path,values):
        channels.append(dict(sampler=len(samplers), target=dict(node=node,path=path)))
        samplers.append(dict(input=times, output=attr(values,"VEC3" if path=="translation" else "VEC4"),
                             interpolation="STEP" if step else "LINEAR"))

    channel(root,"translation",[(0,-d,0) for d,a in frames])
    for j in range(1,len(nodes)):
        rad = [math.radians(a[j])/2 for d,a in frames]
        channel(j,"rotation",[(math.sin(t),0,0,math.cos(t)) for t in rad])
    animations.append(dict(name=name, samplers=samplers, channels=channels))


clip("Stances", [
    pose(1,4,(-27,20),(14,13),-24,14,-9),
    pose(0,6,(-68,86),(16,38),-28,34,-28,-8),
    pose(0,-6,(-25,38),(16,48),-20,43,42,7),
    pose(3,32,(-105,140),(-70,130),-18,-40,45,28),
    pose(13,14,(-83,120),(-33,128),-24,5,0),
    pose(4,-18,(-44,24),(2,36),-35,40,2),
    pose(6,22,(-62,85),(-10,68),-16,45,-5,16),
    pose(1,5,(-34,24),(14,15),-54,-44,5)
], True)
clip("Glide", [pose(14,-35,(-78,10),(-87,119),-34,25,3,12),
               pose(14,-35,(-78,10),(-87,119),-34,25,3,12)], True)
for sprint in (False,True):
    frames=[]
    for i in range(9):
        phase=i*math.pi/4
        swing=math.cos(phase)
        amount=45 if sprint else 29
        bend=74 if sprint else 44
        def leg(s):
            lift=max(0,math.sin(phase)*s)
            return (-amount*swing*s - 10 - lift*20, 10 + lift*bend)
        frames.append(pose(1.5 + math.cos(2*phase), 19 if sprint else 9, leg(1), leg(-1),
                           -20+25*swing, -5-45*swing, 4*math.cos(phase*2)))
    clip("Sprint" if sprint else "Stride",frames)

nodes.append(dict(mesh=0,skin=0))
model=dict(asset=dict(version="2.0",generator="Astralia"), scene=0, scenes=[dict(nodes=[root,len(nodes)-1])],
           nodes=nodes, meshes=[dict(primitives=primitives)], materials=materials,
           skins=[dict(joints=list(range(len(origins))),skeleton=root,inverseBindMatrices=bind)],
           animations=animations, buffers=[dict(byteLength=len(blob))], bufferViews=views, accessors=accessors)


def chunk(tag,raw,pad):
    raw += pad * (-len(raw)%4)
    return struct.pack("<I4s",len(raw),tag) + raw


payload = chunk(b"JSON",json.dumps(model,separators=(",",":")).encode(),b" ") + chunk(b"BIN\0",blob,b"\0")
(assets/"astralia.glb").write_bytes(struct.pack("<4sII",b"glTF",2,12+len(payload))+payload)
if "--model-only" in sys.argv:
    sys.exit(0)


def cue(name, notes):
    with wave.open(str(assets/(name+".wav")),"wb") as out:
        out.setparams((1,2,22050,0,"NONE","not compressed"))
        samples=bytearray()
        for start,end,ms in notes:
            phase=0
            count=int(22.05*ms)
            for i in range(count):
                u=i/count
                phase += math.tau*(start+(end-start)*u)/22050
                level=min(1,i/30)*(1-u)**1.4
                samples.extend(struct.pack("<h",int(21000*level*(math.sin(phase)+0.22*math.sin(2*phase)))))
        out.writeframes(samples)


resonance.build()
cue("spring",[(152,330,170)])
# A low, padded thump. The fundamental slides from 180 Hz to 66 Hz.
cue("pulse",[(180,66,112)])
cue("cell",[(294,294,110),(440,440,155)])
cue("open",[(147,147,110),(220,220,105),(294,294,120),(440,440,330)])
cue("bank",[(98,294,310)])
cue("launch",[(262,45,360)])
cue("hurt",[(114,44,185)])

# Sixteen seconds at 90 BPM. All voices decay within a beat or wrap at integral
# cycles. Delay taps wrap around the track, keeping the loop free of hard cuts.
rate = 22050
length = 16 * rate
beat = length // 24
bass = (55, 49, 44, 49)
line = (220, 330, 392, 247, 196, 294, 370, 330, 175, 262, 330, 392, 196, 294, 220, 247)
signal = []
def tone(f, t):
    return math.sin(math.tau*f*t)
for i in range(length):
    t = i / rate
    u = (i % beat) / rate
    section = i // (beat*6)
    root = bass[section]
    slow = (i % (beat*6)) / (beat*6)
    chord = (tone(root,t) + .55*tone(root*2+1,t) + .39*tone(3*root,t)) * math.sin(math.pi*slow)**2
    n = i // (beat*3//2)
    v = (i % (beat*3//2)) / rate
    pluck = (tone(line[n],v)+.26*tone(line[n]*1.5,v))*min(1,v*60)*math.exp(-5*v)*(1-v)
    kick = math.sin(math.tau*(47*u+1.8*(1-math.exp(-31*u))))*math.exp(-12*u)
    pad = tone(110,t+.002*tone(.125,t)) + .6*tone(165,t+.003*tone(.25,t))
    signal.append(.24*chord+.16*pluck+.09*pad+.25*kick)
with wave.open(str(assets/"drift.wav"),"wb") as out:
    out.setparams((1,2,rate,0,"NONE","not compressed"))
    samples = bytearray()
    for i,s in enumerate(signal):
        s += .26*signal[i-beat*3//4]+.15*signal[i-beat*3//2]
        samples.extend(struct.pack("<h",max(-32767,min(32767,round(s*24600)))))
    out.writeframes(samples)
