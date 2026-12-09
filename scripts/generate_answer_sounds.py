#!/usr/bin/env python3
"""Generate the two short, local answer sounds used by the session screen."""
from __future__ import annotations

import math
import struct
import wave
from pathlib import Path

RATE = 44100


def envelope(t: float, duration: float, attack: float, release: float) -> float:
    if t < 0 or t > duration:
        return 0.0
    a = min(1.0, t / max(attack, 1e-4))
    r = min(1.0, max(0.0, (duration - t) / max(release, 1e-4)))
    return min(a, r) ** 1.3


def tone(freq: float, start: float, length: float, amp: float, duration: float) -> list[float]:
    samples = []
    for i in range(int(length * RATE)):
        t = i / RATE
        local = start + t
        if local > duration:
            break
        env = envelope(t, length, 0.012, 0.10)
        wave_value = math.sin(2.0 * math.pi * freq * t)
        wave_value += 0.16 * math.sin(2.0 * math.pi * freq * 2.0 * t)
        wave_value += 0.08 * math.sin(2.0 * math.pi * freq * 3.0 * t)
        samples.append(amp * env * wave_value)
    return samples


def render(parts: list[tuple[float, float, float, float]], duration: float, peak: float) -> list[int]:
    buffer = [0.0] * int(duration * RATE)
    for freq, start, length, amp in parts:
        rendered = tone(freq, start, length, amp, duration)
        offset = int(start * RATE)
        for i, value in enumerate(rendered):
            if offset + i < len(buffer):
                buffer[offset + i] += value
    maximum = max((abs(v) for v in buffer), default=1.0)
    scale = peak / maximum if maximum > 0 else 1.0
    return [int(max(-1.0, min(1.0, v * scale)) * 32767) for v in buffer]


def save(path: Path, samples: list[int]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as wav:
        wav.setnchannels(1)
        wav.setsampwidth(2)
        wav.setframerate(RATE)
        wav.writeframes(b"".join(struct.pack("<h", value) for value in samples))
    print(path.name, f"{path.stat().st_size} bytes")


def main() -> None:
    root = Path(__file__).resolve().parent.parent
    out = root / "app/src/main/res/raw"
    correct = render(
        [
            (880.0, 0.000, 0.22, 0.55),
            (1318.5, 0.075, 0.25, 0.42),
            (1760.0, 0.145, 0.18, 0.12),
        ],
        duration=0.38,
        peak=0.96,
    )
    wrong = render(
        [
            (440.0, 0.000, 0.16, 0.58),
            (349.23, 0.075, 0.22, 0.52),
            (1760.0, 0.000, 0.035, 0.10),
        ],
        duration=0.34,
        peak=0.95,
    )
    save(out / "answer_correct.wav", correct)
    save(out / "answer_wrong.wav", wrong)


if __name__ == "__main__":
    main()