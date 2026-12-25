package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;

/** A mod's own inventory holds counts 1.21.1's stack codec refuses. */
class LargeStackNbt1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aStackOfMoreThan99IsSavedAndReadWithItsData() {
        MigrateContext.remember(RegistryAccess.EMPTY);
        ItemStack stack = new ItemStack(Items.STICK, 500);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("barrel"));
        CompoundTag saved = ItemStackNbt.save(stack, new CompoundTag());
        ItemStack read = ItemStackNbt.of(saved);
        assertEquals(500, read.getCount());
        assertEquals("barrel", read.getHoverName().getString());
    }
}
