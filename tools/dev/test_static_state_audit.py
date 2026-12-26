"""python -m unittest tools/dev/test_static_state_audit.py: which clears count for a static collection whose entries hold a world."""
import os, sys, tempfile, unittest
from unittest import mock

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import static_state_audit as audit

SOURCE = """package made;

public class Made {
    private record Waiting(World world, long at) {}

    private static final java.util.concurrent.ConcurrentHashMap<java.util.UUID, Waiting> WAITING = new java.util.concurrent.ConcurrentHashMap<>();

%s
    static void joined(java.util.UUID id) {
        WAITING.remove(id);
    }

    static void expire(long now) {
        WAITING.values().removeIf(w -> now - w.at > 100);
    }
}
"""


def lifecycle(extra, entry="World world"):
    with tempfile.TemporaryDirectory() as tmp:
        base = os.path.join(tmp, "src", "main", "java")
        os.makedirs(os.path.join(base, "made"))
        with open(os.path.join(base, "made", "Made.java"), "w", encoding="utf-8") as f:
            f.write((SOURCE % extra).replace("World world", entry))
        out = os.path.join(tmp, "out.tsv")
        with mock.patch.multiple(audit, ROOT=tmp, SRC_DIRS=[base], REVIEWED=os.path.join(tmp, "none.tsv")), mock.patch.object(sys, "argv", ["audit", "--out", out]), \
                mock.patch("builtins.print"):
            audit.main()
        with open(out, encoding="utf-8") as f:
            return {r.split("\t")[1]: r.split("\t")[4] for r in f.read().splitlines()[1:]}.get("WAITING")


class Consumed(unittest.TestCase):
    def test_entries_that_only_leave_one_by_one(self):
        self.assertEqual("consumed", lifecycle(""))

    def test_a_reset_at_the_end_of_the_world(self):
        self.assertEqual("cleared", lifecycle("    static {\n        WorldStateReset.onServerStopped(WAITING::clear);\n    }\n"))
        self.assertEqual("cleared", lifecycle("    static {\n        LevelReleases.onLevelUnload(l -> WAITING.values().removeIf(w -> w.world == l));\n    }\n"))

    def test_entries_that_hold_no_world(self):
        self.assertNotEqual("consumed", lifecycle("", "String name"))


if __name__ == "__main__":
    unittest.main()
