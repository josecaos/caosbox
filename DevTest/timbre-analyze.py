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
    """Return (channels, sample_rate, channels_data) as lists of floats."""
    with wave.open(str(path), "rb") as wav:
        channels = wav.getnchannels()
        width = wav.getsampwidth()
        rate = wav.getframerate()
        raw = wav.readframes(wav.getnframes())

    if width != 2:
        raise ValueError(f"{path}: expected 16-bit PCM, got {width * 8}-bit")

    total = len(raw) // 2
    values = struct.unpack("<" + "h" * total, raw)
    channels_data = [
        [values[i] / 32768.0 for i in range(channel, total, channels)]
        for channel in range(channels)
    ]
    return channels, rate, channels_data


def db(value):
    if value <= 0:
        return float("-inf")
    return 20.0 * math.log10(value)


def fmt_db(value):
    if value is None:
        return ""
    return f"{value:.2f}"


def k_weighting_coefficients(rate):
    f0 = 1681.974450955533
    gain = 3.999843853973347
    q = 0.7071752369554196
    k = math.tan(math.pi * f0 / rate)
    vh = 10.0 ** (gain / 20.0)
    vb = vh ** 0.4996667741545416
    a0 = 1.0 + k / q + k * k
    shelf = (
        (vh + vb * k / q + k * k) / a0,
        2.0 * (k * k - vh) / a0,
        (vh - vb * k / q + k * k) / a0,
        2.0 * (k * k - 1.0) / a0,
        (1.0 - k / q + k * k) / a0,
    )

    f0 = 38.13547087602444
    q = 0.5003270373238773
    k = math.tan(math.pi * f0 / rate)
    a0 = 1.0 + k / q + k * k
    highpass = (
        1.0 / a0,
        -2.0 / a0,
        1.0 / a0,
        2.0 * (k * k - 1.0) / a0,
        (1.0 - k / q + k * k) / a0,
    )
    return shelf, highpass


def biquad(samples, coeffs):
    b0, b1, b2, a1, a2 = coeffs
    output = [0.0] * len(samples)
    x1 = x2 = y1 = y2 = 0.0

    for i, x in enumerate(samples):
        y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        output[i] = y
        x2 = x1
        x1 = x
        y2 = y1
        y1 = y

    return output


def cumulative_energy(samples):
    output = [0.0] * (len(samples) + 1)
    total = 0.0

    for i, sample in enumerate(samples, 1):
        total += sample * sample
        output[i] = total

    return output


def loudness_from_energy(mean_square):
    if mean_square <= 0:
        return float("-inf")
    return -0.691 + 10.0 * math.log10(mean_square)


def integrated_loudness(channels, rate):
    n = len(channels[0])
    block = int(round(rate * 0.4))
    hop = int(round(rate * 0.1))
    if n < block:
        return None

    energies = [cumulative_energy(channel) for channel in channels]
    blocks = []
    for start in range(0, n - block + 1, hop):
        total = sum(cum[start + block] - cum[start] for cum in energies)
        blocks.append(total / block)

    absolute = [
        energy for energy in blocks
        if loudness_from_energy(energy) > -70.0
    ]
    if not absolute:
        return float("-inf")

    absolute_mean = sum(absolute) / len(absolute)
    relative_threshold = loudness_from_energy(absolute_mean) - 10.0
    relative = [
        energy for energy in blocks
        if loudness_from_energy(energy) > relative_threshold
    ]
    if not relative:
        return float("-inf")

    return loudness_from_energy(sum(relative) / len(relative))


def short_term_loudness(channels, rate):
    n = len(channels[0])
    window = int(round(rate * 3.0))
    hop = int(round(rate * 0.1))
    if n < window:
        return None

    energies = [cumulative_energy(channel) for channel in channels]
    loudness = float("-inf")
    for start in range(0, n - window + 1, hop):
        total = sum(cum[start + window] - cum[start] for cum in energies)
        current = loudness_from_energy(total / window)
        if current > loudness:
            loudness = current

    return loudness


def true_peak_level(channels, oversample=4, half_taps=6):
    phases = []
    for phase in range(1, oversample):
        fraction = phase / oversample
        coeffs = []
        for k in range(-half_taps, half_taps + 1):
            x = k + fraction
            sinc = 1.0 if abs(x) < 1e-12 else math.sin(math.pi * x) / (math.pi * x)
            window = 0.5 * (1.0 + math.cos(math.pi * x / (half_taps + 1)))
            coeffs.append(sinc * window)
        total = sum(coeffs)
        phases.append(tuple(coeff / total for coeff in coeffs))

    peak = 0.0
    for samples in channels:
        if not samples:
            continue

        sample_peak = max(abs(sample) for sample in samples)
        if sample_peak > peak:
            peak = sample_peak

        n = len(samples)
        for q in range(half_taps, n - half_taps):
            base = q - half_taps
            for coeffs in phases:
                value = 0.0
                for j, coeff in enumerate(coeffs):
                    value += coeff * samples[base + j]
                value = abs(value)
                if value > peak:
                    peak = value

    return peak


def measure(path):
    channels, rate, channel_data = read_pcm(path)
    if not channel_data or not channel_data[0]:
        raise ValueError(f"{path}: no audio frames")

    peaks = [max(abs(sample) for sample in samples) for samples in channel_data]
    energy = sum(sample * sample for samples in channel_data for sample in samples)
    count = sum(len(samples) for samples in channel_data)

    rms = math.sqrt(energy / count) if count else 0.0
    peak = max(peaks) if peaks else 0.0
    peak_db = db(peak)
    rms_db = db(rms)
    crest = peak_db - rms_db if rms_db > float("-inf") else float("inf")

    shelf, highpass = k_weighting_coefficients(rate)
    weighted = [
        biquad(biquad(samples, shelf), highpass)
        for samples in channel_data
    ]
    short_term = short_term_loudness(weighted, rate)
    integrated = integrated_loudness(weighted, rate)
    true_peak = db(true_peak_level(channel_data))

    return channels, rate, peaks, peak_db, rms_db, crest, true_peak, short_term, integrated


def main():
    if not CASES.exists():
        raise SystemExit(f"missing {CASES}; run timbre-render.sh first")

    REPORT.parent.mkdir(parents=True, exist_ok=True)
    rows = []

    with CASES.open(newline="") as handle:
        for case in csv.DictReader(handle):
            wav = WAV_DIR / (case["case_id"] + ".wav")
            channels, rate, peaks, peak_db, rms_db, crest, true_peak, short_term, integrated = measure(wav)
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
                "peak_dbfs_l": fmt_db(db(peaks[0])) if len(peaks) > 0 else "",
                "peak_dbfs_r": fmt_db(db(peaks[1])) if len(peaks) > 1 else "",
                "peak_dbfs": fmt_db(peak_db),
                "true_peak_dbtp": fmt_db(true_peak),
                "rms_dbfs": fmt_db(rms_db),
                "crest_db": fmt_db(crest),
                "lufs_short_term": fmt_db(short_term),
                "lufs_integrated": fmt_db(integrated),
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
        "peak_dbfs_l", "peak_dbfs_r", "peak_dbfs", "true_peak_dbtp",
        "rms_dbfs", "crest_db", "lufs_short_term", "lufs_integrated",
        "group_peak_median_dbfs", "peak_trim_to_minus6_db",
        "group_outlier", "trim_db", "notes",
    ]

    with REPORT.open("w", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=fields)
        writer.writeheader()
        writer.writerows(rows)

    print(f"Wrote {REPORT} ({len(rows)} cases)")


if __name__ == "__main__":
    main()
