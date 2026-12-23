package org.kylebeep.legacyconnector.v1_7_10.bridge;

import org.kylebeep.legacyconnector.core.OldLevelEvents;

/**
 * 1.7.10 world effect ids ({@code playAuxSFX}, {@code S28PacketEffect}) to modern level events. Most sounds were
 * renumbered and the block-break effect's data changed from {@code id + (meta << 12)} to the modern block state id. The effects the
 * modern game dropped or shows another way go out under the layer's own numbers ({@link OldLevelEvents}) and are shown by {@link #show}.
 */
public final class LevelEvents1710 {
    private LevelEvents1710() {}

    /** {type, data} of the modern event, or null when the legacy effect has no modern counterpart. */
    public static int[] toModern(int type, int data) {
        return toModern(null, type, data);
    }

    /** As {@link #toModern(int, int)}; {@code level} (may be null) resolves the song of a record, a registry id since 1.21. */
    public static int[] toModern(net.minecraft.world.level.LevelAccessor level, int type, int data) {
        return switch (type) {
            case 1000 -> new int[] {1000, data};
            case 1001 -> new int[] {1001, data};
            case 1002 -> new int[] {1002, data};
            case 1003 -> own(type, data);
            case 1004 -> new int[] {1009, 0}; // the data chooses between two sounds now
            case 1005 -> record(level, data);
            case 1007 -> new int[] {1015, data};
            case 1008 -> new int[] {1016, data};
            case 1009 -> new int[] {1018, data};
            case 1010 -> new int[] {1019, data};
            case 1011 -> new int[] {1020, data};
            case 1012 -> new int[] {1021, data};
            case 1014 -> new int[] {1024, data};
            case 1015 -> new int[] {1025, data};
            case 1016 -> new int[] {1026, data};
            case 1017 -> new int[] {1027, data};
            case 1020 -> new int[] {1029, data};
            case 1021 -> new int[] {1030, data};
            case 1022 -> new int[] {1031, data};
            case 2000, 2005, 2006 -> own(type, data); // 1.21.1 has another 2006
            case 2001 -> blockBreak(data);
            case 2002 -> potion(data);
            case 2003 -> new int[] {2003, data};
            case 2004 -> new int[] {2004, data};
            default -> null;
        };
    }

    /** The number of an effect every player hears wherever they are ({@code playBroadcastSound}), or -1: 1.7.10 knew these two. */
    public static int broadcast(int type) {
        return switch (type) {
            case 1013 -> 1023; // the wither's spawn
            case 1018 -> 1028; // the dragon's death
            default -> -1;
        };
    }

    private static int[] own(int type, int data) {
        return new int[] {OldLevelEvents.V1710 | type, data};
    }

    /** What 1.7.10 showed for the effects 1.21.1 dropped; on the client, through {@link OldLevelEvents#show}. */
    public static void show(net.minecraft.world.level.Level level, int type, net.minecraft.core.BlockPos pos, int data) {
        switch (type) {
            // a door that opened or closed: 1.7.10 did not say which and played either sound by chance (World.playToggleSound knows for a block it can see)
            case 1003 -> OldLevelEvents.door(level, pos, Math.random() < 0.5D ? net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN
                    : net.minecraft.sounds.SoundEvents.WOODEN_DOOR_CLOSE);
            case 2000 -> OldLevelEvents.smoke(level, pos, data);
            case 2005 -> legacyconnector.v1_7_10.net.minecraft.item.ItemDye.func_150918_a(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level),
                    pos.getX(), pos.getY(), pos.getZ(), data);
            case 2006 -> landing(legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), pos.getX(), pos.getY(), pos.getZ(), data);
            default -> { }
        }
    }

    /** The dust of the block something fell on, {@code data} blocks deep beyond the three that do no harm. */
    static void landing(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int data) {
        var block = world.getBlock(x, y, z);
        if (block == null || block.getMaterial() == legacyconnector.v1_7_10.net.minecraft.block.material.Material.air) return;
        double force = Math.min(landingForce(data), 2.5D);
        int count = (int) (150.0D * force);
        java.util.Random random = world.rand;
        String name = "blockdust_" + legacyconnector.v1_7_10.net.minecraft.block.Block.getIdFromBlock(block) + "_" + world.getBlockMetadata(x, y, z);
        for (int i = 0; i < count; i++) {
            float angle = random.nextFloat() * 6.2831855F;
            double spread = random.nextFloat() * 0.25F + 0.75F;
            double up = 0.20000000298023224D + force / 100.0D;
            double vx = net.minecraft.util.Mth.cos(angle) * 0.2F * spread * spread * (force + 0.2D);
            double vz = net.minecraft.util.Mth.sin(angle) * 0.2F * spread * spread * (force + 0.2D);
            world.spawnParticle(name, x + 0.5F, y + 1.0F, z + 0.5F, vx, up, vz);
        }
    }

    static double landingForce(int data) {
        return Math.min(0.2F + data / 15.0F, 10.0F);
    }

    /** 1005: a legacy record's item id (anything else stops the record) becomes the modern "play jukebox song" event, whose data is the song's registry id. */
    private static int[] record(net.minecraft.world.level.LevelAccessor level, int legacyItemId) {
        int song = legacyItemId == 0 ? -1 : Records1710.songId(level, legacyItemId);
        return song < 0 ? new int[] {1011, 0} : new int[] {1010, song};
    }

    private static int[] blockBreak(int data) {
        try {
            var block = BlockBridge.byId(data & 4095);
            if (block == null) return null;
            var state = BlockBridge.toModern(block, (data >> 12) & 15);
            return state == null ? null : new int[] {2001, net.minecraft.world.level.block.Block.getId(state)};
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** A splash by its potion value: the potion's liquid colour, and other particles for one that works at once. */
    private static int[] potion(int damage) {
        try {
            return new int[] {instant(damage) ? 2007 : 2002, legacyconnector.v1_7_10.net.minecraft.potion.PotionHelper.func_77915_a(damage, false)};
        } catch (RuntimeException | LinkageError ignored) {
            return new int[] {2002, 0x385DC6}; // an unknown potion splashes in the default colour
        }
    }

    private static boolean instant(int damage) {
        java.util.List<?> effects = legacyconnector.v1_7_10.net.minecraft.potion.PotionHelper.getPotionEffects(damage, false);
        if (effects == null) return false;
        var types = legacyconnector.v1_7_10.net.minecraft.potion.Potion.potionTypes;
        for (Object o : effects) {
            int id = ((legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect) o).getPotionID();
            if (id >= 0 && id < types.length && types[id] != null && types[id].isInstant()) return true;
        }
        return false;
    }
}
