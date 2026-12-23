#!/usr/bin/env python3
"""One client scenario on a machine without our jar folders and without a screen (.github/workflows/client-scenario.yml), a pilot: downloads the
scenario's pinned jars (jars/client/<scenario>.json), runs tools/dev/verify/client.py for it under the X display it is started in (xvfb-run) and
judges the run by the scenario's own steps.

usage: xvfb-run ... python3 tools/dev/verify/ci_client.py <scenario>       exit 0 only when client.py says PASS and every expect line got its answer
       python3 tools/dev/verify/ci_client.py --check <scenario>             offline: is it pinned, and can it be judged here

SKIP, a timeout, no result, a crash report, a missing game log or an expect line without an answer is a failure. No performance mods (NOPERF=1),
no sound (quick-shots.sh sets OpenAL's null driver). Published in build/ci-client/: result.json, report.md and a trimmed log. The screenshots show
the mods' textures: they are only counted and never leave the machine, so a scenario judged by looking at its pictures proves nothing here.
"""
import glob
import json
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import ci_suite  # noqa: E402
import suite_jars  # noqa: E402

ROOT = ci_suite.ROOT
SCENARIOS = os.path.join(HERE, "scenarios")
OUT = os.path.join(ROOT, "build", "ci-client")
RUN_TIMEOUT = 3000  # seconds, the client's start included; the workflow's own limit lies above it
SEEN = re.compile(r"^  expect line (\d+) -> (.*)$", re.M)


def known():
    names = [os.path.basename(p)[:-5] for p in glob.glob(os.path.join(suite_jars.CLIENT, "*.json"))]
    return sorted(n for n in names if suite_jars.NAME.match(n) and os.path.isfile(os.path.join(SCENARIOS, n + ".txt")))


def manifest(name):
    with open(os.path.join(suite_jars.CLIENT, name + ".json"), encoding="utf-8") as f:
        return json.load(f)


def problems(name, sc):
    """Why this scenario cannot run here."""
    doc = manifest(name)
    out = suite_jars.bad_entries(name, doc)
    if doc["missing"] or sorted(e["line"] for e in doc["jars"]) != sorted(map(list, sc.mods)):
        out.append("%s: the scenario's mods changed since its jars were pinned (suite_jars.py pin-client)" % name)
    if sc.server is not None or sc.scripts or sc.data:
        out.append("%s: scenarios with a server, scripts or data are not part of the pilot" % name)
    if not any(st.kind == "expect" for st in sc.steps):
        out.append("%s: no expect line, nothing here could judge it" % name)
    return out


def judge(name, sc, code, output, results, log, crashes):
    """(problems, rows): code is client.py's exit code or None for a timeout, results the text of its report.txt."""
    out = []
    if code is None:
        out.append("timed out after %ds" % RUN_TIMEOUT)
    elif code != 0:
        out.append("client.py ended with code %d" % code)
    line = next((l for l in results.splitlines() if l.split()[:1] == [name]), "")
    if line.split()[1:] != ["PASS"]:
        out.append("result: " + (line or "none"))
    if not log.strip():
        out.append("no game log")
    out += ["crash report: " + c for c in crashes]
    seen = {int(n): answer for n, answer in SEEN.findall(output)}
    rows = [(st.no, st.pattern, seen.get(st.no)) for st in sc.steps if st.kind == "expect"]
    out += ["expect line %d got no matching answer" % no for no, _, answer in rows if answer is None]
    if not rows:
        out.append("no expect line")
    return out, rows


def report(name, bad, rows, notes):
    cell = ci_suite.cell
    lines = ["## client scenario %s: %s" % (name, "FAIL" if bad else "PASS"), ""]
    lines += ["- FAILED: " + cell(b) for b in bad] + ["- " + cell(n) for n in notes]
    lines += ["", "| line | expected | answer |", "|---|---|---|"]
    lines += ["| %d | %s | %s |" % (no, cell(getattr(p, "pattern", p)), cell(a if a is not None else "none")) for no, p, a in rows]
    return "\n".join(lines) + "\n"


def main(argv):
    check = argv[1:2] == ["--check"]  # only whether the scenario can run here
    argv = argv[:1] + argv[2:] if check else argv
    if len(argv) != 2 or not suite_jars.NAME.match(argv[1]) or argv[1] not in known():
        sys.stderr.write(__doc__ + "\nknown scenarios: " + " ".join(known()) + "\n")
        return 2
    name = argv[1]
    if not check and sys.platform.startswith("linux") and not os.environ.get("DISPLAY"):
        print("no DISPLAY: start this under xvfb-run", file=sys.stderr)
        return 2
    jars = os.path.join(ROOT, "test-mods-ci", "client-" + name)  # gitignored
    os.environ.update(NOPERF="1", JAR_ROOT=ROOT, SEARCH_EXTRA=jars, ALSOFT_DRIVERS="null", PYTHONUNBUFFERED="1")
    for key in ("VERIFY_EXTRA", "VERIFY_KEEP_SAVES", "VERIFY_CLIENT_DIR", "VERIFY_CLIENT_GRADLE", "LAUNCH_FILE"):
        os.environ.pop(key, None)
    import client  # reads the environment above when it is loaded
    with open(os.path.join(SCENARIOS, name + ".txt"), encoding="utf-8") as f:
        sc = client.parse_scenario(name, f.read())
    bad = problems(name, sc)
    if bad:
        raise SystemExit("; ".join(bad))
    if check:
        print("%s: %d pinned jar(s), %d expect line(s)" % (name, len(manifest(name)["jars"]), sum(st.kind == "expect" for st in sc.steps)))
        return 0
    os.makedirs(OUT, exist_ok=True)
    for old in os.listdir(OUT):
        os.remove(os.path.join(OUT, old))
    suite_jars.download(manifest(name), jars)
    picked = [(ver, os.path.basename(path)) for ver, path in client.resolve(sc)[0]]
    want = {tuple(e["line"]): (e["line"][0], e["file"]) for e in manifest(name)["jars"]}
    if picked != [want[m] for m in map(tuple, sc.mods)]:
        raise SystemExit("client.py would not take the pinned files: %s" % picked)
    work = os.path.join(ROOT, "build", "devtools", "verify-client")
    results = os.path.join(work, "report.txt")
    if os.path.isfile(results):
        os.remove(results)
    game = os.path.join(client.CLIENT_DIR, name)
    printed = os.path.join(work, name + "-output.txt")
    os.makedirs(work, exist_ok=True)
    with open(printed, "w", encoding="utf-8") as f:
        try:
            code = subprocess.run([sys.executable, os.path.join(HERE, "client.py"), "run", name], cwd=ROOT, stdout=f, stderr=subprocess.STDOUT,
                                  timeout=RUN_TIMEOUT).returncode
        except subprocess.TimeoutExpired:
            code = None
            client.kill_client(game)
    read = ci_suite.read
    output, log = read(printed), read(os.path.join(game, "logs", "latest.log"))
    crashes = sorted(glob.glob(os.path.join(game, "crash-reports", "*.txt")))
    bad, rows = judge(name, sc, code, output, read(results), log, [client.crash_summary(c) or os.path.basename(c) for c in crashes])
    notes = ["%d screenshot(s) taken, not published" % len(glob.glob(os.path.join(work, name, "*.png")))]
    notes += [m.group(0) for m in re.finditer(r"=== \d+ legacy mod\(s\) failed to load[^\n]*", log)][:1]
    summary = report(name, bad, rows, notes)
    with open(os.path.join(OUT, "result.json"), "w", encoding="utf-8") as f:
        json.dump({"scenario": name, "status": "FAIL" if bad else "PASS", "problems": bad, "expects": [[no, a] for no, _, a in rows]}, f, indent=1)
    with open(os.path.join(OUT, "report.md"), "w", encoding="utf-8") as f:
        f.write(summary)
    start = "" if log else read(os.path.join(work, "launch", "gradle.log"))[-10000:] + read(os.path.join(work, name, "gradle.log"))[-10000:]
    with open(os.path.join(OUT, "log.txt"), "w", encoding="utf-8") as f:
        f.write("client.py:\n" + "\n".join(l[:ci_suite.LINE_CHARS] for l in output.splitlines()[-400:]) + "\n\ngame:\n" + ci_suite.trim(log)
                + "".join("\ncrash report:\n" + ci_suite.trim(read(c)) for c in crashes[:3]) + start)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as f:
            f.write(summary)
    print(summary.replace("::", ": :"))
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
