"""Render only the in-game accents. Leave the title track and Garden cues alone."""
import math
from pathlib import Path
import struct
import wave

RATE = 22050
ASSETS = Path(__file__).resolve().parents[1] / "assets"


def accent(name, seconds, voices):
    # Offset low voices with slow attacks. End each envelope at zero so a
    # one-shot can fall back into Drift without a sharp edge.
    data = []
    for i in range(round(seconds * RATE)):
        sample = 0.0
        for start, root, gain, slide in voices:
            t = i / RATE - start
            if t < 0:
                continue
            u = t / (seconds - start)
            envelope = (1 - math.exp(-62*t)) * (1-u)**1.7
            phase = math.tau * (root*t + slide * (1-math.exp(-8*t))/8)
            sample += gain * envelope * (math.sin(phase) + .105*math.sin(2*phase))
        data.append(sample)
    gain = 20900 / max(map(abs, data))
    with wave.open(str(ASSETS / (name+'.wav')), 'wb') as out:
        out.setparams((1, 2, RATE, 0, 'NONE', 'not compressed'))
        out.writeframes(b''.join(struct.pack('<h',round(s * gain)) for s in data))


def build():
    accent('dew', .31, [(0, 73.4, 1, 28), (.04, 146.8, .5, -4)])
    accent('bloom', .83, [(0, 73.4, 1, 15), (.09, 110, .64, 1),
                          (.20, 146.8, .55, -2), (.34, 164.8, .34, -3)])
    accent('passage', .72, [(0, 55, .9, 71), (.04, 82.4, .74, 40), (.19, 110, .36, -18)])
    accent('signal', 1.17, [(0, 55, 1, 9), (.13, 82.4, .76, -2), (.27, 110, .59, 1),
                            (.46, 164.8, .46, -3), (.67, 110, .35, .5)])


if __name__ == '__main__':
    build()
