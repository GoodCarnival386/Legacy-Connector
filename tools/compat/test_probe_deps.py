#!/usr/bin/env python3
"""Tests of the probe's dependency download: what resolve_probe_deps.py looks for and what fetch_probe_mods.py accepts.

run: python tools/compat/test_probe_deps.py
"""
import io
import pathlib
import sys
import unittest
import zipfile

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import fetch_probe_mods  # noqa: E402
import resolve_probe_deps  # noqa: E402


def jar(toml=None, classes=()):
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as z:
        if toml is not None:
            z.writestr("META-INF/mods.toml", toml)
        for c in classes:
            z.writestr(c, b"")
    return buf.getvalue()


TOML = '''modLoader="javafml"
[[mods]]
modId="parentmod"
[[dependencies.parentmod]]
    modId="forge"
    mandatory=true
[[dependencies.parentmod]]
    modId="libmod"
    mandatory=true
[[dependencies.parentmod]]
    modId="optionalmod"
    mandatory=false
[[dependencies.parentmod]]
    modId="clientlib"
    mandatory=true
    side="CLIENT"
'''


class OwnPackages(unittest.TestCase):
    def test_a_symbol_in_the_failing_jars_own_package_is_no_other_mods(self):
        records = [{"jar": "a.jar", "result": "unresolved", "missing": [
            "fuzs.easymagic.mixin.accessor.EnchantmentMenuAccessor.callGetEnchantmentList",   # the jar's own accessor
            "com.github.someauthor.someapi.client.Event"]}]                                     # another mod's class
        own = {"a.jar": {"fuzs.easymagic.mixin.accessor"}}
        roots = resolve_probe_deps.wanted_packages(records, lambda j: own.get(j, set()))
        self.assertEqual({"com.github.someauthor"}, set(roots))   # github is a code host: the author is the telling segment
        self.assertIn("someapi", roots["com.github.someauthor"]["terms"])
        # without the jar's packages both count, as before
        self.assertEqual(2, len(resolve_probe_deps.wanted_packages(records)))

    def test_jar_packages_lists_class_packages(self):
        tmp = pathlib.Path(__file__).with_name("_test_probe_deps.jar")
        try:
            tmp.write_bytes(jar(classes=["a/b/C.class", "a/b/D.class", "x/Y.class", "META-INF/versions/9/z/Z.class"]))
            self.assertEqual({"a.b", "x"}, resolve_probe_deps.jar_packages(tmp))
        finally:
            tmp.unlink(missing_ok=True)


class DeclaredDependencies(unittest.TestCase):
    def test_mandatory_toml_dependencies_no_jar_provides_are_wanted(self):
        jars = {"parent.jar": jar(TOML), "other.jar": jar('[[mods]]\nmodId="othermod"\n')}
        records = [{"jar": "parent.jar", "result": "unresolved", "missing": ["x.y.Z"]},
                   {"jar": "other.jar", "result": "links"}]
        self.assertEqual({"libmod": {"parent.jar"}}, resolve_probe_deps.declared_dependencies(records, jars.get))

    def test_a_dependency_another_jar_declares_is_not_wanted(self):
        jars = {"parent.jar": jar(TOML), "lib.jar": jar('[[mods]]\nmodId="libmod"\n')}
        records = [{"jar": "parent.jar", "result": "unresolved"}, {"jar": "lib.jar", "result": "links"}]
        self.assertEqual({}, resolve_probe_deps.declared_dependencies(records, jars.get))

    def test_records_with_their_own_missing_dependency_text_are_left_to_it(self):
        jars = {"parent.jar": jar(TOML)}
        records = [{"jar": "parent.jar", "result": "unresolved", "missingDependencies": ["Parent requires libmod"]}]
        self.assertEqual({}, resolve_probe_deps.declared_dependencies(records, jars.get))


def mod_jar(mcmod=None, classes=None):
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w") as z:
        if mcmod is not None:
            z.writestr("mcmod.info", mcmod)
        for name, body in (classes or {}).items():
            z.writestr(name, body)
    return buf.getvalue()


MOD = b"Lnet/minecraftforge/fml/common/Mod;"


class Candidates(unittest.TestCase):
    def test_the_jar_that_declares_the_id_beats_one_that_only_mentions_it(self):
        named = mod_jar('[{"modid": "artifacts"}]', {"artifacts/Artifacts.class": MOD + b"artifacts"})
        mentions = mod_jar('[{"modid": "treasuresmod"}]', {"com/x/treasuresmod/Main.class": MOD + b"artifacts"})
        self.assertEqual(2, resolve_probe_deps.id_match(named, "artifacts"))
        self.assertEqual(0, resolve_probe_deps.id_match(mentions, "artifacts"))
        self.assertEqual(2, resolve_probe_deps.id_match(jar(TOML), "parentmod"))
        self.assertEqual(0, resolve_probe_deps.id_match(jar(TOML), "libmod"))   # a dependency is not the jar's own id

    def test_a_jar_without_metadata_is_matched_by_its_mod_class(self):
        bare = mod_jar(None, {"a/Main.class": MOD + b"artifacts"})
        self.assertEqual(1, resolve_probe_deps.id_match(bare, "artifacts"))
        self.assertTrue(resolve_probe_deps.declares_id(bare, "artifacts"))

    def test_kotlin_runtime_packages_are_no_mods_package(self):
        records = [{"jar": "a.jar", "result": "unresolved",
                    "missing": ["kotlinx.coroutines.Job", "kotlin.jvm.functions.Function0", "com.example.thing.Api"]}]
        roots = resolve_probe_deps.wanted_packages(records)
        self.assertEqual(["com.example"], sorted(roots))


class FetchVersion(unittest.TestCase):
    def test_a_version_is_taken_by_its_game_versions_not_its_file_name(self):
        self.assertTrue(fetch_probe_mods.for_version({"game_versions": ["1.19", "1.19.2"], "files": [{"filename": "alexsmobs-1.21.1.jar"}]}, "1.19.2"))
        self.assertFalse(fetch_probe_mods.for_version({"game_versions": ["1.21.1"], "files": [{"filename": "lib-1.19.2.jar"}]}, "1.19.2"))
        self.assertFalse(fetch_probe_mods.for_version({}, "1.19.2"))


if __name__ == "__main__":
    unittest.main()
