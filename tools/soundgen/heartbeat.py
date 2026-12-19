"""Synthesizes the low-health heartbeat (original sound, two low thumps).

python3 tools/soundgen/heartbeat.py && ffmpeg -y -i /tmp/heartbeat.wav -c:a libvorbis -q:a 4 \
    src/main/resources/assets/the_zone/sounds/hud/heartbeat.ogg
"""
import math
import struct
import wave

SR = 22050


def main(out="/tmp/heartbeat.wav"):
    n = int(SR * 0.7)
    data = []
    for i in range(n):
        t = i / SR
        v = 0.0
        for start, amp, f in ((0.0, 1.0, 55), (0.22, 0.7, 48)):
            dt = t - start
            if 0 <= dt < 0.16:
                env = math.sin(math.pi * dt / 0.16) ** 2 * math.exp(-dt * 12)
                v += amp * env * (math.sin(2 * math.pi * f * dt) + 0.35 * math.sin(2 * math.pi * f * 2.1 * dt))
        data.append(int(max(-1.0, min(1.0, v * 0.9)) * 32767))
    with wave.open(out, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", x) for x in data))


if __name__ == "__main__":
    main()
