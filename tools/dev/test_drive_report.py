#!/usr/bin/env python3
"""Tests of drive_report.py."""
import unittest

import drive_report

LOG = """[12:00:00] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE START: 3 subjects of 2 mods (a, b), 6000 ticks
[12:00:01] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE block a:machine (2 left)
[12:00:01] [Server thread/WARN] [LegacyConnector/Drive/]: DRIVE FAILED a a:machine use with iron_ingot: java.lang.NullPointerException (x is null), at a.Tile.use:12, mod a.Tile.use:12, layer org.kylebeep.legacyconnector.Bridge.call:40
[12:00:02] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE DONE: 3 subjects driven, 0 not reached, 0 cut off, 1 different failures, 100 ticks
[12:00:02] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE FAILED a a:machine use with iron_ingot: java.lang.NullPointerException (x is null), at a.Tile.use:12, mod a.Tile.use:12, layer org.kylebeep.legacyconnector.Bridge.call:40 (x4)
[12:00:02] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE GAPS == a
[12:00:02] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE GAPS   GAP     a.Block.use: block used with an empty hand (a:machine) x2, it never ran
[12:00:02] [Server thread/INFO] [LegacyConnector/Drive/]: DRIVE GAPS   suspect a.Block.onPlace: block placed by a player (a:machine) x1, it never ran
"""
OTHER = LOG.replace("FAILED a ", "FAILED b ").replace("== a", "== b").replace("a.Tile", "b.Tile").replace("a.Block", "b.Thing").replace("a:machine", "b:press")


class DriveReportTest(unittest.TestCase):
    def test_a_failure_counts_once_with_the_count_of_the_end(self):
        parsed = drive_report.parse(LOG)
        self.assertEqual([("a", "a:machine", "use with iron_ingot")], list(parsed["failures"]))
        self.assertEqual(4, list(parsed["failures"].values())[0][3])
        self.assertIsNone(parsed["unfinished"])

    def test_the_same_cause_and_method_of_two_mods_is_one_entry(self):
        unfinished, failures, sure, suspect = drive_report.rank(
            [("drive-mc1201", drive_report.parse(LOG)), ("drive-mc1710", drive_report.parse(OTHER))])
        self.assertEqual([], unfinished)
        self.assertEqual(1, len(failures))
        self.assertEqual({"a", "b"}, {m for m, _ in failures[0]["mods"]})
        self.assertEqual(8, failures[0]["count"])
        self.assertEqual([("use", "block used with an empty hand")], [e["key"] for e in sure])
        self.assertEqual(2, len(sure[0]["mods"]))
        self.assertEqual(1, len(suspect))
        text = drive_report.render((unfinished, failures, sure, suspect))
        self.assertIn("b (1.7.10)", text)
        self.assertLess(text.index("== failures"), text.index("== sure gaps"))
        self.assertLess(text.index("== sure gaps"), text.index("== suspects"))

    def test_a_run_without_an_end_names_its_last_subject(self):
        parsed = drive_report.parse("\n".join(LOG.splitlines()[:2]))
        self.assertIn("block a:machine", parsed["unfinished"])

    def test_the_driver_s_own_failure(self):
        parsed = drive_report.parse("DRIVE FAILED: the chunks of the driver's area did not load in 120 s")
        self.assertIn("did not load", parsed["unfinished"])
        self.assertEqual({}, parsed["failures"])


if __name__ == "__main__":
    unittest.main()
