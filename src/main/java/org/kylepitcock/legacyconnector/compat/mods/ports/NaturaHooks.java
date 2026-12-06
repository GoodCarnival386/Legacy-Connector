package org.kylepitcock.legacyconnector.compat.mods.ports;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** MOD-SPECIFIC: runtime side of the Natura fixes ({@code loader/.../compat/ports/NaturaFixes}). */
public final class NaturaHooks {
    private NaturaHooks() {}

    /** HeatscarSpider.setDead: skip the babies on the client and when the spider is only removed (despawn, unload), not killed. */
    public static boolean skipDeathSpawn(World world, Object spider) {
        if (world == null || world.isRemote) return true;
        return spider instanceof EntityLivingBase living && living.getHealth() > 0.0F;
    }

    /** NaturaKama.getStrVsBlock: any leaves block, not only {@code Blocks.leaves}. */
    public static boolean isLeaves(Object block) {
        return block instanceof BlockLeaves || block instanceof Block b && b.getMaterial() == Material.leaves;
    }
}
