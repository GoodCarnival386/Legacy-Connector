package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The legacy {@code BaseContainerBlockEntity.setCustomName(Component)} (gone in 1.21.1) names the container and leaves its contents alone: a mod that
 * renames a container in play must not empty it.
 */
class ContainerCustomName1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void renamingAContainerKeepsItsItems() {
        ChestBlockEntity chest = new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState());
        ItemStack diamonds = new ItemStack(Items.DIAMOND, 5);
        chest.setItem(3, diamonds);
        Component name = Component.literal("Vault");
        GapCompat.setCustomName(chest, name);
        assertEquals(name, chest.getCustomName());
        assertSame(diamonds, chest.getItem(3), "the contents stay as they were");
        GapCompat.containerSetCustomName(chest, Component.literal("Vault 2"));
        assertEquals("Vault 2", chest.getCustomName().getString());
        assertEquals(5, chest.getItem(3).getCount());
    }
}
