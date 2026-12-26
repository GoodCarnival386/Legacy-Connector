package testmod1710;

import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemPickaxe;
import legacyconnector.v1_7_10.net.minecraft.item.ItemTool;

/** Tools of a 1.7.10 mod that name their classes and levels themselves. */
public final class OwnTools1710 {
    private OwnTools1710() {}

    public static class Pickaxe extends ItemPickaxe {
        public Pickaxe() {
            super(Item.ToolMaterial.IRON);
        }
    }

    public static class Hammer extends ItemTool {
        public Hammer() {
            super(3.0F, Item.ToolMaterial.IRON, Set.of());
        }
    }
}
