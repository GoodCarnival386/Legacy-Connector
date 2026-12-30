package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import legacyconnector.v1_7_10.net.minecraft.client.resources.IResourcePack;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** A mod's resource pack that looks on the class path for a file (MCHeli's add-on pack): the class path lookup of the layer asks the packs again. */
class PackThatAsksBack1710Test {
    @Test
    void aPackThatAsksTheLayerForTheSameFileIsAskedOnce() {
        String path = "textures/asksback/none.png";
        AtomicInteger asked = new AtomicInteger();
        ResourceLocation[] inner = {ResourceLocation.withDefaultNamespace("unset")};
        LegacyResourcePacks.add((IResourcePack) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {IResourcePack.class}, (self, method, args) -> {
            switch (method.getName()) {
                case "resourceExists", "func_110589_b" -> {
                    if (!String.valueOf(args[0]).endsWith(path)) return false;
                    if (asked.incrementAndGet() < 50) inner[0] = ClasspathTextures.modServed("minecraft", path);
                    return false;
                }
                case "equals" -> {
                    return self == args[0];
                }
                case "hashCode" -> {
                    return 7;
                }
                default -> {
                    return method.getReturnType() == boolean.class ? false : null;
                }
            }
        }));
        ClasspathTextures.mcc$loadedForTest("minecraft:" + path, ResourceLocation.withDefaultNamespace("asksback"), false); // the game lacks it, the packs are asked
        ClasspathTextures.modServed("minecraft", path);
        assertEquals(1, asked.get(), "asked back and forth");
        assertEquals(ResourceLocation.withDefaultNamespace("asksback"), inner[0], "the texture read before, without asking a pack");
        assertNull(ClasspathTextures.modServed("minecraft", "textures/asksback/other.txt"));
    }
}
