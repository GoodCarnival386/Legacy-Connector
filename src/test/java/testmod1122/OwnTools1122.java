package testmod1122;

import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemPickaxe;
import legacyconnector.v1_12_2.net.minecraft.item.ItemTool;

/** Tools of a 1.12.2 mod that name their classes and levels themselves. */
public final class OwnTools1122 {
    private OwnTools1122() {}

    public static class Pickaxe extends ItemPickaxe {
        public Pickaxe() {
            super(Item.ToolMaterial.IRON);
        }
    }

    public static class Hammer extends ItemTool {
        public Hammer() {
            super(Item.ToolMaterial.IRON, Set.of());
        }
    }
}
