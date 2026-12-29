"""Drift, an eight-bar 120 BPM loop for Astralia's title and ending."""
from math import exp, pi, sin, tanh, tau
from pathlib import Path
from random import Random
import struct
import wave

RATE = 22050
BAR = 2 * RATE


def hz(note):
    return 440 * 2**((note-69)/12)


def build():
    # Dm9, G13, Cmaj9, Fmaj9, Bbmaj9, Am7, Gm9, A7. The short
    # pickup in bar eight resolves into the first beat of bar one.
    chords = [
        (38,53,60,64,69), (31,53,59,64,69), (36,52,59,62,67), (29,52,57,60,67),
        (34,53,57,60,65), (33,52,55,60,64), (31,50,57,58,65), (33,49,55,59,64)
    ]
    calls = [
        ((0,76),(3,77),(6,81),(10,72),(13,74)),
        ((2,71),(5,74),(7,76),(11,69)),
        ((0,67),(3,71),(6,74),(9,76),(12,79),(14,76)),
        ((3,72),(6,69),(10,67),(13,64)),
        ((0,65),(3,69),(6,72),(10,77),(13,76)),
        ((2,72),(5,71),(7,69),(11,64)),
        ((0,62),(3,65),(6,69),(9,70),(11,74),(14,77)),
        ((2,76),(5,73),(8,69),(12,64),(14,69),(15,73))
    ]
    size = BAR * len(chords)
    lead, band, drums = ([0.0]*size for _ in range(3))
    rng = Random(95)

    def note(track, start, seconds, amp, sound, attack=.004):
        count = round(seconds*RATE)
        for i in range(count):
            t = i/RATE
            gate = min(1., t/attack, (count-i)/(.018*RATE))
            track[(start+i)%size] += gate*amp*sound(t)

    for bar, (bass, *chord) in enumerate(chords):
        def step(column):
            return bar*BAR + round(column*BAR/16)

        for key in chord:
            w = tau*hz(key)
            note(band, step(0), 2.04, .042,
                 lambda t: sin(w*t+.32*sin(9*t))+.58*sin(w*1.004*t), .095)
            for col in (2, 7, 10, 14):
                note(band, step(col), .17, .081,
                     lambda t: sin(w*t+.78*exp(-18*t)*sin(3*w*t))*exp(-8*t))

        for col, offset, length in [(0,0,.28),(3,12,.11),(5,0,.23),(7,7,.10),
                                    (8,0,.20),(10,12,.21),(13,7,.12),(15,12,.10)]:
            w = tau*hz(bass+offset)
            note(band, step(col), length, .29, lambda t: tanh(1.25*sin(w*t) +
                 .49*sin(2*w*t)+.34*exp(-12*t)*sin(3*w*t))*exp(-2.3*t))

        for col, key in calls[bar]:
            w = tau*hz(key)
            note(lead, step(col), .41, .205, lambda t:
                 (sin(w*t+.085*sin(33*t)+.5*exp(-18*t)*sin(w*2*t)) +
                  .5*sin(w*1.003*t)+.25*sin(w*.5*t))*exp(-6*t))

        for col in range(0,16,4):
            note(drums,step(col),.26,.60,lambda t:
                 sin(tau*(51*t+2.2*(1-exp(-45*t))))*exp(-14*t),.001)
        for col in (4,12):
            note(drums,step(col),.19,.26,lambda t:
                 (.51*sin(tau*189*t)+rng.uniform(-1,1))*exp(-17*t))
        for col in range(1,16,2):
            note(drums,step(col+.09),.05,.045,lambda t:rng.uniform(-1,1)*exp(-63*t),.001)
        for col in (2,6,10,14):
            note(drums,step(col),.14,.105,lambda t:rng.uniform(-1,1)*exp(-25*t),.001)

    # Wrap the dotted-eighth delay through the loop. Duck the chords and
    # bass under each kick before the final gentle saturation.
    data = bytearray()
    for i in range(size):
        # Start ducking 6 ms before the kick, including the wrap to bar
        # one. An instantaneous gain change clicks on sustained notes.
        beat = BAR//4
        phase = i % beat
        attack = max(0., 1-(beat-phase)/(.006*RATE))
        pulse = 1-.73*max(exp(-17*phase/RATE), sin(.5*pi*attack)**2)
        hook = lead[i]+.32*lead[i-round(.375*RATE)]+.14*lead[i-round(.75*RATE)]
        value = tanh(1.54*(drums[i]+pulse*(band[i]+hook)))
        data.extend(struct.pack("<h",round(30900*value)))
    with wave.open(str(Path(__file__).resolve().parents[1]/"assets/drift.wav"), "wb") as out:
        out.setparams((1,2,RATE,0,"NONE","not compressed"))
        out.writeframes(data)


if __name__ == "__main__":
    build()
