#!/usr/bin/env python3
"""Compares two fresh worlds of one seed: what tools/dev/server-scripts/scenarios/world-fingerprint.js wrote in each launch of a suite with
`# fresh-world: yes`, and the order the chunks of 1.12.2 dimensions were populated in (LC_POPULATE_AUDIT=1).

  world_compare.py <fingerprint folder> [<game log of launch 1> <game log of launch 2> ...]      after a run: run-verify/<suite>/fingerprint and
                                                                                         build/devtools/verify-<suite>-gradle.log, -gradle-launch2.log

A difference is reported and is no failure: the order chunks are populated in may differ between runs, and with it what a generator that reaches into its
neighbours leaves (docs/wiki/World-Generation.md, "Same seed, same place?"). Exit 1 only when a launch wrote no complete file or not the same area.
"""
import os
import re
import sys

ORDER = re.compile(r"populate order: dimension (-?\d+) number \d+ chunk (-?\d+,-?\d+)")
TWICE = re.compile(r"populate audit: dimension (-?\d+) chunk (-?\d+,-?\d+) populated \d+ times")
SHOWN = 12


def load(path):
    """(areas {dim: text}, blocks {dim: {chunk: {id: count}}}, starts {dim: {(chunk, id): box}}, complete)"""
    areas, blocks, starts, complete = {}, {}, {}, False
    with open(path, encoding="utf-8") as f:
        for line in f:
            p = line.rstrip("\n").split("\t")
            if p[0] == "area":
                areas[p[1]] = " ".join(p[2:])
            elif p[0] == "chunk":
                blocks.setdefault(p[1], {})[p[2]] = {k: int(n) for k, _, n in (e.rpartition("=") for e in p[3].split())}
            elif p[0] == "start":
                starts.setdefault(p[1], {})[p[2], p[3]] = p[4]
            elif p[0] == "done":
                complete = True
    return areas, blocks, starts, complete


def some(items):
    items = list(items)
    return ", ".join(items[:SHOWN]) + (", ... (%d)" % len(items) if len(items) > SHOWN else "")


def orders(log):
    """{dimension: chunks in the order they were populated}"""
    out = {}
    for dim, chunk in ORDER.findall(log):
        out.setdefault(dim, []).append(chunk)
    return out


def compare_blocks(dim, one, two, head):
    """Lines about one dimension: chunks with other counts, the blocks that differ, structure starts."""
    (_, a, sa, _), (_, b, sb, _) = one, two
    a, b, sa, sb = a.get(dim, {}), b.get(dim, {}), sa.get(dim, {}), sb.get(dim, {})
    both = [c for c in a if c in b]
    differ = [c for c in both if a[c] != b[c]]
    total = lambda chunks: {k: sum(c.get(k, 0) for c in chunks) for k in sorted({k for c in chunks for k in c})}
    ta, tb = total([a[c] for c in both]), total([b[c] for c in both])
    ids = {k for c in differ for k in set(a[c]) | set(b[c]) if a[c].get(k, 0) != b[c].get(k, 0)}
    # blocks of mods first: their places are what players see move
    ranked = sorted(ids, key=lambda k: (k.startswith("minecraft:"), -abs(ta.get(k, 0) - tb.get(k, 0)), k))
    out = ["%s: %d of %d chunks hold other blocks%s" % (head, len(differ), len(both), "" if not differ else ": " + some(differ))]
    if ids:
        out.append("%s: blocks %s" % (head, some("%s %d -> %d" % (k, ta.get(k, 0), tb.get(k, 0)) for k in ranked)))
    mods = lambda chunks: {c for c in both if any(not k.startswith("minecraft:") for k in chunks[c])}
    if mods(a) != mods(b):
        out.append("%s: chunks with blocks of mods in one world only: %s" % (head, some(sorted(mods(a) ^ mods(b)))))
    moved = sorted(k for k in set(sa) | set(sb) if sa.get(k) != sb.get(k))
    out.append("%s: %d structure starts%s" % (head, len(sa), ", the same" if not moved else "; other: " + some("%s at %s" % (s, c) for c, s in moved)))
    return out


def compare(folder, launches, logs=()):
    """(problems, lines): each launch after the first against the first."""
    problems, lines, worlds = [], [], []
    for n in range(1, launches + 1):
        path = os.path.join(folder, "%d.txt" % n)
        world = load(path) if os.path.isfile(path) else None
        if world is None or not world[3] or not world[0]:
            problems.append("launch %d wrote no complete world fingerprint" % n)
        worlds.append(world)
    if problems:
        return problems, lines
    first = worlds[0]
    for n, world in enumerate(worlds[1:], 2):
        if world[0] != first[0]:
            problems.append("launch %d wrote another area: %s, launch 1 %s" % (n, world[0], first[0]))
            continue
        for dim in first[0]:
            head = dim if launches == 2 else "%s, launch %d" % (dim, n)
            if set(first[1].get(dim, {})) != set(world[1].get(dim, {})):
                problems.append("%s: not the same chunks were finished" % head)
            lines += compare_blocks(dim, first, world, head)
    read = [orders(log) for log in logs]
    for n, other in enumerate(read[1:], 2):
        for dim in sorted(set(read[0]) | set(other), key=int):
            a, b = read[0].get(dim, []), other.get(dim, [])
            at = next((i for i, (x, y) in enumerate(zip(a, b)) if x != y), min(len(a), len(b)))
            lines.append("populate order of 1.12.2 dimension %s: %s" % (dim, "the same, %d chunks" % len(a) if a == b else "%d and %d chunks, the first %d in the same order, %d in one run only"
                                                                    % (len(a), len(b), at, len(set(a) ^ set(b)))))
    twice = ["launch %d, dimension %s, %s" % (n, d, c) for n, log in enumerate(logs, 1) for d, c in dict.fromkeys(TWICE.findall(log))]
    if twice:
        lines.append("chunks populated more than once: " + some(twice))
    return problems, lines


def main(argv):
    if len(argv) < 2:
        sys.stderr.write(__doc__)
        return 2
    logs = []
    for path in argv[2:]:
        with open(path, encoding="utf-8", errors="replace") as f:
            logs.append(f.read())
    problems, lines = compare(argv[1], max(2, len(logs)), logs)
    print("\n".join(["PROBLEM: " + p for p in problems] + lines))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
