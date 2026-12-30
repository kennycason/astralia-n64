"""Short, deterministic combat accents for Astra 64's mono N64 mixer."""
from math import exp, pi, sin, tanh, tau
from pathlib import Path
import random
import struct
import wave

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets" / "score"


def render(name, duration, pitch, fall, flutter):
    count = round(RATE * duration / 2) * 2
    rng = random.Random(name)
    phase = air = low = 0.
    samples = []
    for i in range(count):
        u = i / (count-1)
        t = i / RATE
        air += .38*(rng.uniform(-1, 1)-air)
        low += .12*(air-low)
        vibrato = sin(tau*flutter*t)
        phase += tau/RATE*(pitch+fall*(1-u)**3)*(1+.06*vibrato)
        envelope = min(1., t*480)**2 * (1-u)**1.5
        if name in ("tink", "thud"):
            # A fast pick attack followed by a hollow, falling knock.
            voice = sin(phase) + .55*sin(phase*2.28) + 3*(air-low)*exp(-24*t)
        elif name == "ward":
            voice = sin(phase)+.64*sin(phase*1.501)+.32*sin(phase*3.008)
        elif name == "vent":
            voice = 5*low + 2*air + .5*sin(phase)
            envelope *= min(1., t*55)
        else:
            # A pulsed, slightly detuned second throat. The knockout falls
            # quickly while attack calls swell before the mouth closes.
            grain = tanh(2.2*sin(phase+.46*sin(phase*2.04)))
            voice = grain + .54*sin(.505*phase) + .38*sin(3.1*phase) + 2.6*low
            envelope *= (.8+.2*vibrato)*min(1.,t*50)
            if name != "crumble":
                envelope *= sin(pi*u)
        samples.append(envelope*voice)
    scale = 21300/max(map(abs, samples))
    with wave.open(str(OUT/f"{name}.wav"), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        out.writeframes(b"".join(struct.pack("<h", round(scale*v)) for v in samples))
    return count*2


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True, parents=True)
    print(sum(render(*voice) for voice in (
        ("tink", .064, 362, 845, 0),
        ("thud", .091, 133, 505, 0),
        ("ward", .235, 705, 12, 0),
        ("vent", .185, 76, 210, 5),
        ("shriek", .176, 338, 290, 21),
        ("snarl", .221, 145, 182, 26),
        ("roar", .305, 89, 111, 14),
        ("crumble", .170, 68, 295, 32),
    )), "resident PCM bytes")
