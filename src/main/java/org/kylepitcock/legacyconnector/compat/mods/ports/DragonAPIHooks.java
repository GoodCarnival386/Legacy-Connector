package org.kylepitcock.legacyconnector.compat.mods.ports;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenerator;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.player.PlayerEvent;

/** MOD-SPECIFIC: runtime side of the DragonAPI fixes ({@code loader/.../compat/ports/DragonAPIFixes}). */
public final class DragonAPIHooks {
    private static final String PREFIX = "Collected ";
    private static final ThreadLocal<List<String>> COLLECTED = ThreadLocal.withInitial(ArrayList::new);

    private DragonAPIHooks() {}

    /** GRASSMEAL: the biome foliage grows (and takes the bone meal) only where vanilla's grass growth cannot run, as it needs air above. */
    public static boolean grassMeal(Object generator, World world, Random rand, int x, int y, int z) {
        if (world.isAirBlock(x, y + 1, z)) return false; // vanilla grows the grass and takes the one bone meal
        return ((WorldGenerator) generator).generate(world, rand, x, y, z);
    }

    /** CTRLCOLLECT: one collected stack, reported with the others when the collect is done (it was a floating text per stack). */
    public static void collected(String channel, int packet, String message, Object tile) {
        COLLECTED.get().add(message);
    }

    /** CTRLCOLLECT done: one action-bar line lists what was collected. */
    public static void collectDone(Object event) {
        List<String> lines = COLLECTED.get();
        if (lines.isEmpty()) return;
        StringBuilder text = new StringBuilder();
        for (String line : lines) {
            if (text.length() > 0) text.append(", ");
            text.append(text.length() == 0 || !line.startsWith(PREFIX) ? line : line.substring(PREFIX.length()));
        }
        lines.clear();
        EntityPlayer player = event instanceof PlayerEvent e ? e.entityPlayer : null;
        if (player != null) player.mcc$player().displayClientMessage(net.minecraft.network.chat.Component.literal(text.toString()), true);
    }

    /** AbstractSearch.FoundPath.getPath: a copy of the path, or null when there is none. */
    public static LinkedList<?> copyPath(LinkedList<?> path) {
        return path == null ? null : new LinkedList<>(path);
    }
}
