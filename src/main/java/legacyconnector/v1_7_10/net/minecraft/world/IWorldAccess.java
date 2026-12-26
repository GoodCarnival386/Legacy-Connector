package legacyconnector.v1_7_10.net.minecraft.world;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/**
 * A listener for world changes (block updates, sounds, particles, entities), registered with {@code World.addWorldAccess}. It hears of every
 * changed block and every entity that joins or leaves, and of the sounds and particles legacy code makes through the legacy world; the game's own sounds
 * and particles pass it by. The methods have empty bodies because mods for older versions lack some of them.
 */
public interface IWorldAccess {
    /** The block (or its tile entity's description) is sent to the clients, or drawn anew on one. */
    default void markBlockForUpdate(int x, int y, int z) {
    }

    /** The block is drawn anew after a light change. */
    default void markBlockForRenderUpdate(int x, int y, int z) {
    }

    default void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {
    }

    default void playSound(String name, double x, double y, double z, float volume, float pitch) {
    }

    default void playSoundToNearExcept(EntityPlayer player, String name, double x, double y, double z, float volume, float pitch) {
    }

    default void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
    }

    /** An entity joined the world. */
    default void onEntityCreate(Entity entity) {
    }

    /** An entity left the world. */
    default void onEntityDestroy(Entity entity) {
    }

    default void playRecord(String name, int x, int y, int z) {
    }

    default void broadcastSound(int type, int x, int y, int z, int data) {
    }

    default void playAuxSFX(EntityPlayer player, int type, int x, int y, int z, int data) {
    }

    default void destroyBlockPartially(int breakerId, int x, int y, int z, int stage) {
    }

    /** Static entities (paintings, item frames) changed; {@code World.func_147450_X} tells every listener. */
    default void onStaticEntitiesChanged() {
    }
}
