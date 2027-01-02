#!/usr/bin/env python3
"""One ranked list from the "DRIVE" lines of several runs of the automatic driver (docs/wiki/Diagnostics.md, "The driver").

    python tools/dev/drive_report.py [--limit N] <run> [<run> ...]

A run is a log (latest.log, a suite's log.txt, logs/legacyconnector-drive.txt) or a folder that holds one; `name=path` names it, else the name is the
`drive-...` part of the path. Order of the list: runs that did not finish, failures (the same cause in one entry, most mods first), sure gaps, suspects
(the same method and occasion in one entry, most mods first). Standard library only; the logs are read as text, nothing of them is run.
"""
import argparse
import os
import re
import sys

VERSIONS = {"mc125": "1.2.5", "mc1710": "1.7.10", "mc172": "1.7.2", "mc189": "1.8.9", "mc194": "1.9.4", "mc1102": "1.10.2", "mc1112": "1.11.2", "mc1122": "1.12.2",
            "mc1132": "1.13.2", "mc1144": "1.14.4", "mc1152": "1.15.2", "mc1165": "1.16.5", "mc1182": "1.18.2", "mc1192": "1.19.2", "mc120": "1.20",
            "mc1201": "1.20.1", "mc1204": "1.20.4", "mc1206": "1.20.6", "fabric1165": "Fabric 1.16.5", "fabric1182": "Fabric 1.18.2",
            "fabric1192": "Fabric 1.19.2", "fabric1201": "Fabric 1.20.1", "b173": "Beta 1.7.3"}
LOG_NAMES = ("legacyconnector-drive.txt", "latest.log", "log.txt")
PREFIX = re.compile(r"^\[[^\]]*\].*?\]: ")
FAILED = re.compile(r"^DRIVE FAILED (?!the )(?P<mod>\S+) (?P<object>tooltips \d+|\S+) (?P<step>.*?): (?P<type>[\w.$]+) \((?P<message>.*)\), at (?P<rest>.*?)"
                    r"(?: \(x(?P<count>\d+)\))?$")
DRIVER_FAILED = re.compile(r"^DRIVE FAILED: (?P<what>.*)$")
SUBJECT = re.compile(r"^DRIVE (?P<what>(?:block|item|entity|effect|enchantment|command|advancement|screen) .*?)(?: \(\d+ left\))?$")
GAP = re.compile(r"^(?:DRIVE GAPS )?\s*(?P<tier>GAP|suspect)\s+(?P<method>\S+): (?P<happened>.*?) x(?P<count>\d+), (?P<why>.*)$")
MOD = re.compile(r"^(?:DRIVE GAPS )?\s*== (?P<mod>\S+)$")


def messages(text):
    for line in text.splitlines():
        yield PREFIX.sub("", line, count=1).rstrip()


def parse(text):
    """{failures: {(mod, object, step): (type, message, frames, count)}, gaps: {(mod, method, occasion): (tier, count, why)}, unfinished: reason or None}"""
    failures, gaps = {}, {}
    mod = None
    started = done = False
    last = driver = None
    for line in messages(text):
        if line.startswith(("DRIVE START:", "DRIVE CLIENT START")):
            started = True
        elif line.startswith(("DRIVE DONE:", "DRIVE CLIENT DONE")):
            done = True
        elif (m := DRIVER_FAILED.match(line)):
            driver = m["what"]
        elif (m := FAILED.match(line)):
            key = (m["mod"], m["object"], m["step"])
            count = int(m["count"] or 1)
            # the first sight of a failure has no count, the list at the end has it
            failures[key] = (m["type"], m["message"], m["rest"], max(count, failures.get(key, (0, 0, 0, 0))[3]))
        elif (m := MOD.match(line)):
            mod = m["mod"]
        elif (m := GAP.match(line)) and mod:
            occasion = re.sub(r" \([^()]*\)$", "", m["happened"])
            key = (mod, m["method"], occasion)
            count = int(m["count"])
            gaps[key] = (m["tier"], max(count, gaps.get(key, ("", 0, ""))[1]), m["why"])
        elif (m := SUBJECT.match(line)):
            last = m["what"]
    unfinished = None
    if driver:
        unfinished = driver
    elif started and not done:
        unfinished = "no DRIVE DONE (crash, hang or time limit); the last subject named: %s" % (last or "none")
    return {"failures": failures, "gaps": gaps, "unfinished": unfinished}


def cause(kind, rest):
    """The same cause: the exception and the first frame of the layer, else of the mod, else the top one; without line numbers."""
    frames = dict(re.findall(r"(mod|layer) (\S+?)(?=,|$)", rest))
    top = rest.split(",")[0]
    frame = frames.get("layer") or frames.get("mod") or top
    return kind, re.sub(r":-?\d+$", "", frame)


def simple(method):
    return method.rsplit(".", 1)[-1]


def rank(runs):
    """runs: [(name, parsed)]. Returns (unfinished, failures, sure, suspect), each a ranked list of dicts."""
    unfinished = [{"run": name, "why": r["unfinished"]} for name, r in runs if r["unfinished"]]
    failures = {}
    for name, r in runs:
        for (mod, obj, step), (kind, message, rest, count) in r["failures"].items():
            entry = failures.setdefault(cause(kind, rest), {"mods": {}, "count": 0, "example": None})
            entry["mods"].setdefault((mod, name), []).append("%s %s" % (obj, step))
            entry["count"] += count
            entry["example"] = entry["example"] or "%s (%s), at %s" % (kind, message, rest)
    gaps = {"GAP": {}, "suspect": {}}
    for name, r in runs:
        for (mod, method, occasion), (tier, count, why) in r["gaps"].items():
            entry = gaps[tier].setdefault((simple(method), occasion), {"mods": {}, "count": 0, "why": why})
            entry["mods"].setdefault((mod, name), []).append(method)
            entry["count"] += count

    def ordered(found):
        return [dict(e, key=k) for k, e in sorted(found.items(), key=lambda i: (-len({m for m, _ in i[1]["mods"]}), -i[1]["count"], i[0]))]

    return unfinished, ordered(failures), ordered(gaps["GAP"]), ordered(gaps["suspect"])


def version(run):
    key = run.split("drive-", 1)[-1]
    return VERSIONS.get(key, run)


def render(ranked, limit=50):
    unfinished, failures, sure, suspect = ranked
    out = ["%d runs unfinished, %d causes of failures, %d sure gaps, %d suspects" % (len(unfinished), len(failures), len(sure), len(suspect))]
    for u in unfinished:
        out.append("UNFINISHED %s (%s): %s" % (u["run"], version(u["run"]), u["why"]))

    def section(title, entries, head, detail):
        if not entries:
            return
        out.append("")
        out.append("== %s" % title)
        for n, e in enumerate(entries[:limit], 1):
            mods = sorted({m for m, _ in e["mods"]})
            out.append("%3d. %s: %d mod(s), x%d" % (n, head(e), len(mods), e["count"]))
            for (mod, run), what in sorted(e["mods"].items())[:8]:
                out.append("       %s (%s): %s" % (mod, version(run), detail(what)))
            if len(e["mods"]) > 8:
                out.append("       and %d more" % (len(e["mods"]) - 8))
        if len(entries) > limit:
            out.append("     and %d more entries (--limit)" % (len(entries) - limit))

    def few(what):
        return "; ".join(what[:3]) + ("; and %d more" % (len(what) - 3) if len(what) > 3 else "")

    section("failures", failures, lambda e: e["example"], few)
    section("sure gaps", sure, lambda e: "%s not run when %s (%s)" % (e["key"][0], e["key"][1], e["why"]), few)
    section("suspects", suspect, lambda e: "%s not run when %s (%s)" % (e["key"][0], e["key"][1], e["why"]), few)
    return "\n".join(out)


def read(spec):
    """(run name, text) of one argument."""
    name, path = spec.split("=", 1) if "=" in spec and not os.path.exists(spec) else (None, spec)
    if os.path.isdir(path):
        found = [os.path.join(d, f) for f in LOG_NAMES for d in (path, os.path.join(path, "logs")) if os.path.isfile(os.path.join(d, f))]
        if not found:
            raise SystemExit("drive_report: no log in %s" % path)
        path = found[0]
    if not name:
        hits = re.findall(r"drive-[a-z0-9]+", os.path.abspath(path).replace("\\", "/"))
        name = hits[-1] if hits else os.path.basename(path)
    with open(path, encoding="utf-8", errors="replace") as f:
        return name, f.read()


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("runs", nargs="+")
    parser.add_argument("--limit", type=int, default=50, help="entries per section (50)")
    args = parser.parse_args(argv)
    runs = [(name, parse(text)) for name, text in map(read, args.runs)]
    for name, r in runs:
        if not (r["failures"] or r["gaps"] or r["unfinished"]):
            print("note: %s has no findings (or no DRIVE lines)" % name, file=sys.stderr)
    print(render(rank(runs), args.limit))


if __name__ == "__main__":
    main()
