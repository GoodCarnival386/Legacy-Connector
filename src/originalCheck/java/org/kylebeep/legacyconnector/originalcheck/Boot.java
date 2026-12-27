package org.kylebeep.legacyconnector.originalcheck;

import java.util.List;
import java.util.Map;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;

/** Starts the registries of both games: the original's by its own bootstrap, today's (which the shim's blocks and items stand on) as a unit test does. No world, no window. */
final class Boot {
    private Boot() {}

    static void both(Side original, String version) throws Exception {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var numbers = net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY;
        if (numbers.size() == 0) {
            for (var block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) block.getStateDefinition().getPossibleStates().forEach(numbers::add);
        }
        // what the layer loads before the mods
        for (String c : new String[] {"Blocks", "Items", "MobEffects", "Enchantments"}) {
            try {
                Class.forName("legacyconnector.v" + version.replace('.', '_') + ".net.minecraft.init." + c);
            } catch (ClassNotFoundException e) {
                // 1.7.10 has the first two
            }
        }
        // the old bootstrap sends System.out to its log
        var out = System.out;
        var err = System.err;
        try {
            original.type("net.minecraft.init.Bootstrap").getMethod("register").invoke(null);
            // the graphics the layer answers for are fancy, the original starts with the fast leaves
            for (String leaves : new String[] {"LEAVES", "LEAVES2"}) {
                try {
                    Object block = original.type("net.minecraft.init.Blocks").getField(leaves).get(null);
                    block.getClass().getMethod("setGraphicsLevel", boolean.class).invoke(block, true);
                } catch (NoSuchFieldException e) {
                    // 1.7.10 calls them otherwise
                }
            }
        } finally {
            System.setOut(out);
            System.setErr(err);
        }
    }
}
