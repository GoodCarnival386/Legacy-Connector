package org.kylepitcock.legacyconnector.compat.mods.ports;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.util.Direction;
import legacyconnector.v1_7_10.net.minecraft.util.Facing;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.ForgeHooks;

/** MOD-SPECIFIC: runtime side of the qCraft fixes ({@code loader/.../compat/ports/QCraftFixes}). */
public final class QCraftHooks {
    private QCraftHooks() {}

    /**
     * How fast a player mines a quantum block: like the block it shows ({@code ForgeHooks.blockStrength} with that block's tool and
     * harvest rules); a blank block (nothing shown) keeps its own strength, so it still breaks at once.
     */
    public static float qblockStrength(Block impostor, int meta, Block self, EntityPlayer player, World world, int x, int y, int z) {
        if (impostor == null || impostor == self) return ForgeHooks.blockStrength(self, player, world, x, y, z);
        float hardness = self.getBlockHardness(world, x, y, z); // the shown block's hardness
        if (hardness < 0.0F) return 0.0F;
        boolean harvest = ForgeHooks.canHarvestBlock(impostor, player, meta);
        return player.getBreakSpeed(impostor, !harvest, meta, x, y, z) / hardness / (harvest ? 30.0F : 100.0F);
    }

    /** An Automatic Observer that is removed while powered stops observing the block in front of it (1.7.10 left it observed). */
    public static void observerRemoved(Object observer, World world, int x, int y, int z, int meta) {
        if (world == null || world.isRemote || ((meta >> 2) & 3) != 1) return;
        int facing = Facing.oppositeSide[Direction.directionToFacing[meta & 3]];
        try {
            Method observe = observer.getClass().getDeclaredMethod("observe", World.class, int.class, int.class, int.class, int.class, boolean.class);
            observe.setAccessible(true);
            observe.invoke(observer, world, x, y, z, facing, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the observer is gone either way; only the observed block keeps its state, as in 1.7.10
        }
    }

    /** {@code Set.contains} for a set of byte arrays, by content (the luggage set compared arrays by identity). */
    public static boolean containsBytes(Set<?> set, Object value) {
        if (!(value instanceof byte[] bytes)) return set.contains(value);
        for (Object o : set) if (o instanceof byte[] b && Arrays.equals(b, bytes)) return true;
        return false;
    }
}
