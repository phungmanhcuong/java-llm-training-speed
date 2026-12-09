"""Reads results/*.jsonl (or the files given) and prints one table per lab: median, spread and the change against
the lab's baseline run (first variant, Java 17, the same threads, the first switches seen for it).

    python3 tools/report.py [FILE.jsonl ...]
"""
import json
import pathlib
import statistics
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent


def load(paths):
    rows = []
    for path in paths:
        for line in pathlib.Path(path).read_text().splitlines():
            if line.startswith("{"):  # a JVM message line is not a result
                rows.append(json.loads(line))
    return rows


def switches(flags):
    """The JVM switches of a run, without the ones every run has."""
    skip = ("-Xmx8g", "--add-modules=jdk.incubator.vector", "-XX:CompileCommand=quiet")
    return " ".join(f for f in flags.split() if f not in skip and not f.startswith("-javaagent"))


def table(rows):
    out = []
    by_lab = {}
    for row in rows:
        by_lab.setdefault(row["lab"], []).append(row)
    for lab, runs in by_lab.items():
        base = {}
        for row in runs:
            key = row["threads"]
            if key not in base and row["jdk"] == "17" and row["variant"] == runs[0]["variant"]:
                base[key] = statistics.median(row["runs"])
        out.append(f"\n### {lab}\n")
        out.append("| variant | threads | Java | switches | median ms | spread | vs baseline | others |")
        out.append("|---|---|---|---|---|---|---|---|")
        notes = []
        for row in runs:
            med = statistics.median(row["runs"])
            spread = (max(row["runs"]) - min(row["runs"])) / med
            ref = base.get(row["threads"])
            change = f"{ref / med:.2f}x" if ref else "-"
            variant = row["variant"]
            if row.get("note"):
                if row["note"] not in notes:
                    notes.append(row["note"])
                variant += f" (note {notes.index(row['note']) + 1})"
            out.append(f"| {variant} | {row['threads']} | {row['jdk']} | {switches(row['flags'])} | "
                       f"{med * 1e3:.3f} | {spread:.1%} | {change} | {row.get('others', 0)} |")
        for number, note in enumerate(notes, 1):
            out.append(f"\nNote {number}: {note}.")
    return "\n".join(out)


def pairs(rows):
    """For files run in turns (rows with "pair" and "role"): one line per idea, its speed against the baseline run
    just before it, pair by pair. Above 1.00x is faster."""
    by_pair = {}
    for row in rows:
        if "pair" in row:
            by_pair.setdefault(row["pair"], {})[row["role"]] = row
    found = {}
    for pair in by_pair.values():
        base, idea = pair.get("baseline"), pair.get("idea")
        if not base or not idea:
            continue
        key = (idea["lab"], idea["variant"], idea["threads"], idea["jdk"], switches(idea["flags"]),
               base["variant"], base["jdk"], switches(base["flags"]))
        found.setdefault(key, []).append(statistics.median(base["runs"]) / statistics.median(idea["runs"]))
    if not found:
        return ""
    out = ["\n### In turns: each idea against the baseline run just before it\n",
           "| lab | idea | threads | Java | switches | baseline | baseline Java / switches | speed, pair by pair |",
           "|---|---|---|---|---|---|---|---|"]
    for (lab, variant, threads, jdk, flags, bvariant, bjdk, bflags), ratios in found.items():
        out.append(f"| {lab} | {variant} | {threads} | {jdk} | {flags} | {bvariant} | {bjdk} / {bflags} | "
                   + ", ".join(f"{r:.2f}x" for r in ratios) + " |")
    return "\n".join(out)


HEADER = """# Results

Written by `tools/report.py` from `results/*.jsonl`: do not edit by hand. How each number is measured:
[method.md](method.md).

- **median ms**: the middle of 5 runs of at least 1 second each, after 3 seconds of warm-up.
- **spread**: slowest run minus fastest run, divided by the median.
- **vs baseline**: the lab's first variant on Java 17 at the same thread count (the first such run in the file),
  divided by this run. Above 1.00x is faster. Within a batch, runs of the same variant can differ by 5-10%, so
  small differences here are noise; batch 3 runs each idea in turns with the baseline for that reason.
- **others**: the most cores other users' programs took during the run.
- **switches**: JVM switches beyond `-Xmx8g`. S2 means `-XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=400`.
"""


if __name__ == "__main__":
    files = sys.argv[1:] or sorted((ROOT / "results").glob("*.jsonl"))
    out = [HEADER]
    for path in files:
        out.append(f"\n## {pathlib.Path(path).stem}\n")
        rows = load([path])
        out.append(pairs(rows).replace("-XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=400", "S2"))
        out.append(table(rows).replace("-XX:ObjectAlignmentInBytes=16 -XX:LoopUnrollLimit=400", "S2"))
    print("\n".join(out))
