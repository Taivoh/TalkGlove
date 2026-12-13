#!/usr/bin/env python3
import sys
import numpy as np
import pandas as pd
from analyze import FLEX, load, trial_means

CODES = {
    "I": "BBBBS", "L": "SSBBB", "W": "BSSSB", "Y": "SBBBS", "ILOVEYOU": "SSBBS",
    "V": "BSSBB", "A": "SBBBB", "C": "HHHHH", "D": "HSBBB", "F": "HHSSS",
    "B": "BSSSS", "5": "SSSSS",
}
LEVEL = {"S": 0.0, "H": 0.5, "B": 1.0}
REJECT_DIST = 1.0
REJECT_MARGIN = 0.3

def normalise(counts, flat, bent):
    counts, flat, bent = map(np.asarray, (counts, flat, bent))
    return np.clip((flat - counts) / (flat - bent), 0.0, 1.0)

def classify(counts, flat, bent):
    n = normalise(counts, flat, bent)
    dists = {s: float(np.abs(n - [LEVEL[c] for c in code]).sum()) for s, code in CODES.items()}
    ranked = sorted(dists.items(), key=lambda kv: kv[1])
    (best, d1), (_, d2) = ranked[0], ranked[1]
    if d1 > REJECT_DIST or (d2 - d1) < REJECT_MARGIN:
        return "UNKNOWN", d1, d2 - d1
    return best, d1, d2 - d1

def main():
    trials = trial_means(load(sys.argv[1:]))
    cal = {}
    for user, g in trials.groupby("user"):
        flat = g[g["sign"] == "CAL_FLAT"][FLEX].mean()
        fist = g[g["sign"] == "CAL_FIST"][FLEX].mean()
        if flat.isna().any() or fist.isna().any():
            sys.exit(f"user {user}: record CAL_FLAT and CAL_FIST first")
        cal[user] = (flat.values, fist.values)

    test = trials[~trials["sign"].str.startswith("CAL_")].copy()
    preds = []
    for _, r in test.iterrows():
        flat, bent = cal[r["user"]]
        preds.append(classify(r[FLEX].values.astype(float), flat, bent)[0])
    test["predicted"] = preds

    print(pd.crosstab(test["sign"], test["predicted"]).to_string(), "\n")
    for sign, g in test.groupby("sign"):
        right = (g["predicted"] == sign).mean() * 100
        print(f"{sign:10s} {right:5.1f} % correct  ({len(g)} trials)")

if __name__ == "__main__":
    main()
