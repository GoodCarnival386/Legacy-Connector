"""python -m unittest test_world_compare (in tools/dev/verify): what two worlds of one seed are said to differ in."""
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ci_suite  # noqa: E402
import suite_jars  # noqa: E402
import world_compare  # noqa: E402

AREA = "area\ta:b\t300,300\t10\n"
ONE = AREA + "chunk\ta:b\t1,1\tminecraft:stone=5 mod:brick=3\nchunk\ta:b\t1,2\tminecraft:stone=9\nstart\ta:b\t1,1\tmod:tower\t0,0,0,5,5,5\ndone\n"
TWO = AREA + "chunk\ta:b\t1,1\tminecraft:stone=8\nchunk\ta:b\t1,2\tminecraft:stone=9\nstart\ta:b\t1,2\tmod:tower\t0,0,0,5,5,5\ndone\n"
LOG = "[x] [LegacyConnector/]: populate order: dimension 4 number %d chunk %s\n"


def compare(*files, logs=()):
    with tempfile.TemporaryDirectory() as d:
        for n, text in enumerate(files, 1):
            if text is not None:
                with open(os.path.join(d, "%d.txt" % n), "w") as f:
                    f.write(text)
        return world_compare.compare(d, 2, logs)


class Compare(unittest.TestCase):
    def test_the_same_world(self):
        self.assertEqual(([], ["a:b: 0 of 2 chunks hold other blocks", "a:b: 1 structure starts, the same"]), compare(ONE, ONE))

    def test_a_difference_is_said_and_no_problem(self):
        problems, lines = compare(ONE, TWO)
        self.assertEqual([], problems)
        self.assertEqual(["a:b: 1 of 2 chunks hold other blocks: 1,1", "a:b: blocks mod:brick 3 -> 0, minecraft:stone 14 -> 17", "a:b: chunks with blocks of mods in one world only: 1,1",
                          "a:b: 1 structure starts; other: mod:tower at 1,1, mod:tower at 1,2"], lines)

    def test_a_missing_or_shorter_fingerprint_is_a_problem(self):
        for other in (None, "", ONE.replace("done\n", ""), "done\n", ONE.replace("300,300", "9,9"), ONE.replace("chunk\ta:b\t1,2\tminecraft:stone=9\n", "")):
            self.assertEqual(1, len(compare(ONE, other)[0]), other)

    def test_the_order(self):
        a, b = LOG % (1, "0,0") + LOG % (2, "0,1") + LOG % (3, "0,2"), LOG % (1, "0,0") + LOG % (2, "0,2") + LOG % (3, "0,1")
        self.assertIn("dimension 4: the same, 3 chunks", compare(ONE, ONE, logs=(a, a))[1][-1])
        self.assertIn("3 and 3 chunks, the first 1 in the same order, 0 in one run only", compare(ONE, ONE, logs=(a, b))[1][-1])
        self.assertEqual("chunks populated more than once: launch 1, dimension 4, 0,0", compare(ONE, ONE, logs=("populate audit: dimension 4 chunk 0,0 populated 2 times\n", ""))[1][-1])


class Suites(unittest.TestCase):
    def test_a_suite_with_new_worlds_starts_twice_and_writes_them_down(self):
        found = 0
        for name in os.listdir(suite_jars.SUITES):
            text = ci_suite.read(os.path.join(suite_jars.SUITES, name))
            if ci_suite.headers(text, "fresh-world"):
                found += 1
                self.assertEqual((["yes"], ["2"]), (ci_suite.headers(text, "fresh-world"), ci_suite.headers(text, "launches")), name)
                self.assertIn("WORLD FINGERPRINT DONE", ci_suite.script_run(text)[0])
        self.assertGreaterEqual(found, 2)


if __name__ == "__main__":
    unittest.main()
