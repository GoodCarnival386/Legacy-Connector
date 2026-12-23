import os, sys, unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from check_layer_priority import source_priority


class SourcePriorityTest(unittest.TestCase):
    def test_priority(self):
        self.assertEqual(source_priority("@Mixin(value = Level.class, priority = 1100)\nclass A {}", 1000), 1100)
        self.assertEqual(source_priority("@Mixin(\n  priority = 900,\n  targets = {\"a.B\", \"a.C\"})", 1000), 900)

    def test_default(self):
        self.assertEqual(source_priority("/** {@code @Mixin(priority = 5)} */\n@Mixin(Level.class)\nclass A { @Inject(method = \"a\") void b() {} }", 1000), 1000)

    def test_unknown(self):
        self.assertIsNone(source_priority("@Mixin(value = Level.class, priority = Order.LATE)", 1000))
        self.assertIsNone(source_priority("class A {}", 1000))


if __name__ == "__main__":
    unittest.main()
