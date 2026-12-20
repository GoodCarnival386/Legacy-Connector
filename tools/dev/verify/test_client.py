import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import client

TEXT = """# comment
mods: 1.7.10 Thaumcraft-1.7.10
mods: 1.12.2 some mod.jar
world: minecraft:normal

cmd /give @s minecraft:bow
wait 20
expect ^a :: b :: c
logabsent Stack.*Error
shot one
"""


class ParseTest(unittest.TestCase):
    def test_parse(self):
        sc = client.parse_scenario("x", TEXT)
        self.assertEqual(sc.mods, [("1.7.10", "Thaumcraft-1.7.10"), ("1.12.2", "some mod.jar")])
        self.assertEqual(sc.world, "minecraft:normal")
        self.assertEqual([s.kind for s in sc.steps], ["control", "control", "expect", "logabsent", "shot"])
        e = sc.steps[2]
        self.assertEqual((e.pattern, e.js, e.no), ("^a", "b :: c", 8))
        self.assertEqual(sc.steps[4].text, "one")

    def test_scripts(self):
        sc = client.parse_scenario("x", "mods: . kubejs-neoforge\nscript: 1.12.2 a.zs\nwait 1")
        self.assertEqual(sc.mods, [(".", "kubejs-neoforge")])
        self.assertEqual(sc.scripts, [("1.12.2", "a.zs")])
        self.assertEqual(client.parse_scenario("x", "wait 1").scripts, [])
        for bad in ["script: 1.12.2\nwait 1", "script: 1.12.2 ../a.zs\nwait 1"]:
            with self.assertRaises(client.ScenarioError, msg=bad):
                client.parse_scenario("x", bad)

    def test_data(self):
        sc = client.parse_scenario("x", "mods: b1.7.3 Millenaire_0.9_b173\ndata: Millenaire_0.9_data_b173\nwait 1")
        self.assertEqual(sc.data, ["Millenaire_0.9_data_b173"])
        self.assertEqual(client.parse_scenario("x", "wait 1").data, [])
        with self.assertRaises(client.ScenarioError):
            client.parse_scenario("x", "data:\nwait 1")

    def test_extract_data(self):
        import tempfile, zipfile
        with tempfile.TemporaryDirectory() as tmp:
            archive = os.path.join(tmp, "d.zip")
            with zipfile.ZipFile(archive, "w") as z:
                z.writestr("mod/plans/custom/", "")
                z.writestr("mod/config.txt", "a=1")
            game = os.path.join(tmp, "game")
            os.makedirs(game)
            self.assertEqual(client.extract_data(archive, game), 1)
            self.assertTrue(os.path.isdir(os.path.join(game, "mod", "plans", "custom")), "empty folders are kept")
            bad = os.path.join(tmp, "bad.zip")
            with zipfile.ZipFile(bad, "w") as z:
                z.writestr("../escape.txt", "x")
            with self.assertRaises(client.ScenarioError):
                client.extract_data(bad, game)

    def test_default_world(self):
        self.assertEqual(client.parse_scenario("x", "wait 1").world, "minecraft:flat")

    def test_errors(self):
        for bad in ["expect nothing", "expect (  :: js", "logabsent (", "mods: onlyversion\nwait 1", "# nothing"]:
            with self.assertRaises(client.ScenarioError, msg=bad):
                client.parse_scenario("x", bad)

    def test_shipped_scenarios_parse(self):
        d = os.path.join(os.path.dirname(os.path.abspath(__file__)), "scenarios")
        for f in os.listdir(d):
            with open(os.path.join(d, f), encoding="utf-8") as fh:
                client.parse_scenario(f, fh.read())


class MatchTest(unittest.TestCase):
    def test_matches(self):
        self.assertTrue(client.matches("LegacyScreen", "x.y.LegacyScreen\n"))
        self.assertTrue(client.matches("^15$", " 15 \n"))
        self.assertFalse(client.matches("^15$", "150"))
        self.assertTrue(client.matches("a.b", "a\nb"))
        self.assertFalse(client.matches("true", "none"))

    def test_log_hit(self):
        self.assertEqual(client.log_hit("Stack.*Error", "a\n  java.lang.StackOverflowError: x\nb"), "java.lang.StackOverflowError: x")
        self.assertIsNone(client.log_hit("Stack.*Error", "fine"))

    def test_control_answers(self):
        self.assertTrue(client.bad_control_answer("error: java.lang.NullPointerException"))
        self.assertTrue(client.bad_control_answer("use: no block in reach"))
        self.assertFalse(client.bad_control_answer("ok"))
        self.assertFalse(client.bad_control_answer("useitem -> SUCCESS"))

    def test_timeout_and_format(self):
        sc = client.parse_scenario("x", "holduse 300\nwait 40\ncmd /x")
        self.assertEqual([client.step_timeout(s) for s in sc.steps], [90, 64, 60])
        self.assertEqual(client.format_result("a", "PASS"), "a                      PASS")


class JarTest(unittest.TestCase):
    def test_find_jar(self):
        with tempfile.TemporaryDirectory() as d:
            os.makedirs(os.path.join(d, "sub"))
            p = os.path.join(d, "sub", "Thaumcraft-1.7.10-4.2.jar")
            open(p, "w").close()
            open(os.path.join(d, "readme.txt"), "w").close()
            self.assertEqual(client.find_jar("thaumcraft-1.7.10", [d]), p)
            self.assertIsNone(client.find_jar("nothing", [d]))


class CrashTest(unittest.TestCase):
    """A crash at mod loading leaves the game open on its error screen: the run fails on the crash report, not after the world timeout."""

    def test_crash_report_fails_a_waiting_send_at_once(self):
        import time
        with tempfile.TemporaryDirectory() as d:
            cl = client.Client(d)
            self.assertIsNone(client.crash_report(d, cl.started))
            os.makedirs(os.path.join(d, "crash-reports"))
            path = os.path.join(d, "crash-reports", "crash-fml.txt")
            with open(path, "w", encoding="utf-8") as f:
                f.write("---- Minecraft Crash Report ----\nDescription: Mod loading failures have occurred\n"
                        "-- Mod loading issue --\n\tFailure message: Mod sodium_extra requires sodium 0.8.15+mc1.21.1\n")
            t0 = time.time()
            with self.assertRaises(RuntimeError) as e:
                cl.send("js 1", 60)
            self.assertLess(time.time() - t0, 5)
            self.assertIn("crash-fml.txt", str(e.exception))
            self.assertIn("Mod sodium_extra requires sodium", str(e.exception))

    def test_an_older_crash_report_is_ignored(self):
        with tempfile.TemporaryDirectory() as d:
            os.makedirs(os.path.join(d, "crash-reports"))
            path = os.path.join(d, "crash-reports", "old.txt")
            with open(path, "w", encoding="utf-8") as f:
                f.write("Description: old\n")
            os.utime(path, (1000, 1000))
            self.assertIsNone(client.crash_report(d, 2000))
            self.assertEqual(path, client.crash_report(d, 0))
            self.assertEqual("old", client.crash_summary(path))

    def test_a_report_stamped_just_before_the_start_counts(self):
        # the file clock runs behind time.time(): a report written right after the start can be stamped a little before it
        with tempfile.TemporaryDirectory() as d:
            os.makedirs(os.path.join(d, "crash-reports"))
            path = os.path.join(d, "crash-reports", "new.txt")
            with open(path, "w", encoding="utf-8") as f:
                f.write("Description: new\n")
            os.utime(path, (1999.99, 1999.99))
            self.assertEqual(path, client.crash_report(d, 2000))


if __name__ == "__main__":
    unittest.main()
