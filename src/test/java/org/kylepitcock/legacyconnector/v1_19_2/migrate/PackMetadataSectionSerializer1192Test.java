package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The 1.19.2 pack section serializer answers as {@code PackMetadataSection.TYPE}. */
class PackMetadataSectionSerializer1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void readsThePackSectionAsTheModernType() {
        var stand = PackMetadataSectionSerializer1192.instance();
        assertEquals(PackMetadataSection.TYPE.getMetadataSectionName(), stand.getMetadataSectionName());
        var json = JsonParser.parseString("{\"pack_format\":9,\"description\":\"x\"}").getAsJsonObject();
        assertEquals(9, stand.fromJson(json).packFormat());
    }
}
