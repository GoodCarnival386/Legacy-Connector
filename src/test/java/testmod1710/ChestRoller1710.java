package testmod1710;

import java.util.Random;
import java.util.function.BiFunction;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks;

/** An item that says itself what lies in a chest that has it (Forge's {@code Item.getChestGenBase}). */
public class ChestRoller1710 extends Item {
    private final BiFunction<Random, WeightedRandomChestContent, WeightedRandomChestContent> roll;
    /** How often the item was asked. */
    public int asked;

    public ChestRoller1710(BiFunction<Random, WeightedRandomChestContent, WeightedRandomChestContent> roll) {
        this.roll = roll;
    }

    @Override
    public WeightedRandomChestContent getChestGenBase(ChestGenHooks chest, Random rnd, WeightedRandomChestContent original) {
        asked++;
        return roll.apply(rnd, original);
    }
}
