#!/usr/bin/env python3
"""The audit worklist a probe run writes: from the records in memory (relabelled versions), one row per finding, counted per mod."""
import pathlib, sys, tempfile, unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import audit_report


def record(mc, name):
    return {"mc": mc, "mods": [{"id": name, "name": name}], "audit": {"kinds": {"override-never-called": [{"member": "a.B.c()V", "sites": 1}]}}}


class AuditWorklist(unittest.TestCase):
    def test_written_for_the_probed_version_only(self):
        with tempfile.TemporaryDirectory() as d:
            path, mods = audit_report.write_worklist([record("1.8.9", "one"), record("1.8.9", "two"), record("1.12.2", "other")], "1.8.9", d)
            self.assertEqual((path.name, mods), ("audit-worklist-1.8.9.tsv", 2))
            self.assertEqual(path.read_text(encoding="utf-8").splitlines()[1].split("\t")[:3], ["override-never-called", "a.B.c()V", "2"])

    def test_nothing_without_an_audit(self):
        with tempfile.TemporaryDirectory() as d:
            self.assertIsNone(audit_report.write_worklist([{"mc": "1.7.10", "mods": [{"id": "x"}]}], "1.7.10", d))
            self.assertEqual(list(pathlib.Path(d).iterdir()), [])


if __name__ == "__main__":
    unittest.main()
