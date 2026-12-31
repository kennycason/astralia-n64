"""Drift, an eight-bar 128.57 BPM loop for Astra 64's title and ending."""
from math import exp, pi, sin, tanh, tau
from pathlib import Path
from random import Random
import struct
import wave

RATE = 22050
BEAT = 28 * RATE // 60
BAR = 4 * BEAT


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
            note(band, step(0), BAR/RATE+.04, .042,
                 lambda t: sin(w*t+.32*sin(9*t))+.58*sin(w*1.004*t), .095)
            for col in (2, 6, 10, 14):
                note(band, step(col), .16, .094,
                     lambda t: sin(w*t+.78*exp(-18*t)*sin(3*w*t))*exp(-8*t))

        for col in (2,6,10,14):
            w = tau*hz(bass)
            note(band, step(col), .22, .48, lambda t: (tanh(1.98*sin(w*t) +
                 .73*sin(2*w*t)+.76*exp(-16*t)*sin(5*w*t))+.32*sin(2*w*t))*exp(-2.1*t))
        for col in (3,11,15):
            w = tau*hz(bass+(19 if col == 15 else 12))
            note(band, step(col), .11, .19, lambda t:
                 (sin(w*t)+.6*sin(3*w*t)+.26*sin(4*w*t))*exp(-18*t))

        for col, key in calls[bar]:
            w = tau*hz(key)
            note(lead, step(col), .41, .205, lambda t:
                 (sin(w*t+.085*sin(33*t)+.5*exp(-18*t)*sin(w*2*t)) +
                  .5*sin(w*1.003*t)+.25*sin(w*.5*t))*exp(-6*t))

        # Score.kt keeps the live kick on the common clock across menus.
        for col in (4,12):
            note(drums,step(col),.19,.40,lambda t:
                 (.51*sin(tau*189*t)+rng.uniform(-1,1))*exp(-17*t))
        for col in range(1,16,2):
            note(drums,step(col+.09),.05,.045,lambda t:rng.uniform(-1,1)*exp(-63*t),.001)
        for col in (2,6,10,14):
            note(drums,step(col),.14,.33,lambda t:rng.uniform(-1,1)*exp(-25*t),.001)

    # Wrap the dotted-eighth delay through the loop. Duck the chords and
    # bass under each kick before the final gentle saturation.
    data = bytearray()
    for i in range(size):
        # Start ducking 6 ms before the kick, including the wrap to bar
        # one. An instantaneous gain change clicks on sustained notes.
        phase = i % BEAT
        attack = max(0., 1-(BEAT-phase)/(.006*RATE))
        pulse = 1-.73*max(exp(-17*phase/RATE), sin(.5*pi*attack)**2)
        hook = lead[i]+.32*lead[i-round(3*BEAT/4)]+.14*lead[i-round(3*BEAT/2)]
        # The same treble roll-off as the live kit, wrapped through bar one.
        kit = .15*drums[i-1]+.70*drums[i]+.15*drums[(i+1)%size]
        value = tanh(1.54*(kit+pulse*(band[i]+hook)))
        data.extend(struct.pack("<h",round(30900*value)))
    with wave.open(str(Path(__file__).resolve().parents[1]/"assets/drift.wav"), "wb") as out:
        out.setparams((1,2,RATE,0,"NONE","not compressed"))
        out.writeframes(data)


if __name__ == "__main__":
    build()
