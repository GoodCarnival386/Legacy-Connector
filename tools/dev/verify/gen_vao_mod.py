#!/usr/bin/env python3
"""Builds the test mod of scenario vao1122: a Forge 1.12.2 jar of our own code that does in RenderWorldLastEvent what a mod with its own vertex
array objects does (OpenModsLib's ArraysHelper): GL30 generate, bind, GL20 switch an attribute on, bind 0, delete. It acts only while the system
property lctest.vao is set, so the scenario can picture the game before and after.

The class files are compiled against stand-ins of Forge's and LWJGL's classes written here (names and descriptors only; they stay out of the jar).

    py -3 tools/dev/verify/gen_vao_mod.py <out dir>      (writes <out dir>/lctestvao-1.0.jar; needs JDK 21's javac, JAVA_HOME or PATH)
"""
import os
import shutil
import subprocess
import sys
import tempfile
import zipfile

def stub(name, body="", kind="class", extends="", implements="", generics=""):
    """One stand-in source: name is a binary name such as net/minecraft/world/entity/Entity."""
    package, simple = name.rsplit("/", 1)
    head = "public %s %s%s" % (kind, simple, generics)
    if extends:
        head += " extends " + extends
    if implements:
        head += " implements " + implements
    return name + ".java", "package %s;\n%s {\n%s\n}\n" % (package.replace("/", "."), head, body)


def javac():
    home = os.environ.get("JAVA_HOME")
    if home:
        for name in ("javac.exe", "javac"):
            path = os.path.join(home, "bin", name)
            if os.path.isfile(path):
                return path
    path = shutil.which("javac")
    if not path:
        sys.exit("javac not found: set JAVA_HOME to JDK 21")
    return path

FML = "net/minecraftforge/fml/common/"
STUBS = dict([
    stub(FML + "Mod", "String modid(); String version() default \"\"; boolean clientSideOnly() default false;\n"
         "@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME) @interface EventHandler {}", kind="@interface"),
    stub(FML + "event/FMLPreInitializationEvent"),
    stub(FML + "eventhandler/EventBus", "public void register(Object o) {}"),
    stub(FML + "eventhandler/SubscribeEvent", "", kind="@interface"),
    stub("net/minecraftforge/common/MinecraftForge", "public static final net.minecraftforge.fml.common.eventhandler.EventBus EVENT_BUS = null;"),
    stub("net/minecraftforge/client/event/RenderWorldLastEvent"),
    stub("org/lwjgl/opengl/GL20", "public static void glEnableVertexAttribArray(int i) {}"),
    stub("org/lwjgl/opengl/GL30", "public static int glGenVertexArrays() { return 0; }\n"
         "public static void glBindVertexArray(int a) {}\npublic static void glDeleteVertexArrays(int a) {}"),
])
# the retention the game reads them by
for _name in (FML + "Mod", FML + "eventhandler/SubscribeEvent"):
    STUBS[_name + ".java"] = STUBS[_name + ".java"].replace("public @interface", "@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME) public @interface", 1)

SOURCES = {"lctest/vao/LcVao.java": """package lctest.vao;

import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

@Mod(modid = "lctestvao", version = "1.0", clientSideOnly = true)
public class LcVao {
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void last(RenderWorldLastEvent event) {
        if (System.getProperty("lctest.vao") == null) return;
        int array = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(array);
        GL20.glEnableVertexAttribArray(0);
        GL30.glBindVertexArray(0);
        GL30.glDeleteVertexArrays(array);
        System.setProperty("lctest.vao.ran", "yes");
    }
}
"""}

RESOURCES = {"mcmod.info": '[{"modid":"lctestvao","name":"LC test VAO","version":"1.0","mcversion":"1.12.2"}]',
             "pack.mcmeta": '{"pack":{"pack_format":3,"description":"lctestvao"}}'}


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    out = os.path.abspath(sys.argv[1])
    work = tempfile.mkdtemp(prefix="lctestvao-")
    try:
        src, classes = os.path.join(work, "src"), os.path.join(work, "classes")
        sources = dict(STUBS)
        sources.update(SOURCES)
        for rel, text in sources.items():
            path = os.path.join(src, rel)
            os.makedirs(os.path.dirname(path), exist_ok=True)
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        subprocess.run([javac(), "--release", "8", "-proc:none", "-nowarn", "-d", classes] + [os.path.join(src, rel) for rel in sources], check=True)
        os.makedirs(out, exist_ok=True)
        jar = os.path.join(out, "lctestvao-1.0.jar")
        with zipfile.ZipFile(jar, "w") as z:
            for name, data in RESOURCES.items():
                z.writestr(name, data)
            folder = os.path.join(classes, "lctest", "vao")
            for name in sorted(os.listdir(folder)):  # the stand-ins stay out
                z.write(os.path.join(folder, name), "lctest/vao/" + name)
        print(jar)
    finally:
        shutil.rmtree(work, ignore_errors=True)


if __name__ == "__main__":
    main()
