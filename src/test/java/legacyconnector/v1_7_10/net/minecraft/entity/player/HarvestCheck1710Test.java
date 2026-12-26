package legacyconnector.v1_7_10.net.minecraft.entity.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** #310: a machine that breaks blocks asks {@code block.canHarvestBlock(player, meta)} before it lets them drop; stone always answered no, whatever the tool. */
class HarvestCheck1710Test {
    private static final class StandIn extends EntityPlayer {
        StandIn() {
            super(null, null);
        }

        /** The game's own answer needs a player in a world; this is 1.7.10's. */
        @Override public boolean canHarvestBlock(Block block) { return inventory.func_146025_b(block); }
    }

    private static java.lang.reflect.Method bind;
    private static List<net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block>> before;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        var stone = net.minecraft.world.level.block.Blocks.STONE.builtInRegistryHolder();
        before = stone.tags().toList();
        bind.invoke(stone, List.of(BlockTags.MINEABLE_WITH_PICKAXE));
    }

    @AfterAll
    static void unbind() throws Exception {
        bind.invoke(net.minecraft.world.level.block.Blocks.STONE.builtInRegistryHolder(), before);
    }

    private static EntityPlayer holding(net.minecraft.world.item.Item item) throws Exception {
        InventoryPlayer inventory = new InventoryPlayer(null);
        if (item != null) inventory.setInventorySlotContents(0, ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(item)));
        StandIn player = Allocated.of(StandIn.class);
        Allocated.set(player, EntityPlayer.class, "inventory", inventory);
        return player;
    }

    @Test
    void stoneDropsForAPickaxeOnly() throws Exception {
        assertTrue(Blocks.stone.canHarvestBlock(holding(Items.DIAMOND_PICKAXE), 0));
        assertFalse(Blocks.stone.canHarvestBlock(holding(Items.STICK), 0));
        assertFalse(Blocks.stone.canHarvestBlock(holding(null), 0));
    }

    @Test
    void dirtDropsForAnything() throws Exception {
        assertTrue(Blocks.dirt.canHarvestBlock(holding(null), 0));
        assertTrue(holding(Items.STICK).inventory.func_146025_b(Blocks.dirt));
    }
}
