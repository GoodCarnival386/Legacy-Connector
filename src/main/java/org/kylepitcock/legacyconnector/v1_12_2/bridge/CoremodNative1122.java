package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.Map;

/**
 * 1.12.2 places whose coremod hooks were performance replacements or fixes of 1.12.2's own bugs and limits, which 1.21 (or NeoForge) already handles: the
 * game's own behaviour runs there, and the start report lists them as handled, not missing. The 1.12.2 half of {@code CoremodSitesWorld.NATIVE}; keyed to
 * the vanilla place, with what handles it.
 */
public final class CoremodNative1122 {
    private CoremodNative1122() {}

    private static final String MC = "net/minecraft/";

    public static final Map<String, String> NATIVE = Map.ofEntries(
            Map.entry(MC + "server/management/PlayerChunkMap.func_72693_b()V#const:49",
                    "1.21 generates chunks off the server thread with its own scheduling (ChunkMap), so a per-tick generation limit has nothing to limit"),
            Map.entry(MC + "server/management/PlayerChunkMap.func_72693_b()V#const:50000000",
                    "1.21 generates chunks off the server thread with its own scheduling (ChunkMap), so a per-tick generation time budget has nothing to limit"),
            Map.entry(MC + "world/WorldServer.<init>(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/world/storage/ISaveHandler;Lnet/minecraft/world/storage/WorldInfo;"
                    + "ILnet/minecraft/profiler/Profiler;)V#replace:newHashSet()Ljava/util/HashSet;",
                    "1.21 keeps scheduled block ticks in its own per-chunk containers (LevelTicks), not in the 1.12.2 hash set this replaced"),
            Map.entry(MC + "nbt/NBTTagCompound.equals(Ljava/lang/Object;)Z#replace:entrySet()Ljava/util/Set;",
                    "1.21's CompoundTag.equals compares its maps directly"),
            Map.entry(MC + "server/management/PlayerInteractionManager.func_180784_a(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)V#after:aload 0",
                    "1.21 acknowledges every block action with a prediction sequence and resends the real block, so mispredicted (ghost) blocks are corrected"),
            Map.entry(MC + "item/ItemPotion.func_77636_d(Lnet/minecraft/item/ItemStack;)Z#replace:isEmpty()Z",
                    "1.21 potions draw no enchantment glint, with or without effects"),
            Map.entry(MC + "entity/item/EntityXPOrb.func_70071_h_()V#tail",
                    "1.21 merges nearby experience orbs into one orb with a count (ExperienceOrb.tryMergeToExisting)"),
            Map.entry(MC + "network/play/client/CPacketCustomPayload.<init>(Ljava/lang/String;Lnet/minecraft/network/PacketBuffer;)V#const:32767",
                    "NeoForge splits payloads larger than the vanilla limit into parts, and legacy mod packets travel in the layer's own payloads"),
            Map.entry(MC + "network/play/client/CPacketCustomPayload.func_148837_a(Lnet/minecraft/network/PacketBuffer;)V#const:32767",
                    "NeoForge splits payloads larger than the vanilla limit into parts, and legacy mod packets travel in the layer's own payloads"),
            Map.entry(MC + "client/network/NetworkPlayerInfo.func_178839_a(Lnet/minecraft/world/GameType;)V#after:aload 1",
                    "1.21's reach is the block_interaction_range / entity_interaction_range attributes, which follow the game mode on both sides"),
            Map.entry(MC + "client/renderer/EntityRenderer.func_78473_a(F)V#head",
                    "1.21's reach is the block_interaction_range / entity_interaction_range attributes, which follow the game mode on both sides"),
            Map.entry(MC + "server/management/PlayerInteractionManager.func_73076_a(Lnet/minecraft/world/GameType;)V#after:aload 1",
                    "1.21's reach is the block_interaction_range / entity_interaction_range attributes, which follow the game mode on both sides"));

    /** Whether a 1.12.2 place (its key, without an {@code @n} suffix) is one 1.21 handles itself. */
    public static boolean handles(String site) {
        return reason(site) != null;
    }

    /** What handles a 1.12.2 place, or null. */
    public static String reason(String site) {
        String r = NATIVE.get(site);
        if (r != null) return r;
        for (Map.Entry<String, String> e : NATIVE.entrySet()) if (e.getKey().replaceFirst("@\\d+$", "").equals(site)) return e.getValue();
        return null;
    }
}
