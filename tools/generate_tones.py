"""Generate original offline alarm sounds, using only Python's standard library."""
import math
import struct
import wave
from pathlib import Path

RATE = 22050
DURATION = 4.0
OUT = Path(__file__).resolve().parents[1] / 'app/src/main/res/raw'

def note(t, freq, duration, attack=.018, decay=.12, harmonics=(1.,), tail=.09):
    if not 0 <= t < duration:
        return 0.
    envelope = min(1., t / attack, (duration - t) / tail) * math.exp(-decay * t)
    return envelope * sum(a * math.sin(2 * math.pi * freq * (i+1) * t) for i,a in enumerate(harmonics))

def soft(t):
    notes = [(0.,392),(.72,493.88),(1.44,587.33),(2.16,493.88),(2.88,659.25)]
    return sum(note(t-start, f,.94,attack=.13,decay=1.6,harmonics=(1.,.15),tail=.25) for start,f in notes)

def bells(t):
    notes = [(0.,523.25),(.55,659.25),(1.1,783.99),(2.,659.25),(2.55,523.25)]
    return sum(note(t-start,f,1.05,attack=.009,decay=3.0,harmonics=(1.,.25,.12),tail=.20) for start,f in notes)

def digital(t):
    return sum(note(t-start,f,.19,attack=.012,decay=.15,harmonics=(1.,.18),tail=.025) for start,f in [(0.,880),(.28,880),(.56,1174.66),(1.5,880),(1.78,880),(2.06,1174.66),(3.,988),(3.28,1174.66)])

def strong(t):
    return sum(note(t-start,f,.35,attack=.018,decay=.20,harmonics=(1.,.48,.20,.10),tail=.04) for start,f in [(0.,740),(.43,988),(.86,740),(1.29,988),(2.,740),(2.43,988),(2.86,740),(3.29,988)])

for name, fn, level in [('soft',soft,.48),('bells',bells,.62),('digital',digital,.74),('strong',strong,.82)]:
    values = [fn(i/RATE) for i in range(int(RATE*DURATION))]
    peak = max(abs(x) for x in values)
    data = b''.join(struct.pack('<h',round(x/peak*level*32767)) for x in values)
    with wave.open(str(OUT / ('wake_'+name+'.wav')),'wb') as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(RATE); f.writeframes(data)
