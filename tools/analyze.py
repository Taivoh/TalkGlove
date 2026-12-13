#!/usr/bin/env python3
import itertools
import sys
import numpy as np
import pandas as pd

FLEX = ["thumb", "index", "middle", "ring", "little"]
SKIP_S = 0.5

def load(paths):
    frames = []
    for p in paths:
        d = pd.read_csv(p)
        d["file"] = p
        frames.append(d)
    df = pd.concat(frames, ignore_index=True)
    key = ["file", "user", "sign", "rep"]
    t0 = df.groupby(key)["uptime_ms"].transform("min")
    return df[df["uptime_ms"] - t0 >= SKIP_S * 1000]

def trial_means(df):
    key = ["file", "user", "sign", "rep"]
    return df.groupby(key)[FLEX].mean().reset_index()

def main():
    trials = trial_means(load(sys.argv[1:]))
    trials = trials[~trials["sign"].str.startswith("CAL_")]
    print("Trials per sign:\n", trials["sign"].value_counts().sort_index().to_string(), "\n")

    mean = trials.groupby("sign")[FLEX].mean()
    std = trials.groupby("sign")[FLEX].std().fillna(0)
    print("Mean flex counts per sign:\n", mean.round(0).astype(int).to_string(), "\n")
    print("Spread (std) per sign:\n", std.round(1).to_string(), "\n")

    rows = []
    for a, b in itertools.combinations(mean.index, 2):
        dist = np.linalg.norm(mean.loc[a] - mean.loc[b])
        noise = np.sqrt(((std.loc[a] ** 2 + std.loc[b] ** 2) / 2).sum())
        rows.append((a, b, round(dist, 1), round(dist / noise, 1) if noise > 0 else float("inf")))
    pairs = pd.DataFrame(rows, columns=["sign_a", "sign_b", "distance", "separation"]).sort_values("separation")
    print("Hardest pairs first (separation < 3 is a warning sign):\n", pairs.head(15).to_string(index=False))

if __name__ == "__main__":
    main()
