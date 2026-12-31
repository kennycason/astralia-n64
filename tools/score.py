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


def render(name, seconds, instrument, *, percussion=False):
    count = round(seconds * RATE / 2) * 2
    samples = []
    for i in range(count):
        t = i / RATE
        sample = instrument(t, i / count)
        samples.append(round(29400 * math.tanh(sample)))
    if percussion:
        # Tame the top octave of the noise attacks. This leaves headroom
        # between samples when a clap overlaps a kick and the host resamples.
        samples = [round(.15*a+.70*b+.15*c) for a,b,c in
                   zip([0]+samples, samples, samples[1:]+[0])]
    data = struct.pack(f"<{count}h", *samples)
    with wave.open(str(OUT / (name + ".wav")), "wb") as out:
        out.setparams((1, 2, RATE, 0, "NONE", "not compressed"))
        out.writeframes(data)
    return len(data)


def pad(chord):
    # Half-second loops. Snap every partial and modulation rate to an
    # even number of cycles per second, including the detuned upper voice.
    root, fifth, third, color = chord
    tones = [round(x/2)*2 for x in (root*2, fifth*2, third*2, color)]

    def electric(t, u):
        # The bank needs even sample counts. Use the exact loop fraction
        # to avoid losing one sample of phase at the seam at 22050 Hz.
        t = u / 2
        drift = .024*sine(2*t)
        cloud = 0.
        for i, hz in enumerate(tones):
            phase = hz*t+(-1 if i%2 else 1)*drift
            cloud += .21*sine(phase) + .069*sine(2*phase) + .035*sine(3*phase)
        shimmer = sine((tones[2]+2)*t) + sine((tones[3]*2-2)*t)
        return cloud + (.074+.036*sine(4*t))*shimmer
    return electric


def rolling_bass(root):
    # Separate one-shot for each root. The short filter decay, quiet hat
    # and second sixteenth all fit in one voice between the kicks.
    rng = Random(730+root)
    previous = 0.

    def sound(t, u):
        nonlocal previous
        noise = rng.uniform(-1,1)
        hat = (noise-previous)*math.exp(-19*t)
        previous = noise
        second = max(0., t-7/60)
        attack = math.exp(-31*t)+.65*math.exp(-42*second)*min(1.,second*400)
        phase = root*t+.075*(1-math.exp(-75*t))
        sub = sine(phase)
        edge = .48*sine(2*phase)+.29*sine(3*phase)+.16*sine(5*phase)
        sweep = sine(4*phase+.22*attack*sine(2*phase))
        growl = math.tanh(1.85*(sub+.65*edge+attack*(edge+.52*sweep)))
        env = min(1.,t*450,(1-u)*6)*(.77+.29*attack)
        # Keep the octave audible on speakers that roll off below 100 Hz.
        return env*(.74*growl+.42*sub+.34*sine(2*phase)+.65*hat)
    return sound


def voice(midi, glass):
    # Two detuned saws with a resonant attack and a sixteenth echo.
    hz = 440 * 2 ** ((midi-69)/12)

    def key(t):
        if t <= 0:
            return 0
        p = hz*t+.012*sine(5*t)
        opening = math.exp(-17*t)
        edge = sum(sine(h*p)/h for h in range(2,10))
        core = sine(p)+.55*sine(1.005*p)+.23*sine(p/2)
        ring = sine((4 if glass else 3)*p+.34*opening*sine(2*p))
        return (1-math.exp(-420*t))*math.exp(-9*t)*(
            .62*core + (.25+.91*opening)*edge + .55*opening*ring)
    return lambda t,u: (key(t)+.28*key(t-7/60))*min(1,(1-u)*8)


def hit(kind):
    rng = Random(814+kind)
    air = 0.

    def sound(t,u):
        nonlocal air
        noise = rng.uniform(-1,1)
        air += .56*(noise-air)
        fizz = noise-air
        gate = min(1,t*1100,(1-u)*10)
        if kind == 0:
            # Pitch falls into a sustained low A with a clipped midrange
            # transient that survives a small TV speaker.
            phase = 54*t+2.55*(1-math.exp(-51*t))+.34*(1-math.exp(-500*t))
            body = 2.42*sine(phase)*math.exp(-8*t)
            body += .77*sine(2*phase)*math.exp(-12*t)+.72*fizz*math.exp(-135*t)
        elif kind == 1:
            clap = math.exp(-22*t)+.76*math.exp(-155*abs(t-.011))+.82*math.exp(-172*abs(t-.024))
            body = (1.24*air+.60*fizz)*clap+.53*sine(186*t+.36*(1-math.exp(-73*t)))*math.exp(-28*t)
        else:
            body = (1.16*fizz+.15*sine(5261*t)+.13*sine(6757*t))*math.exp(-21*t)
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
    size = sum(render(f"pad{i}", .5, pad(notes)) for i, notes in enumerate(chords))
    for i, chord in enumerate(chords):
        size += render(f"bass{i}", .22, rolling_bass(chord[0]), percussion=True)
    for i, midi in enumerate([50,53,55,57,60,62,64,65,67,69,70,72]):
        size += render(f"key{i}", .26, voice(midi, i > 5))
    for i, length in enumerate([.31,.19,.14]):
        size += render(f"drum{i}", length, hit(i), percussion=True)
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
