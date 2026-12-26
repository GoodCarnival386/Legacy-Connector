package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.FurnaceRecipes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The furnace slot asks with the smelted result: its item's own experience, else that of the recipe that makes it. */
class SmeltingExperience1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class Rich extends Item {
        @Override
        public float getSmeltingExperience(ItemStack stack) {
            return 2.5F;
        }
    }

    @Test
    void theItemsOwnAnswerComesFirst() {
        ItemStack rich = new ItemStack(new Rich(), 1, 0);
        assertEquals(2.5F, FurnaceRecipes.instance().getSmeltingExperience(rich));
        assertEquals(2.5F, FurnaceRecipes.mcc$experience(rich, 0.1F));
        assertEquals(0.1F, FurnaceRecipes.mcc$experience(new ItemStack(Items.IRON_INGOT, 1, 0), 0.1F));
    }

    @Test
    void aResultIsWorthWhatItsRecipeGives() {
        assertEquals(0.7F, FurnaceRecipes.instance().getSmeltingExperience(new ItemStack(Items.IRON_INGOT, 1, 0)));
        assertEquals(0.0F, FurnaceRecipes.instance().getSmeltingExperience(new ItemStack(Items.STICK, 1, 0)));
    }
}
