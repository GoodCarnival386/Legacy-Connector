package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.SoundType;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What an old mod reads of a block that came after its game (#751). */
class LaterBlockTraits1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aLaterBlockSoundsAndSlidesAsItDoesToday() {
        Block planks = Vanilla1122.standInBlock(Blocks.CHERRY_PLANKS);
        assertSame(SoundType.WOOD, planks.getSoundType());
        Block ice = Vanilla1122.standInBlock(Blocks.BLUE_ICE);
        assertSame(SoundType.GLASS, ice.getSoundType());
        assertEquals(Blocks.BLUE_ICE.getFriction(), ice.getSlipperiness(ice.getDefaultState(), null, null, null));
    }
}
