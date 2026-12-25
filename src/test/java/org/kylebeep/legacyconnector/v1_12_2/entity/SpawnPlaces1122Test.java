package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.SpawnPlacementType;
import legacyconnector.v1_12_2.net.minecraft.entity.EntitySpawnPlacementRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.common.util.EnumHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.12.2 mod's mob spawns where the mod's spawn placement says, not on the ground whatever it says (Primitive Mobs' flame spewer, fish). */
class SpawnPlaces1122Test {
    abstract static class LavaMob {}

    abstract static class Fish {}

    abstract static class Walker {}

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        GameForTests.boot();
        var bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        for (var water : new net.minecraft.world.level.material.Fluid[] {net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.FLOWING_WATER}) {
            bind.invoke(water.builtInRegistryHolder(), java.util.List.of(net.minecraft.tags.FluidTags.WATER));
        }
    }

    /** Below y = 64 the block, above it air. */
    private static LevelAccessor filled(Block block) {
        var border = new WorldBorder();
        return (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getWorldBorder":
                    return border;
                case "getBlockState":
                    return (((BlockPos) args[0]).getY() < 64 ? block : Blocks.AIR).defaultBlockState();
                case "getFluidState":
                    return (((BlockPos) args[0]).getY() < 64 ? block : Blocks.AIR).defaultBlockState().getFluidState();
                default:
                    return method.getReturnType() == boolean.class ? (Object) false : method.getReturnType() == int.class ? (Object) 0
                            : method.getReturnType() == long.class ? (Object) 0L : null;
            }
        });
    }

    private static boolean fits(Class<?> mob, Block below, int y) {
        return SpawnPlaces1122.of(mob).isSpawnPositionOk(filled(below), new BlockPos(3, y, 5), EntityType.ZOMBIE);
    }

    @Test
    void thePlacementOfTheModDecides() {
        var inLava = EnumHelper.addSpawnPlacementType("TEST_IN_LAVA", (world, pos) -> world.getBlockState(pos).getMaterial() == Material.LAVA);
        var lava = SpawnPlaces1122.of(LavaMob.class); // collected before the mod says so
        EntitySpawnPlacementRegistry.setPlacementType(LavaMob.class, inLava);
        EntitySpawnPlacementRegistry.setPlacementType(Fish.class, SpawnPlacementType.IN_WATER);
        assertTrue(lava.isSpawnPositionOk(filled(Blocks.LAVA), new BlockPos(3, 60, 5), EntityType.ZOMBIE));
        assertFalse(fits(LavaMob.class, Blocks.GRASS_BLOCK, 64));
        assertTrue(fits(Fish.class, Blocks.WATER, 60));
        assertFalse(fits(Fish.class, Blocks.GRASS_BLOCK, 64));
        assertTrue(fits(Walker.class, Blocks.GRASS_BLOCK, 64));
        assertFalse(fits(Walker.class, Blocks.WATER, 60));
    }

    @Test
    void theCapIsForThe289ChunksAroundOnePlayer() {
        assertEquals(5, SpawnPlaces1122.cap(5, 289));
        assertEquals(10, SpawnPlaces1122.cap(5, 578));
        assertEquals(2, SpawnPlaces1122.cap(5, 150));
    }
}
