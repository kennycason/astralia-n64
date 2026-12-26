"""Render the shared instrument bank for Score.kt. No dependencies or title assets."""
import math
import struct
import wave
from pathlib import Path

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets" / "score"


def sine(cycles):
    return math.sin(math.tau * cycles)


def render(name, seconds, instrument):
    count = round(seconds * RATE / 2) * 2
    data = bytearray()
    for i in range(count):
        t = i / RATE
        sample = instrument(t, i / count)
        data.extend(struct.pack("<h", round(28000 * sample)))
    with wave.open(str(OUT / (name + ".wav")), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        out.writeframes(data)
    return len(data)


def pad(chord):
    # All oscillators wrap at exactly one second. The small moving fifth
    # gives the sustained harmony some air between changes of chord.
    a, b, c, d = chord
    return lambda t, u: (.34*sine(a*t) + .22*sine(2*a*t) + .15*sine(b*t) +
                         .14*sine(c*t + .012*sine(t)) + .09*sine(d*t) +
                         .04*sine((b+1)*t))


def voice(midi, glass):
    hz = 440 * 2 ** ((midi-69)/12)
    def pluck(t, u):
        env = (1-math.exp(-115*t)) * (1-u)**1.2
        phase = hz*t + .013*sine(4*t)
        return env * (.70*sine(phase) + .15*sine(phase*1.002) +
                      .13*sine(phase*(2.72 if glass else 2))*math.exp(-9*t))
    return pluck


def hit(root, bend, rate):
    return lambda t, u: (1-math.exp(-280*t)) * (1-u)**2.8 * (
        .75*sine(root*t + bend*(1-math.exp(-rate*t))) + .14*sine(2*root*t))


def accent(zone, semitones=0):
    # A shared fifth (D/A) connects the districts. Shape the attack and
    # overtones for each room, keeping each voice short enough for the mixer.
    ratio = 2 ** (semitones / 12)
    def sound(t, u):
        # Keep the decay independent of pitch, especially the low log drum.
        env = (1-math.exp(-360*t)) * (1-u)**(1.4 if semitones else 2)
        t *= ratio
        if zone == 0:  # Plucked lute with a sharp attack.
            p = 440*t + .09*(1-math.exp(-45*t))
            return env*(.55*sine(p)+.2*sine(2*p)+.16*sine(3*p)*math.exp(-20*t))
        if zone == 1:  # A water drop bends into A.
            return env*.85*sine(440*t-4*(1-math.exp(-60*t)))
        if zone == 2:  # Anvil.
            return env*(.42*sine(147*t)+.26*sine(563*t)+.19*sine(1181*t))
        if zone == 3:  # Saturated sub pulse.
            return env*.8*math.tanh(2.4*sine(73.4*t+.06*sine(147*t)))
        if zone == 4:  # Hollow log.
            return env**2*(.66*sine(294*t)+.28*sine(761*t))
        return env*(.51*sine(587*t)+.26*sine(590*t)+.12*sine(1506*t))
    return sound


def build():
    OUT.mkdir(exist_ok=True)
    # Dm9, Bbmaj7, Fmaj7, Cadd9, Gm9, Asus4 and Ebmaj7.
    chords = [(73,110,174,329), (58,87,146,220), (44,131,174,330),
              (65,98,165,294), (49,117,147,220), (55,82,147,196), (39,117,196,293)]
    size = sum(render(f"pad{i}", 1, pad(notes)) for i, notes in enumerate(chords))
    for i, midi in enumerate([50,53,55,57,60,62,64,65,67,69,70,72]):
        size += render(f"key{i}", .26, voice(midi, i > 5))
    for i, (length, freq, bend, speed) in enumerate([
            (.30,47,1.45,37), (.22,98,.45,55), (.26,66,2.95,19)]):
        size += render(f"drum{i}", length, hit(freq,bend,speed))
    for i, length in enumerate([.34,.21,.17,.32,.15,.47]):
        size += render(f"accent{i}", length, accent(i))
    # Each district gets a three-note call around its existing accent.
    # Lute and water use A as the middle note, the others use D.
    for i, (length, lo, hi) in enumerate([
            (.24, -7, 3), (.20, -2, 5), (.135, -5, 7),
            (.24, -7, 1), (.125, -5, 3), (.38, -5, 7)]):
        size += render(f"low{i}", length, accent(i, lo))
        size += render(f"high{i}", length, accent(i, hi))
    print(f"Score bank uses {size} resident PCM bytes")
    assert size < 675_000


if __name__ == "__main__":
    build()
