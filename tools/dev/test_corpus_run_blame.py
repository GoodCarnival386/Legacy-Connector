import os
import tempfile
import unittest
import zipfile

import corpus_run_1201 as cr


def jar(dirname, name, mod_id, classes):
    p = os.path.join(dirname, name)
    with zipfile.ZipFile(p, "w") as z:
        z.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="%s"\n' % mod_id)
        for c in classes:
            z.writestr(c + ".class", b"")
    return p


class BlameTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.dir = tempfile.mkdtemp()
        cls.lib = jar(cls.dir, "lib.jar", "lib", ["net/example/lib/api/Config"])
        cls.dep = jar(cls.dir, "dep.jar", "dep", ["org/example/dep/Dep"])
        cls.user = jar(cls.dir, "user.jar", "user", ["org/example/user/Thing"])
        # "user" is a native library that brings "lib" along: only its own build may be blamed
        cls.natives = {"lib": [cls.lib], "user": [cls.user, cls.lib]}

    def test_missing_member_of_a_native_class(self):
        trace = "java.lang.NoSuchMethodError: 'void net.example.lib.api.Config.register(java.lang.String)' | at TRANSFORMER/mod@1/mod.Main.<init>(Main.java:1)"
        self.assertEqual(["lib"], cr.blamed_natives(trace, self.natives))

    def test_exception_thrown_inside_the_native_mod(self):
        trace = ("java.lang.ExceptionInInitializerError: null | Caused by: java.lang.IllegalArgumentException: Class mod.Cfg is missing a @Config annotation"
                 " | at TRANSFORMER/lib@21.0/net.example.lib.api.Config.check(Config.java:9)")
        self.assertEqual(["lib"], cr.blamed_natives(trace, self.natives))

    def test_vanilla_and_layer_classes_blame_nobody(self):
        trace = "java.lang.NoSuchMethodError: 'void net.minecraft.world.level.block.Block.foo(net.minecraft.core.BlockPos)' | at TRANSFORMER/mod@1/mod.Main.<init>(Main.java:1)"
        self.assertEqual([], cr.blamed_natives(trace, self.natives))
        self.assertEqual([], cr.blamed_natives("", self.natives))


if __name__ == "__main__":
    unittest.main()


class PackLibraryTest(unittest.TestCase):
    def test_undeclared_use_of_a_declared_pack_library(self):
        import pathlib
        d = tempfile.mkdtemp()
        lib = pathlib.Path(d, "gecko.jar")
        with zipfile.ZipFile(lib, "w") as z:
            z.writestr("software/bernie/geckolib3/core/IAnimatable.class", b"")
            z.writestr("net/minecraft/shadow/Skip.class", b"")
        user = pathlib.Path(d, "user.jar")
        with zipfile.ZipFile(user, "w") as z:
            z.writestr("org/example/user/Mob.class", b"\x01software/bernie/geckolib3/core/IAnimatable")
        other = pathlib.Path(d, "other.jar")
        with zipfile.ZipFile(other, "w") as z:
            z.writestr("org/example/other/Thing.class", b"")
        index = {lib: {"ids": {"gecko"}, "deps": set()}, user: {"ids": {"user"}, "deps": set()},
                 other: {"ids": {"other"}, "deps": {"gecko"}}}   # "other" declares the library, "user" only uses it
        pk = cr.pack_library_packages(index, {})
        self.assertEqual({"gecko": {"software/bernie/geckolib3"}}, pk)
        self.assertEqual({"gecko"}, cr.implicit_deps(user, {"user"}, pk, {}))
        # a library nobody declares is not one (no package scan), and libraries.tsv ids are left to lib_packages
        self.assertEqual({}, cr.pack_library_packages(index, {"gecko": "x"}))
