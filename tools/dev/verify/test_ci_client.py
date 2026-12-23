"""python -m unittest test_ci_client (in tools/dev/verify): the client pilot's verdict and pins, without a download, Gradle or a game."""
import os
import re
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import ci_client  # noqa: E402
import client  # noqa: E402

TEXT = "mods: 1.7.10 Foo\ncmd /time set day\nexpect ^a$ :: 'a'\nshot x\nexpect ^b$ :: 'b'\n"
SC = client.parse_scenario("s", TEXT)
SEEN = "=== scenario s\n  expect line 3 -> a\n  expect line 5 -> b\n"


def bad(code=0, output=SEEN, results="s                      PASS\n", log="x", crashes=(), sc=SC):
    return ci_client.judge("s", sc, code, output, results, log, list(crashes))[0]


class Judge(unittest.TestCase):
    def test_a_pass(self):
        self.assertEqual([], bad())

    def test_never_a_pass(self):
        for case in (dict(code=None), dict(code=1), dict(results=""), dict(results="s   SKIP missing: Foo\n"), dict(results="s   FAIL step\n"), dict(results="s2  PASS\n"),
                     dict(output=""), dict(output="  expect line 3 -> a\n"), dict(log=""), dict(crashes=["boom"]),
                     dict(sc=client.parse_scenario("s", "mods: 1.7.10 Foo\nshot x\n"))):
            self.assertTrue(bad(**case), case)


class Pins(unittest.TestCase):
    def test_every_pinned_scenario_can_run_and_be_judged(self):
        self.assertIn("thermal1201", ci_client.known())
        for name in ci_client.known():
            with open(os.path.join(ci_client.SCENARIOS, name + ".txt"), encoding="utf-8") as f:
                self.assertEqual([], ci_client.problems(name, client.parse_scenario(name, f.read())))

    def test_unknown_names_are_refused(self):
        for name in ("nosuch", "../thermal1201", "thermal1201;id", "$(id)", ""):
            err, sys.stderr = sys.stderr, open(os.devnull, "w")
            try:
                self.assertEqual(2, ci_client.main(["x", name]))
            finally:
                sys.stderr.close()
                sys.stderr = err

    def test_the_workflow_uploads_no_picture_and_pastes_no_input(self):
        with open(os.path.join(ci_client.ROOT, ".github", "workflows", "client-scenario.yml"), encoding="utf-8") as f:
            text = f.read()
        self.assertEqual(["result.json", "report.md", "log.txt"], re.findall(r"^ +build/ci-client/(\S+)$", text, re.M))
        self.assertNotIn("actions/cache", text)
        self.assertNotRegex(text, r"(?m)^\s*(?:schedule|push|pull_request\w*):")
        self.assertEqual(2, text.count("${{ inputs."))
        self.assertEqual(2, len(re.findall(r"(?m)^ +CLIENT_SCENARIO: \$\{\{ inputs\.scenario \}\}$", text)))


if __name__ == "__main__":
    unittest.main()
