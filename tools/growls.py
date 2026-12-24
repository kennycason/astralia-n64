"""Render the six guardian entrances as mono PCM for the N64 mixer."""
import math
import random
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets" / "score"

# Duration, low register, pitch fall, flutter, open and closed throat resonances.
VOICES = (
    (1.02, 63, 43,  9, 610, 295),  # Lantern: a single breath and an ember whine
    (1.16, 50, 32,  5, 380, 205),  # Tidemother: a submerged double swell
    (0.88, 75, 61, 18, 760, 340),  # Stag: short, rough snort
    (1.42, 43, 36,  7, 460, 180),  # Iris: three throats beating against one another
    (1.08, 58, 25, 14, 530, 255),  # Mycelium: clustered, rasping pulses
    (1.28, 54, 21,  6, 415, 225),  # Warden: cracked bronze ringing behind the voice
)


def render(zone, voice):
    seconds, low, fall, flutter, opening, closing = voice
    count = round(seconds * RATE / 2) * 2
    rng = random.Random(417 + zone)
    phase = noise = breath = previous = ring = delay = 0.
    data = []
    for i in range(count):
        t = i / RATE
        u = i / (count-1)
        pulse = math.sin(math.tau * (flutter*t + .22*math.sin(11*t)))
        noise += .09*(rng.uniform(-1, 1)-noise)
        breath += .025*(noise-breath)
        pitch = low + fall*math.exp(-4*u) + 7*math.sin(5*u) + 3*pulse + 75*breath
        phase += math.tau * pitch / RATE
        # A rough glottal pulse excites a resonant cavity. Move the
        # resonance independently of pitch as the mouth closes.
        grain = math.tanh(2.7*math.sin(phase + .42*math.sin(phase*.49)))
        source = grain - previous + .3*(noise-breath)
        previous = grain
        throat = closing + (opening-closing)*(1-u)**2 + 29*pulse
        ring, delay = 1.947*math.cos(math.tau*throat/RATE)*ring - .948*delay + .09*source, ring
        value = .38*grain + .6*math.tanh(ring) + .3*math.sin(phase*.503)
        env = min(1.,t*10)**2 * min(1.,(1-u)*1.65)**1.7 * (.81+.16*pulse)
        if zone == 0:
            value += .18*math.sin(phase*3.04+.8*math.sin(28*t))
        elif zone == 1:
            env *= .68-.32*math.cos(5*math.pi*u)
            value += .28*math.sin(phase*1.47+1.6*pulse)
        elif zone == 2:
            value = math.tanh(2*value+2.6*noise)
            env *= math.exp(-1.2*u)
        elif zone == 3:
            value += .46*math.sin(phase*.78+1.4*pulse) + .4*math.sin(phase*1.52-1.8*pulse)
        elif zone == 4:
            env *= .6+.4*math.sin(25*t+2*pulse)
            value += 2.3*noise
        else:
            value += .19*math.sin(1382*t)+.16*math.sin(1408*t)+.12*math.sin(3011*t)
        data.append(env*value)
    gain = 23500 / max(map(abs, data))
    with wave.open(str(OUT/f"growl{zone}.wav"), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        out.writeframes(b"".join(struct.pack("<h", round(gain*x)) for x in data))
    return count*2


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    print(sum(render(z, v) for z, v in enumerate(VOICES)), "resident PCM bytes")
