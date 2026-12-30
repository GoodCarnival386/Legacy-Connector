package org.kylebeep.legacyconnector.mixinplugin.late;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;
import testmod1122.OwnWear1122;

/**
 * Hits with the tools of {@link OwnWear1122} through the game's {@code ItemStack.hurtAndBreak}, 300 times at most, and prints for each the hits it took, how
 * often the game was told that it broke, what is left of the stack and its damage. In a JVM of its own, with the {@code ItemStack} the class path has first.
 */
public final class OwnWear1122Run {
    private OwnWear1122Run() {}

    public static void main(String[] args) throws Exception {
        GameForTests.boot();
        var registry = OpenItemRegistry.open();
        // the enchantments of a stack are looked up in the level of the client, when there is no server
        try (var game = new RunningGame()) {
            wear("plain", item(new OwnWear1122.Tool(), 101));
            wear("stopping", item(new OwnWear1122.Stopping(), 101));
            var empty = new OwnWear1122.Powered();
            wear("empty", item(empty, 101));
            System.out.println("empty asked=" + empty.asked);
            var charged = new OwnWear1122.Powered();
            charged.energy = 40;
            wear("charged", item(charged, 101));
            System.out.println("charged energy=" + charged.energy);
            wear("tagged", item(new OwnWear1122.Tagged(), 101));
            wear("perStackPlain", item(new OwnWear1122.PerStack(), 1));
            wear("perStackStopping", item(new OwnWear1122.PerStackStopping(), 1));
            wear("perStackWearing", item(new OwnWear1122.PerStackWearing(), 1));
            wear("block", new Legacy1122BlockItem(new OwnWear1122.StoppingBlock(new Block(Material.ROCK)), Blocks.STONE, properties(101)));
            // one hit far past the maximum
            for (Item tool : new Item[] {new OwnWear1122.Tool(), new OwnWear1122.Stopping(), new OwnWear1122.Tagged()}) {
                var stack = new ItemStack(Holder.direct(item(tool, 101)));
                stack.hurtAndBreak(Integer.MAX_VALUE, null, null, broken -> {});
                System.out.println("huge " + tool.getClass().getSimpleName() + " left=" + stack.getCount());
            }
        } finally {
            registry.restore();
        }
    }

    private static net.minecraft.world.item.Item.Properties properties(int durability) {
        return new net.minecraft.world.item.Item.Properties().durability(durability);
    }

    private static Legacy1122Item item(Item legacy, int durability) {
        return new Legacy1122Item(legacy, 0, properties(durability));
    }

    private static void wear(String name, net.minecraft.world.item.Item item) {
        var stack = new ItemStack(Holder.direct(item));
        int hits = 0;
        int[] broken = {0};
        while (hits < 300 && !stack.isEmpty()) {
            hits++;
            stack.hurtAndBreak(1, null, null, i -> {
                if (i == item) broken[0]++;
            });
        }
        System.out.println(name + " hits=" + hits + " broken=" + broken[0] + " left=" + stack.getCount() + " damage=" + (stack.isEmpty() ? "-" : stack.getDamageValue()));
    }
}
