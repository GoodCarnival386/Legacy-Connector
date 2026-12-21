#!/usr/bin/env python3
"""Writes loader/src/main/resources/legacyconnector/detect/notch-<version>.txt.gz for the early release versions 1.1 and 1.0.0: the obfuscated
(official "notch") class, field and method names of that Minecraft version, client and server, which the version detection fingerprints jars with.

usage: gen_notch_early.py [1.1] [1.0.0]      (default: both)

Same format and source as tools/gen_notch_125.py (Ornithe Calamus intermediary, CC0, maven.ornithemc.net; official names only, no readable names).
"""
import gzip, io, os, sys, urllib.request, zipfile

BASE = "https://maven.ornithemc.net/releases/net/ornithemc/calamus-intermediary/%(v)s-%(s)s/calamus-intermediary-%(v)s-%(s)s-v2.jar"
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "loader", "src", "main", "resources", "legacyconnector", "detect")


def rows(version, side):
    data = urllib.request.urlopen(BASE % {"v": version, "s": side}, timeout=60).read()
    text = zipfile.ZipFile(io.BytesIO(data)).read("mappings/mappings.tiny").decode().splitlines()
    owner = None
    for line in text[1:]:
        p = line.split("\t")
        if p[0] == "c":
            owner = p[1]
            yield "C", owner, None, None
        elif p[0] == "" and p[1] in ("m", "f") and owner and len(p[3]) <= 3 and not p[3].startswith("<"):
            yield p[1].upper(), owner, p[3], p[2]


def main(argv):
    for version in argv or ["1.1", "1.0.0"]:
        out = []
        for side, code in (("client", "c"), ("server", "s")):
            for kind, owner, name, desc in rows(version, side):
                out.append("\t".join([code, kind, owner] + ([name, desc] if name else [])))
        path = os.path.normpath(os.path.join(RES, "notch-%s.txt.gz" % version))
        os.makedirs(RES, exist_ok=True)
        with gzip.GzipFile(path, "wb", mtime=0) as f:
            f.write(("\n".join(out) + "\n").encode())
        print(len(out), "rows ->", path, os.path.getsize(path), "bytes")


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
