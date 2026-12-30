package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import legacyconnector.v1_12_2.net.minecraft.client.resources.IResource;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.obj.OBJModel;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Textures of 1.12.2 models as Forge read them: a material without a map is white, an unknown one changes nothing, ":blocks/x" is the game's. */
class ObjTextures1122Test {
    @Test
    void aMaterialWithoutAMapIsWhite() {
        var overrides = new JsonObject();
        overrides.addProperty("named", "testmod:blocks/y");
        String mtl = ObjAssets1122.withTextures("newmtl steel\nmap_Kd testmod:blocks/steel\nnewmtl none\nKd 1 0 0\nnewmtl named\nnewmtl old\nmap_Ka testmod:blocks/old\n",
                "testmod", overrides);
        assertEquals("newmtl steel\nmap_Kd testmod:blocks/steel\nnewmtl none\nmap_Kd legacyconnector:forge_white\nKd 1 0 0\nnewmtl named\nmap_Kd #named\n"
                + "newmtl old\nmap_Kd testmod:blocks/old", mtl.strip());
        assertTrue(ObjAssets1122.TEXTURES.contains("minecraft:builtin/white"), "stitched");
    }

    private static IResource file(String name, String text) {
        return new IResource() {
            @Override
            public ResourceLocation getResourceLocation() {
                return new ResourceLocation(name);
            }

            @Override
            public java.io.InputStream getInputStream() {
                return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public boolean hasMetadata() {
                return false;
            }

            @Override
            public String getResourcePackName() {
                return "test";
            }

            @Override
            public void close() {}
        };
    }

    @Test
    void anUnknownMaterialLeavesTheOneBefore() throws Exception {
        GameForTests.boot();
        var manager = (legacyconnector.v1_12_2.net.minecraft.client.resources.IResourceManager) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[] {legacyconnector.v1_12_2.net.minecraft.client.resources.IResourceManager.class},
                (p, m, a) -> m.getName().equals("getResource") ? file("testmod:x.mtl", "newmtl steel\nmap_Kd testmod:blocks/steel\n") : null);
        var model = new OBJModel.Parser(file("testmod:models/x.obj",
                "mtllib x.mtl\nv 0 0 0\nv 1 0 0\nv 1 1 0\ng a\nusemtl steel\nf 1 2 3\ng b\nusemtl nobody\nf 1 2 3\n"), manager).parse();
        for (String group : new String[] {"a", "b"}) {
            for (var face : model.getMatLib().getGroups().get(group).getFaces()) assertEquals("steel", face.getMaterialName(), group);
        }
    }

    @Test
    void aNameWithoutADomainIsTheGames() {
        GameForTests.boot();
        assertEquals("minecraft:block/iron_block", Assets1122.lowerRef(":blocks/iron_block"));
        assertEquals("minecraft:block/iron_block", Assets1122.lowerRef("blocks/iron_block"));
        assertEquals("testmod:blocks/iron_block", Assets1122.lowerRef("testmod:blocks/iron_block"));
        for (String name : new String[] {":blocks/x", "a:blocks/x", "ab:blocks/x", "blocks/x"}) {
            assertEquals(new ResourceLocation(name).getNamespace(), UnitIds1122.domainOf(name), name);
        }
    }
}
