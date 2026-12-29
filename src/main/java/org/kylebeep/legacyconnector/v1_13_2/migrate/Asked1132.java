package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Entity, item and explosion members whose arguments 1.14 changed (forward stage Y0, forward/1.13.2/mc-calls.tsv names each). */
public final class Asked1132 {
    private Asked1132() {}

    /** {@code entity.move(type, x, y, z)}. */
    public static void move(Entity entity, MoverType type, double x, double y, double z) {
        entity.move(type, new Vec3(x, y, z));
    }

    /** {@code entity.rayTrace(distance, partialTicks, fluids)}. */
    public static HitResult rayTrace(Entity entity, double distance, float partialTick, ClipContext.Fluid fluids) {
        Vec3 from = entity.getEyePosition(partialTick);
        return entity.level().clip(new ClipContext(from, from.add(entity.getViewVector(partialTick).scale(distance)), ClipContext.Block.OUTLINE, fluids, entity));
    }

    /** {@code world.getBlockDensity(from, box)}: the part of the box that is in sight of the point. */
    public static float blockDensity(Level level, Vec3 from, AABB box) {
        double stepX = 1.0 / ((box.maxX - box.minX) * 2.0 + 1.0), stepY = 1.0 / ((box.maxY - box.minY) * 2.0 + 1.0), stepZ = 1.0 / ((box.maxZ - box.minZ) * 2.0 + 1.0);
        if (stepX < 0.0 || stepY < 0.0 || stepZ < 0.0) return 0.0F;
        double offX = (1.0 - Math.floor(1.0 / stepX) * stepX) / 2.0, offZ = (1.0 - Math.floor(1.0 / stepZ) * stepZ) / 2.0;
        int seen = 0, all = 0;
        // counted in floats, and every outline is in the way, a plant's too: both as in 1.13.2
        for (float x = 0.0F; x <= 1.0F; x = (float) (x + stepX)) {
            for (float y = 0.0F; y <= 1.0F; y = (float) (y + stepY)) {
                for (float z = 0.0F; z <= 1.0F; z = (float) (z + stepZ)) {
                    Vec3 at = new Vec3(box.minX + (box.maxX - box.minX) * x + offX, box.minY + (box.maxY - box.minY) * y, box.minZ + (box.maxZ - box.minZ) * z + offZ);
                    if (World1132.rayTrace(level, at, from) == null) seen++;
                    all++;
                }
            }
        }
        return (float) seen / all;
    }

    /** {@code state.dropBlockAsItemWithChance(world, pos, chance, fortune)}. */
    public static void dropWithChance(BlockState state, Level level, BlockPos pos, float chance, int fortune) {
        Blocks1132.dropWithChance(state.getBlock(), state, level, pos, chance, fortune);
    }

    /** {@code condition.testCondition(random, context)}. */
    public static boolean test(LootItemCondition condition, Random random, LootContext context) {
        return condition.test(context);
    }

    /** Forge 25's {@code item.isRepairable()}. */
    public static boolean isRepairable(Item item) {
        return item.isRepairable(new ItemStack(item));
    }

    /** Forge 25's {@code RightClickBlock.getHitVec()}: the point alone. */
    public static Vec3 hitPoint(PlayerInteractEvent.RightClickBlock event) {
        return event.getHitVec().getLocation();
    }
}
