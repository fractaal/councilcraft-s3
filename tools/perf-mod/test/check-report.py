#!/usr/bin/env python3
"""Check a report from an isolated 'perf profile' or 'perf capture' run."""
import argparse
import json
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("action", choices=("profile", "capture"))
parser.add_argument("report", type=Path)
args = parser.parse_args()
report = json.loads(args.report.read_bytes())
m = report["metrics"]
assert m["frames"] > 0 and m["timeline"], "No frame measurements"
assert report["profile"] == (args.action == "profile"), "Wrong capture type"
if args.action == "profile":
    assert m["samples"] > 0, "No Java samples"
    assert all(s["count"] > 0 and s["path"] for s in m["stacks"])
    saved = sum(s["count"] for s in m["stacks"])
    assert saved == m["samples"], f"Only {saved}/{m['samples']} samples have paths"
    print(f"{saved} samples, {len(m['stacks'])} paths, {m['frames']} frames")
else:
    assert m["samples"] == 0 and not m["stacks"], "Unexpected Java samples"
    print(f"{m['frames']} frames, no profile")
