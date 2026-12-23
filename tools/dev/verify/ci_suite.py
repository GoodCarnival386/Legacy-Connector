#!/usr/bin/env python3
"""One regression suite on a machine without our jar folders (.github/workflows/suites.yml): downloads the suite's pinned jars (suite_jars.py), runs
tools/dev/verify.sh for it, judges the run and the notes' owed checks on it, and leaves what may be published in build/ci/<suite>/.

usage: MINECRAFT_EULA=true python3 tools/dev/verify/ci_suite.py <suite>        exit 0 only for a run that started, tested, saved and lost nothing

A jar without a public source is named, the suite then runs without it and is NOT compared with its baseline (it was recorded with that jar).
Always a failure, whatever the baseline says: no result, a timeout, an exit code other than 0, a crash report, a server that did not finish its self
tests. Published: metrics, this report and a log of the layer's own lines, errors and stack frames; never a jar, a translated class or a full log.
"""
import glob
import json
import os
import re
import shutil
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(HERE)))
sys.path[:0] = [HERE, os.path.dirname(HERE)]
import owed_checks  # noqa: E402
import picker  # noqa: E402
import suite_jars  # noqa: E402
import verify  # noqa: E402

LINE_CHARS, FRAMES, LOG_BYTES = 300, 12, 2 << 20
STAMPED = re.compile(r"^\[[^\]]{4,40}\] \[")
WANTED = re.compile(r"/(?:ERROR|FATAL)\]|Legacy ?Connector|Legacy mods|Legacy content|Legacy \d|\d content registered|SELF TEST|SUMMARY|SILENT FAILURE|"
                    r"BEHAVIOUR TEST|REAL LEVEL GUARD|item placement|Loading \d+ legacy|\bDone \(|Test autostop|All dimensions are saved")
TRACE = re.compile(r"^(?:Caused by: |\s*Suppressed: |Exception in thread |[\w.$]+(?:Exception|Error)\b)")


def suite_copy(text, doc):
    """The suite file with every line naming its exact file; lines whose jar has no source are left out. Its `# launches:` and other settings stay."""
    files = {tuple(e["line"]): e["file"] for e in doc["jars"]}
    out = []
    for line in text.splitlines():
        parts = line.strip().split(None, 1)
        if len(parts) < 2 or parts[0].startswith("#"):
            out.append(line)
        elif (parts[0], parts[1]) in files:
            out.append("%s %s" % (parts[0], files[(parts[0], parts[1])]))
    return "\n".join(out) + "\n"


def wrong_picks(doc, folder):
    """Lines for which verify.sh would take another file than the pinned one."""
    folder = folder.replace("\\", "/")
    roots, out = [(folder, picker.listing(folder))], []
    for e in doc["jars"]:
        status, path, note = picker.pick(e["line"][0], e["file"], roots, folder + "/lib")
        if status != "ok" or path != "%s/%s/%s" % (folder, e["line"][0], e["file"]):
            out.append("%s %s: %s %s %s" % (e["line"][0], e["file"], status, path, note))
    return out


def trim(text):
    """The lines worth publishing: the layer's own, errors, and the first frames of each trace. What a mod prints over several lines is dropped."""
    out, frames, size = [], 0, 0
    for line in text.splitlines():
        if STAMPED.match(line):
            frames = 0
            if not WANTED.search(line):
                continue
        elif TRACE.match(line):
            frames = 0
        elif re.match(r"^\s+at [\w.$/<>@%-]+\(", line):
            frames += 1
            if frames > FRAMES:
                continue
        else:
            continue
        line = line[:LINE_CHARS]
        size += len(line.encode("utf-8", "replace")) + 1
        if size > LOG_BYTES:
            out.append("... (cut)")
            break
        out.append(line)
    return "\n".join(out) + "\n"


def owed(suite, doc, notes):
    """The notes' checks this suite answers: those that name it, and jar checks whose files are all in it."""
    checks = []
    for note in notes:
        checks += owed_checks.parse_note(note)[0]
    have = {(e["line"][0], e["file"]) for e in doc["jars"]}
    out = []
    for c in checks:
        if c.get("suite") == suite:  # (its `search:` folders are ours; here the pinned files are the pick)
            out.append(c)
        elif "jar" in c and owed_checks.shareable(c) and {(v.split(None, 1)[0], re.split(r"[\\/]", v)[-1]) for v in c["jar"]} <= have:
            out.append(c)
    return out


def judge(suite, doc, entry, exits, baseline, checks, log, suites_dir=None):
    """(status, problems, notes, owed rows). entry: the suite's result object of verify.sh or None; exits: exit code per launch as text."""
    problems, notes = [], []
    entry = entry or {}
    metrics = entry.get("metrics")
    if not metrics:
        why = entry.get("setup") or entry.get("skipped")
        return "FAIL", ["no result: " + ("jars not found: " + why if why else "verify.sh wrote none")], notes, []
    if entry.get("note"):
        problems.append(entry["note"])
    launches = metrics.get("launches", 1)
    if len(exits) != launches:
        problems.append("%d exit code(s) for %d launch(es)" % (len(exits), launches))
    problems += ["the game exited with code " + code for code in exits if code != "0"]
    for key in ["crash_reports"] + verify.ALWAYS_BAD:
        if metrics.get(key):
            problems.append("%s: %s" % (key, metrics[key]))
    for key in ("server_done", "reached_selftest"):
        if not metrics.get(key):
            problems.append("%s: the server did not get there" % key)
    if "All dimensions are saved" not in log:
        problems.append("the server did not save and stop")
    complete = not doc["missing"]
    base = baseline.get(suite) if complete else None
    regressions = verify.compare(base, metrics, verify.unstable_metrics(suite, suites_dir), suite)[1]
    if complete and base is None:
        notes.append("no baseline: only checked for failures")
        regressions += ["%s: %s" % (k, verify.failures_note(metrics)) for k in ("mods_failed", "mods_failed_1201") if metrics.get(k)]
    if not complete:
        notes.append("NOT COMPARED with the baseline, jars without a public source: " + ", ".join(e["file"] or e["line"][1] for e in doc["missing"]))
        if verify.failures_note(metrics):
            notes.append("in this incomplete set: " + verify.failures_note(metrics))
    problems += [r for r in regressions if r not in problems]
    rows = []
    for c in checks:
        status, detail = owed_checks.evaluate(c, metrics, log, problems) if complete else ("NOT RUN", "the suite is not complete here")
        rows.append((c["note"], c["check"], status, detail))
    failed = problems or any(r[2] in ("FAIL", "INVALID") for r in rows)
    return ("FAIL" if failed else "PASS" if complete else "NOT COMPARED"), problems, notes, rows


def cell(text):
    return re.sub(r"[|`<>\r\n]", " ", str(text))[:LINE_CHARS]


def report(suite, status, problems, notes, rows, metrics):
    lines = ["## %s: %s" % (suite, status), ""]
    lines += ["- FAILED: " + cell(p) for p in problems] + ["- " + cell(n) for n in notes]
    if rows:
        lines += ["", "| owed check | note | result | |", "|---|---|---|---|"]
        lines += ["| %s | %s | %s | %s |" % tuple(map(cell, (r[1], r[0], r[2], r[3]))) for r in rows]
    if metrics:
        names = [k for k in verify.COLUMNS if k in metrics]
        lines += ["", "Measured: " + ", ".join("%s %s" % (k, metrics[k]) for k in names)]
    return "\n".join(lines) + "\n"


def read(path):
    return owed_checks.read(path)


def main(argv):
    if len(argv) != 2 or not suite_jars.NAME.match(argv[1]) or argv[1] not in suite_jars.known():
        sys.stderr.write(__doc__ + "\nknown suites: " + " ".join(suite_jars.known()) + "\n")
        return 2
    if os.environ.get("MINECRAFT_EULA") != "true":
        print("Read https://aka.ms/MinecraftEULA and set MINECRAFT_EULA=true if you accept it.", file=sys.stderr)
        return 2
    suite, doc = argv[1], suite_jars.manifest(argv[1])
    out = os.path.join(ROOT, "build", "ci", suite)
    work = os.path.join(ROOT, "build", "devtools")
    suites = os.path.join(ROOT, "build", "ci-suites")
    jars = os.path.join(ROOT, "test-mods-ci", suite)  # gitignored
    for folder in (out, suites):
        shutil.rmtree(folder, ignore_errors=True)
        os.makedirs(folder)
    for old in glob.glob(os.path.join(work, "verify-%s-*" % suite)):
        os.remove(old)
    suite_jars.fetch(suite, jars)
    wrong = wrong_picks(doc, jars)
    if wrong:
        raise SystemExit("the jar picker would not take the pinned files: " + "; ".join(wrong))
    with open(os.path.join(suites, suite + ".txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write(suite_copy(read(os.path.join(suite_jars.SUITES, suite + ".txt")), doc))
    env = dict(os.environ, VERIFY_SUITES_DIR=suites.replace("\\", "/"), JAR_ROOT=ROOT.replace("\\", "/"), SEARCH_EXTRA=jars.replace("\\", "/"),
               ATM10_MODS=jars.replace("\\", "/") + "/lib", PYTHON=sys.executable)
    subprocess.run([owed_checks.bash(), "tools/dev/verify.sh", suite], cwd=ROOT, env=env)  # its own verdict knows neither exit codes nor missing jars
    result = verify.read_result(work, suite)
    entry = result["result"] if result else None
    game = "".join(read(p) for p in sorted(glob.glob(os.path.join(work, "verify-%s-gradle*.log" % suite))))
    run = os.path.join(ROOT, "run-verify", suite)
    log = game + read(os.path.join(run, "logs", "legacyconnector-report.txt"))
    checks = owed(suite, doc, sorted(glob.glob(os.path.join(ROOT, "docs", "agent-notes", "worker-*.md"))))
    status, problems, notes, rows = judge(suite, doc, entry, read(os.path.join(work, "verify-%s-exit.txt" % suite)).split(),
                                          verify.load(os.path.join(HERE, "baseline.json"), {}), checks, log, suites)
    metrics = (entry or {}).get("metrics") or {}
    text = report(suite, status, problems, notes, rows, metrics)
    with open(os.path.join(out, "metrics.json"), "w", encoding="utf-8") as f:
        json.dump(metrics, f, indent=1, sort_keys=True)
    with open(os.path.join(out, "report.md"), "w", encoding="utf-8") as f:
        f.write(text)
    crashes = "".join(trim(read(p)) for p in sorted(glob.glob(os.path.join(run, "crash-reports", "*.txt")))[:3])
    build = "" if game else read(os.path.join(work, "verify-launch-gradle.log"))[-20000:]
    with open(os.path.join(out, "log.txt"), "w", encoding="utf-8") as f:
        f.write(trim(game) + ("\ncrash reports:\n" + crashes if crashes else "") + build)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
            f.write(text)
    print(text.replace("::", ": :"))  # a line of a mod is no command to the runner
    return 1 if status == "FAIL" else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
