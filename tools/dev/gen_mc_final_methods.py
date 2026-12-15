#!/usr/bin/env python3
"""Writes loader/src/main/resources/legacyconnector/forward/1.20.1/mc-final-methods.txt.gz: the final instance methods of the Minecraft 1.21.1 + NeoForge
classes a mod class can extend (classes that are not final themselves; final classes are in mc-closed.txt.gz). A translated 1.20.1 mod class that overrides
one (Create's DeployerFakePlayer.eat, Placebo's DynamicRegistry.getContext) fails to load with IncompatibleClassChangeError; the translator gives its jar a
`public-f` line for that method in its access transformer (ClassShape1201), as it does for closed classes.

One line per method: owner TAB name+descriptor TAB public|protected (package-private and private methods cannot be overridden from a mod's
package; the access is kept, only `final` goes).

Only finals that are new in 1.21.1: a method of a vanilla class is listed when 1.20.1 had it (same owner, name and descriptor in Mojang's names) and it
was not final there. NeoForge's own classes have no 1.20.1 vanilla counterpart to compare with; their final methods stay listed (a 1.20.1 mod can only
have overridden one that Forge left open). The 1.20.1 side is Mojang's client jar and mappings (tools/dev/version_index.py downloads them into
build/version-index/1.20.1/, gitignored).

usage: gen_mc_final_methods.py <merged.jar> --old <dir with 1.20.1 client.jar + client.txt> [out.txt.gz]
"""
import re
import gzip
import pathlib
import struct
import sys
import zipfile

PREFIXES = ("net/minecraft/", "net/neoforged/neoforge/", "com/mojang/blaze3d/", "com/mojang/math/")
ACC_PUBLIC, ACC_PRIVATE, ACC_PROTECTED, ACC_STATIC, ACC_FINAL, ACC_INTERFACE, ACC_ENUM = 0x1, 0x2, 0x4, 0x8, 0x10, 0x200, 0x4000


def final_methods(data):
    """(class name, [name+desc of its final, non-static, non-private methods]), or None for a class a mod cannot extend."""
    pos = 8
    n = struct.unpack_from(">H", data, pos)[0]; pos += 2
    utf = {}; cls = {}
    i = 1
    while i < n:
        t = data[pos]
        if t == 1:
            ln = struct.unpack_from(">H", data, pos + 1)[0]
            utf[i] = data[pos + 3:pos + 3 + ln].decode("utf-8", "replace"); pos += 3 + ln
        elif t == 7: cls[i] = struct.unpack_from(">H", data, pos + 1)[0]; pos += 3
        elif t in (3, 4, 9, 10, 11, 12, 17, 18): pos += 5
        elif t in (5, 6): pos += 9; i += 1
        elif t in (8, 16, 19, 20): pos += 3
        elif t == 15: pos += 4
        else: raise ValueError(t)
        i += 1
    acc, this, _sup = struct.unpack_from(">HHH", data, pos); pos += 6
    name = utf[cls[this]]
    if acc & (ACC_INTERFACE | ACC_FINAL | ACC_ENUM): return None
    ifaces = struct.unpack_from(">H", data, pos)[0]; pos += 2 + 2 * ifaces

    def members(pos, keep):
        count = struct.unpack_from(">H", data, pos)[0]; pos += 2
        out = []
        for _ in range(count):
            macc, mname, mdesc, attrs = struct.unpack_from(">HHHH", data, pos); pos += 8
            for _ in range(attrs):
                ln = struct.unpack_from(">I", data, pos + 2)[0]; pos += 6 + ln
            if keep and macc & ACC_FINAL and not macc & ACC_STATIC and macc & (ACC_PUBLIC | ACC_PROTECTED) and utf[mname] != "<init>":
                out.append(utf[mname] + utf[mdesc] + "\t" + ("public" if macc & ACC_PUBLIC else "protected"))
        return pos, out

    pos, _ = members(pos, False)  # fields
    _, methods = members(pos, True)
    return name, methods


PRIM = {"void": "V", "boolean": "Z", "byte": "B", "char": "C", "short": "S", "int": "I", "long": "J", "float": "F", "double": "D"}


def jtype(t, cmap=None):
    dims = 0
    while t.endswith("[]"):
        dims += 1; t = t[:-2]
    if t in PRIM: return "[" * dims + PRIM[t]
    name = t.replace(".", "/")
    if cmap is not None: name = cmap.get(name, name)
    return "[" * dims + "L" + name + ";"


def old_methods(old_dir):
    """1.20.1 vanilla: {(mojang owner, name+mojang desc): final?} from Mojang's mappings and the obfuscated client jar."""
    maps = pathlib.Path(old_dir) / "client.txt"
    cls_re = re.compile(r"^(\S+) -> (\S+):$")
    meth_re = re.compile(r"^\s+(?:\d+:\d+:)?(\S+) (\S+)\((.*)\)(?::\d+:\d+)? -> (\S+)$")
    to_obf, rows, cur = {}, [], None
    for line in open(maps, encoding="utf-8"):
        line = line.rstrip("\n")
        if not line or line.startswith("#"): continue
        m = cls_re.match(line)
        if m:
            cur = m.group(1).replace(".", "/"); to_obf[cur] = m.group(2).replace(".", "/"); continue
        m = meth_re.match(line)
        if m and cur is not None: rows.append((cur, m.group(2), m.group(3), m.group(1), m.group(4)))
    by_obf = {}  # (obf owner, obf name, obf desc) -> (mojang owner, name+desc)
    for owner, name, args, ret, obf in rows:
        a = [x for x in args.split(",") if x]
        moj = "(" + "".join(jtype(x) for x in a) + ")" + jtype(ret)
        od = "(" + "".join(jtype(x, to_obf) for x in a) + ")" + jtype(ret, to_obf)
        by_obf[(to_obf[owner], obf, od)] = (owner, name + moj)
    out = {}
    with zipfile.ZipFile(pathlib.Path(old_dir) / "client.jar") as z:
        for nm in z.namelist():
            if not nm.endswith(".class"): continue
            try: owner, methods = all_methods(z.read(nm))
            except Exception: continue
            for mname, mdesc, macc in methods:
                key = by_obf.get((owner, mname, mdesc))
                if key is None and mname in ("<init>", "<clinit>"): continue
                if key is None: continue
                out[key] = bool(macc & ACC_FINAL)
    return out


def all_methods(data):
    """(class name, [(name, desc, access)]) of every method of a class file."""
    pos = 8
    n = struct.unpack_from(">H", data, pos)[0]; pos += 2
    utf = {}; cls = {}
    i = 1
    while i < n:
        t = data[pos]
        if t == 1:
            ln = struct.unpack_from(">H", data, pos + 1)[0]
            utf[i] = data[pos + 3:pos + 3 + ln].decode("utf-8", "replace"); pos += 3 + ln
        elif t == 7: cls[i] = struct.unpack_from(">H", data, pos + 1)[0]; pos += 3
        elif t in (3, 4, 9, 10, 11, 12, 17, 18): pos += 5
        elif t in (5, 6): pos += 9; i += 1
        elif t in (8, 16, 19, 20): pos += 3
        elif t == 15: pos += 4
        else: raise ValueError(t)
        i += 1
    _acc, this, _sup = struct.unpack_from(">HHH", data, pos); pos += 6
    ifaces = struct.unpack_from(">H", data, pos)[0]; pos += 2 + 2 * ifaces
    result = []
    for kind in (0, 1):
        count = struct.unpack_from(">H", data, pos)[0]; pos += 2
        for _ in range(count):
            macc, mname, mdesc, attrs = struct.unpack_from(">HHHH", data, pos); pos += 8
            for _ in range(attrs):
                ln = struct.unpack_from(">I", data, pos + 2)[0]; pos += 6 + ln
            if kind == 1: result.append((utf[mname], utf[mdesc], macc))
    return utf[cls[this]], result


def main():
    args = sys.argv[1:]
    if "--old" not in args or len(args) < 3:
        sys.exit(__doc__)
    k = args.index("--old")
    old_dir = args[k + 1]
    del args[k:k + 2]
    old = old_methods(old_dir)
    root = pathlib.Path(__file__).resolve().parents[2]
    out = args[1] if len(args) > 1 else str(root / "loader/src/main/resources/legacyconnector/forward/1.20.1/mc-final-methods.txt.gz")
    sys.argv = [sys.argv[0], args[0]]
    dropped = 0
    lines = []
    with zipfile.ZipFile(sys.argv[1]) as z:
        for nm in z.namelist():
            if not nm.endswith(".class") or not nm.startswith(PREFIXES): continue
            try:
                r = final_methods(z.read(nm))
            except Exception:
                continue
            if r is None or r[0].rsplit("$", 1)[-1].isdigit(): continue  # not extendable, anonymous
            for m in r[1]:
                if not r[0].startswith("net/neoforged/"):
                    was_final = old.get((r[0], m.split("\t")[0]))
                    if was_final is None or was_final:  # not in 1.20.1, or already final there
                        dropped += 1
                        continue
                lines.append(r[0] + "\t" + m)
    lines.sort()
    with gzip.open(out, "wt", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(lines) + "\n")
    print(len(lines), "final methods new in 1.21.1 ->", out, f"({dropped} left out: absent from or already final in 1.20.1)")


main()
