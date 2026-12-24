package org.kylebeep.legacyconnector.v1_12_2.bridge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Rolls a loot table into the slots of a mod's own container (tile entity or cart). */
public final class LootFill1122 {
    private LootFill1122() {}

    /** Fills empty slots in random order; luck and looter come from the player when one opened the container. A seed of 0 is a random one. */
    public static void fill(ServerLevel level, ResourceLocation name, long seed, Vec3 at, EntityPlayer player, List<ItemStack> slots) {
        var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, name.mcc$modern()));
        var builder = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at);
        if (player != null && player.mcc$entity instanceof Player p) builder.withLuck(p.getLuck()).withParameter(LootContextParams.THIS_ENTITY, p);
        var params = builder.create(LootContextParamSets.CHEST);
        var items = seed == 0L ? table.getRandomItems(params) : table.getRandomItems(params, seed);
        List<Integer> empty = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) if (slots.get(i).isEmpty()) empty.add(i);
        Collections.shuffle(empty, seed == 0L ? new Random() : new Random(seed));
        int next = 0;
        for (var stack : items) {
            if (next >= empty.size()) break;
            if (!stack.isEmpty()) slots.set(empty.get(next++), Stacks1122.fromModern(stack));
        }
    }
}
