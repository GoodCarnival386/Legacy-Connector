package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16's {@code level.blockEntityList}: the copy of the level's block entities; one a mod adds is placed in the level. */
class BlockEntityList1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static BlockEntity chest(int x) {
        return new ChestBlockEntity(new BlockPos(x, 64, 0), Blocks.CHEST.defaultBlockState());
    }

    @Test
    void addsArePlacedTheSnapshotIsNot() {
        List<BlockEntity> placed = new ArrayList<>();
        Level1165.BlockEntityList list = new Level1165.BlockEntityList(placed::add);
        BlockEntity own = chest(0);
        list.snapshot(List.of(own));
        assertEquals(List.of(), placed, "the level's own block entities are not placed again");

        BlockEntity a = chest(1), b = chest(2), c = chest(3);
        list.add(a);
        list.add(0, b);
        list.addAll(List.of(c));
        assertEquals(List.of(a, b, c), placed);
        assertEquals(List.of(b, own, a, c), list, "the list itself holds what was added");

        list.remove(a);
        assertEquals(3, placed.size(), "a removal does not touch the level");
    }
}
