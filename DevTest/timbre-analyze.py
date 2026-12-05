#!/usr/bin/env python3
"""Measure the WAV files produced by timbre-render.sh.

The audio and cases.csv stay in timbre_test/ (ignored). The report is a
small CSV under dev-docs/ so the process and the reference data are tracked.
No external Python packages are required.
"""

import csv
import math
from collections import defaultdict
import struct
import wave
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
TEST_DIR = ROOT / "timbre_test"
CASES = TEST_DIR / "cases.csv"
WAV_DIR = TEST_DIR / "wav"
REPORT = ROOT / "dev-docs" / "30-timbre-measurements.csv"


def read_pcm(path):
    """Return (channels, sample_rate, frames) as lists of floats."""
    with wave.open(str(path), "rb") as wav:
        channels = wav.getnchannels()
        width = wav.getsampwidth()
        rate = wav.getframerate()
        raw = wav.readframes(wav.getnframes())

    if width != 2:
        raise ValueError(f"{path}: expected 16-bit PCM, got {width * 8}-bit")

    total = len(raw) // 2
    values = struct.unpack("<" + "h" * total, raw)
    frames = [
        [values[i * channels + channel] / 32768.0 for channel in range(channels)]
        for i in range(total // channels)
    ]
    return channels, rate, frames


def db(value):
    if value <= 0:
        return float("-inf")
    return 20.0 * math.log10(value)


def measure(path):
    channels, rate, frames = read_pcm(path)
    if not frames:
        raise ValueError(f"{path}: no audio frames")

    peaks = [0.0] * channels
    energy = 0.0
    count = 0

    for frame in frames:
        for channel, sample in enumerate(frame):
            peaks[channel] = max(peaks[channel], abs(sample))
            energy += sample * sample
            count += 1

    rms = math.sqrt(energy / count) if count else 0.0
    peak = max(peaks) if peaks else 0.0
    peak_db = db(peak)
    rms_db = db(rms)
    crest = peak_db - rms_db if rms_db > float("-inf") else float("inf")
    return channels, rate, peaks, peak_db, rms_db, crest


def main():
    if not CASES.exists():
        raise SystemExit(f"missing {CASES}; run timbre-render.sh first")

    REPORT.parent.mkdir(parents=True, exist_ok=True)
    rows = []

    with CASES.open(newline="") as handle:
        for case in csv.DictReader(handle):
            wav = WAV_DIR / (case["case_id"] + ".wav")
            channels, rate, peaks, peak_db, rms_db, crest = measure(wav)
            amp1 = float(case["amp1"]) if case["amp1"] else None
            amp2 = float(case["amp2"]) if case["amp2"] else None
            ratio = amp1 / amp2 if amp1 is not None and amp2 else None

            rows.append({
                "case_id": case["case_id"],
                "family": case["family"],
                "group": case["group"],
                "layer": case["layer"],
                "class": case["class"],
                "synthdef": case["synthdef"],
                "note": case["note"],
                "amp1": f"{amp1:.4f}" if amp1 is not None else "",
                "amp2": f"{amp2:.4f}" if amp2 is not None else "",
                "amp_ratio": f"{ratio:.4f}" if ratio is not None else "",
                "duration_s": case["duration_s"],
                "peak_dbfs_l": f"{db(peaks[0]):.2f}" if len(peaks) > 0 else "",
                "peak_dbfs_r": f"{db(peaks[1]):.2f}" if len(peaks) > 1 else "",
                "peak_dbfs": f"{peak_db:.2f}",
                "rms_dbfs": f"{rms_db:.2f}",
                "crest_db": f"{crest:.2f}",
                "trim_db": "",
                "notes": "",
            })

    peaks_by_group = defaultdict(list)
    for row in rows:
        peaks_by_group[(row["group"], row["layer"])].append(float(row["peak_dbfs"]))

    medians = {
        key: sorted(values)[len(values) // 2]
        for key, values in peaks_by_group.items()
    }

    for row in rows:
        median = medians[(row["group"], row["layer"])]
        peak = float(row["peak_dbfs"])
        row["group_peak_median_dbfs"] = f"{median:.2f}"
        row["peak_trim_to_minus6_db"] = f"{-6.0 - peak:.2f}"
        row["group_outlier"] = "yes" if abs(peak - median) > 3.0 else ""

    fields = [
        "case_id", "family", "group", "layer", "class", "synthdef", "note",
        "amp1", "amp2", "amp_ratio", "duration_s",
        "peak_dbfs_l", "peak_dbfs_r", "peak_dbfs", "rms_dbfs",
        "crest_db", "group_peak_median_dbfs", "peak_trim_to_minus6_db",
        "group_outlier", "trim_db", "notes",
    ]

    with REPORT.open("w", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=fields)
        writer.writeheader()
        writer.writerows(rows)

    print(f"Wrote {REPORT} ({len(rows)} cases)")


if __name__ == "__main__":
    main()
