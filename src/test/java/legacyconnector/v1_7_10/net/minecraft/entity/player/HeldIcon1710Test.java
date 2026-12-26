package legacyconnector.v1_7_10.net.minecraft.entity.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code player.getItemIcon(stack, pass)}: a held item is asked with the player and its use, so that a weapon can show how far it is drawn. */
class HeldIcon1710Test {
    private static final class StandIn extends EntityPlayer {
        StandIn() {
            super(null, null);
        }

        @Override public ItemStack getItemInUse() { return used; }

        @Override public int getItemInUseCount() { return 7; }

        ItemStack used;
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theItemHearsWhoUsesIt() throws Exception {
        List<String> asked = new ArrayList<>();
        Item crossbow = new Item() {
            @Override
            public IIcon getIcon(ItemStack stack, int pass, EntityPlayer player, ItemStack using, int left) {
                asked.add(pass + " " + (using == stack) + " " + left);
                return null;
            }
        };
        ItemStack stack = new ItemStack(crossbow);
        StandIn player = Allocated.of(StandIn.class);
        player.getItemIcon(stack, 1);
        player.used = stack;
        player.getItemIcon(stack, 0);
        assertEquals(List.of("1 false 0", "0 true 7"), asked);
    }
}
