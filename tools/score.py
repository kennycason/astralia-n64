"""Render the shared instrument bank for Score.kt. No dependencies or title assets."""
import math
import struct
from random import Random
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
        data.extend(struct.pack("<h", round(29400 * math.tanh(sample))))
    with wave.open(str(OUT / (name + ".wav")), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        out.writeframes(data)
    return len(data)


def pad(chord):
    # Integer-Hz oscillators and whole-cycle modulation give a seamless
    # one-second loop even as the sequencer changes tempo between districts.
    root, fifth, third, color = chord

    def electric(t, u):
        wobble = .021*sine(t)
        bass = sine(root*t + .07*sine(2*root*t)) + .42*sine(2*root*t)
        chord = (sine(2*fifth*t+wobble) + sine(2*third*t-wobble) +
                 .72*sine(color*t) + .38*sine((2*third+1)*t))
        shimmer = .25 + .072*sine(2*t) + .035*sine(3*t)
        return (.48+.105*sine(4*t))*bass + shimmer*chord + .085*sine(3*root*t+.1*sine(2*t))
    return electric


def voice(midi, glass):
    # A short FM attack, doubled an octave up, with one quiet delay tap.
    hz = 440 * 2 ** ((midi-69)/12)

    def key(t):
        if t <= 0:
            return 0
        phase = hz*t + .012*sine(5*t)
        bend = .18*math.exp(-26*t)*sine((3 if glass else 2)*phase)
        return (1-math.exp(-240*t))*math.exp(-6*t)*(
            1.13*sine(phase+bend) + .47*sine(2.005*phase) + .34*sine(phase/2))
    return lambda t,u: (key(t)+.27*key(t-.147))*min(1,(1-u)*8)


def hit(kind):
    # One channel per kit hit. A delayed, quieter hat between eighths
    # keeps the groove moving while the other voices carry battle cues.
    rng = Random(814+kind)
    air = 0.

    def sound(t,u):
        nonlocal air
        noise = rng.uniform(-1,1)
        air += .56*(noise-air)
        fizz = noise-air
        gate = min(1,t*1000,(1-u)*10)
        if kind == 0:
            body = 1.95*sine(51*t+2.2*(1-math.exp(-44*t)))*math.exp(-12*t)
            body += .18*fizz*math.exp(-150*t)
        elif kind == 1:
            clap = math.exp(-21*t)+.65*math.exp(-130*abs(t-.014))
            body = .79*air*clap + .76*sine(182*t+.65*(1-math.exp(-73*t)))*math.exp(-21*t)
        else:
            body = (.66*fizz+.09*sine(5261*t)+.08*sine(6757*t))*math.exp(-23*t)
        if t > .113:
            body += .24*fizz*math.exp(-80*(t-.113))*min(1,(t-.113)*900)
        return body*gate
    return sound


def accent(zone, semitones=0):
    # A shared fifth (D/A) connects the districts. Shape the attack and
    # overtones for each room, keeping each voice short enough for the mixer.
    ratio = 2 ** (semitones / 12)
    def sound(t, u):
        # Keep the decay independent of pitch, especially the low log drum.
        env = 1.6*(1-math.exp(-300*t)) * (1-u)**(1.15 if semitones else 1.6)
        t *= ratio
        if zone == 0:  # Plucked lute with a sharp attack.
            p = 440*t + .09*(1-math.exp(-45*t)) + .085*sine(880*t)*math.exp(-25*t)
            return env*(.55*sine(p)+.2*sine(2*p)+.16*sine(3*p)*math.exp(-20*t))
        if zone == 1:  # A water drop bends into A.
            return env*(.82*sine(440*t-4*(1-math.exp(-60*t)))+.26*sine(881*t))
        if zone == 2:  # Anvil.
            return env*(.42*sine(147*t)+.26*sine(563*t)+.19*sine(1181*t))
        if zone == 3:  # Saturated sub pulse.
            return env*.8*math.tanh(2.4*sine(73.4*t+.06*sine(147*t)))
        if zone == 4:  # Hollow log.
            return env**2*(.66*sine(294*t)+.28*sine(761*t))
        return env*(.48*sine(587*t)+.25*sine(590*t)+.09*sine(1506*t)+.25*sine(293.5*t))
    return sound


def build():
    OUT.mkdir(exist_ok=True)
    # Dm9, Bbmaj7, Fmaj7, Cadd9, Gm9, Asus4 and Ebmaj7.
    chords = [(73,110,174,329), (58,87,146,220), (44,131,174,330),
              (65,98,165,294), (49,117,147,220), (55,82,147,196), (39,117,196,293)]
    size = sum(render(f"pad{i}", 1, pad(notes)) for i, notes in enumerate(chords))
    for i, midi in enumerate([50,53,55,57,60,62,64,65,67,69,70,72]):
        size += render(f"key{i}", .26, voice(midi, i > 5))
    for i, length in enumerate([.30,.22,.19]):
        size += render(f"drum{i}", length, hit(i))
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
