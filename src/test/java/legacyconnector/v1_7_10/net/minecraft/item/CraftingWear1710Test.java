package legacyconnector.v1_7_10.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A crafting tool that wears itself out: the modern stack clamps its damage to the maximum, 1.7.10 let it pass and removed the tool. */
class CraftingWear1710Test {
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

    private static ItemStack tool(int damage) throws Exception {
        var modern = new net.minecraft.world.item.ItemStack(Items.IRON_PICKAXE);
        modern.set(DataComponents.MAX_DAMAGE, 10);
        modern.setDamageValue(damage);
        var constructor = ItemStack.class.getDeclaredConstructor(net.minecraft.world.item.ItemStack.class, Item.class);
        constructor.setAccessible(true);
        return constructor.newInstance(modern, new Item().setMaxStackSize(1).setMaxDamage(10));
    }

    @Test
    void theUsePastTheMaximumWearsTheToolOut() throws Exception {
        ItemStack stack = tool(9);
        stack.setItemDamage(10);
        assertFalse(stack.mcc$brokenByCrafting()); // the last use still leaves the tool
        stack.setItemDamage(11);
        assertTrue(stack.mcc$brokenByCrafting());
    }

    @Test
    void aToolThatOnlyStaysAtItsMaximumIsKept() throws Exception {
        ItemStack stack = tool(10);
        assertFalse(stack.mcc$brokenByCrafting());
        stack.setItemDamage(11);
        stack.mcc$resetWear();
        assertFalse(stack.mcc$brokenByCrafting());
    }
}
