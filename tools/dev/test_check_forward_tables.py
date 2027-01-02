import pathlib, sys, tempfile, unittest
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import check_forward_tables as check

A = "a/Rules"


class ForwardTablesTest(unittest.TestCase):
    def test_a_call_left_between_two_versions(self):
        first = [A, "register", "(I)V", "=args", "0,Helper.of@", "(IJ)V"]
        later = [A, "register", "(IJ)V", "Helper", "register", "(IJ)V"]
        self.assertEqual(1, len(check.halfway([("1.15.2", [(1, first)]), ("1.20.1", [(1, later)])])))
        self.assertEqual([], check.halfway([("1.15.2", [(1, later)]), ("1.20.1", [(1, [A, "other", "()V", "=", "last", "-"])])]))

    def test_constructors_go_on_from_row_to_row(self):
        first = [A, "<init>", "(I)V", "=args", "0,Helper.of@", "(IJ)V"]
        later = [A, "<init>", "(IJ)V", "Helper", "make", "(IJ)La/Rules;"]
        self.assertEqual([], check.halfway([("1.15.2", [(1, first)]), ("1.20.1", [(1, later)])]))

    def test_the_helper_after_a_constructor_takes_objects(self):
        check._sources["org/kylebeep/T"] = "public static void size(Entity entity, float width) {}\n    public static void made(Object made, Object id, float width) {}"
        row = lambda method, args: [A, "<init>", "(Lb/Id;F)V", "=args", ";org/kylebeep/T." + method + "@" + args, "()V"]
        self.assertIsNotNone(check.hook_wrong(row("size", "1")))
        self.assertIsNone(check.hook_wrong(row("made", "0+1")))

    def scan_of(self, stage, tables):
        """The problems of a stage made of these tables alone."""
        with tempfile.TemporaryDirectory() as d:
            (pathlib.Path(d) / stage).mkdir()
            for name, lines in tables.items():
                (pathlib.Path(d) / stage / name).write_text("".join("\t".join(l) + "\n" for l in lines), encoding="utf-8")
            old, check.FWD = check.FWD, pathlib.Path(d)
            try:
                return check.scan()
            finally:
                check.FWD = old

    def test_the_same_bridge_twice_in_a_stage(self):
        row = [A, "old", "(I)Z", "now", "(JI)Z", "1", "-", "-"]
        found = self.scan_of("1.13.2", {"mc-bridges.tsv": [row], "lib-bridges.tsv": [row[:5] + ["0", "-", "-"]]})
        self.assertEqual([f"dup\t1.13.2/lib-bridges.tsv\t{A} old(I)Z now(JI)Z"], [p for p in found if p.startswith("dup")])
        found = self.scan_of("1.13.2", {"mc-bridges.tsv": [row, row[:3] + ["other"] + row[4:]]})
        self.assertEqual([], [p for p in found if p.startswith("dup")])

    def test_a_helper_takes_another_client_class_than_the_owner(self):
        owner, base = "net/minecraft/client/model/ZombieModel", "net/minecraft/client/model/HumanoidModel"
        row = lambda receiver: [owner, "anim", "(F)V", "Model", "anim", f"(L{receiver};F)V"]
        self.assertEqual(base, check.other_client_receiver(row(base)))
        self.assertIsNone(check.other_client_receiver(row(owner)))
        self.assertIsNone(check.other_client_receiver(row("java/lang/Object")))
        self.assertIsNone(check.other_client_receiver([owner, "anim", "(F)V", "Model", "anim", f"(L{base};)V"]))   # a static call
        found = self.scan_of("1.14.4", {"mc-calls.tsv": [row(base)]})
        self.assertEqual(1, len([p for p in found if p.startswith("clientreceiver")]))

    def test_a_config_helper_in_a_class_that_names_the_game(self):
        check._sources["org/kylebeep/Names"] = "public static void reload(net.minecraft.client.Minecraft mc) {}\n    public static Object format(Object spec) {}"
        check._sources["org/kylebeep/Clean"] = "/** {@link net.minecraft.client.Minecraft} */\n    String s = \"net.minecraft.world.Level\"; // net.minecraft.X\n    public static java.util.Optional<java.util.function.Supplier<net.minecraft.client.Minecraft>> format(Object spec) {}"
        row = lambda cls: ["net/neoforged/neoforge/common/ModConfigSpec.configFormat()Lx/F;", f"org/kylebeep/{cls}.format"]
        for cls, count in (("Names", 1), ("Clean", 0)):
            found = self.scan_of("1.16.5", {"forge-call-rewrites.tsv": [row(cls)]})
            self.assertEqual(count, len([p for p in found if p.startswith("clientnamed")]), cls)


if __name__ == "__main__":
    unittest.main()
