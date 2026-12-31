package org.kylebeep.legacyconnector.v1_7_10.entity;

import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.slf4j.LoggerFactory;

/**
 * Spawn data of legacy hosts: the legacy class name for the fallback types (whose client-side host cannot know it
 * otherwise), then the payload of a legacy {@code IEntityAdditionalSpawnData}, length-prefixed so a mod that reads
 * a different amount than it wrote cannot corrupt the packet. The thrower of a projectile and the mod's data watcher values stand before that payload:
 * FML's client called {@code setThrower}, then filled the watcher, then called {@code readSpawnData}. The values the modern entity holds itself (flags,
 * health) are not among them: they arrive with its own data, right after the spawn.
 */
final class LegacySpawnData {
    private LegacySpawnData() {}

    static void write(LegacyHost host, Entity legacy, RegistryFriendlyByteBuf buf) {
        boolean fallback = LegacyHosts.isFallback(host.mcc$self().getType());
        buf.writeBoolean(fallback);
        if (fallback) {
            // the class the client can build: the entity's own, or the vanilla superclass 1.7.10 sent an unregistered subclass as
            Class<?> client = legacy == null ? null : LegacyHosts.clientClass(legacy.getClass());
            buf.writeUtf(client == null ? "" : client.getName());
        }
        // the vanilla spawn packet's own extras (fireballs), length-prefixed like the mod payload
        var vanilla = org.kylebeep.legacyconnector.core.network.LegacyBuffers.buffer();
        try {
            if (legacy != null) legacy.mcc$writeSpawnExtra(vanilla);
        } catch (RuntimeException | LinkageError e) {
            vanilla.clear();
        }
        buf.writeVarInt(vanilla.readableBytes());
        buf.writeBytes(vanilla);
        vanilla.release();
        // 1.7.10's spawn packet named the shooter of arrows, fireballs and thrown items (S0E "thrower id"): clients read it as shootingEntity /
        // the thrower; a mod's client-side onUpdate (a bow arrow that heals or removes its shooter) otherwise sees none.
        buf.writeVarInt(ownerId(legacy));
        IEntityAdditionalSpawnData data = LegacySpawnExtras.of(legacy);
        buf.writeNbt(data == null ? null : watched(legacy));
        if (data != null) {
            var payload = org.kylebeep.legacyconnector.core.network.LegacyBuffers.buffer();
            try {
                if (!writeGuava(legacy, payload)) data.writeSpawnData(payload);
            } catch (RuntimeException | LinkageError e) {
                LoggerFactory.getLogger("LegacyConnector/Entities").warn("{} failed to write its spawn data: {}", legacy.getClass().getName(), e.toString());
                payload.clear();
            }
            buf.writeVarInt(payload.readableBytes());
            buf.writeBytes(payload);
            payload.release();
        } else {
            buf.writeVarInt(0);
        }
    }

    private static net.minecraft.nbt.CompoundTag watched(Entity legacy) {
        try {
            return legacy.mcc$dataWatcher().mcc$toTag();
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Entities").debug("no watched values of {}: {}", legacy.getClass().getName(), e.toString());
            return null;
        }
    }

    /** An entity without a thrower, and an FML {@code IThrowableEntity} whose thrower is nobody: its client is told that. */
    private static final int NONE = -1, NOBODY = -2;

    private static int ownerId(Entity legacy) {
        try {
            var owner = ownerOf(legacy);
            return owner != null ? owner.getId() : legacy instanceof legacyconnector.v1_7_10.cpw.mods.fml.common.registry.IThrowableEntity ? NOBODY : NONE;
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Entities").debug("no thrower of {}: {}", legacy.getClass().getName(), e.toString());
            return NONE;
        }
    }

    private static net.minecraft.world.entity.Entity ownerOf(Entity legacy) {
        Entity o = null;
        // FML's spawn message named the thrower of its own interface, whatever the entity's class is
        if (legacy instanceof legacyconnector.v1_7_10.cpw.mods.fml.common.registry.IThrowableEntity t) o = t.getThrower();
        else if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow a) o = legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow.mcc$get$shootingEntity(a);
        else if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball f) o = legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball.mcc$get$shootingEntity(f);
        else if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityThrowable t) o = t.getThrower();
        return o == null ? null : o.mcc$entity;
    }

    private static void applyOwner(Entity legacy, net.minecraft.world.level.Level level, int id) {
        if (id == NONE || legacy == null) return;
        net.minecraft.world.entity.Entity modern = id < 0 || level == null ? null : level.getEntity(id);
        if (legacy instanceof legacyconnector.v1_7_10.cpw.mods.fml.common.registry.IThrowableEntity t) {
            // FML told the entity even when its thrower is nobody or not in this client's world
            t.setThrower(modern == null ? null : org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(modern));
            return;
        }
        if (modern == null) return;
        Entity owner = org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(modern);
        if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow a) legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow.mcc$set$shootingEntity(a, owner);
        else if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball f) {
            if (owner instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase l) legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityFireball.mcc$set$shootingEntity(f, l);
        } else if (legacy instanceof legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityThrowable t) {
            if (owner instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase l) t.mcc$setThrower(l);
        }
    }

    /** Client: returns the legacy object created from the class name for fallback types (else the given one). */
    static Entity read(LegacyHost host, Entity legacy, RegistryFriendlyByteBuf buf) {
        boolean fallback = buf.readBoolean();
        if (fallback) {
            String name = buf.readUtf();
            if (legacy == null && !name.isEmpty()) {
                Class<?> cls = LegacyHosts.loadLegacyClass(name);
                if (cls != null) legacy = LegacyHosts.construct(cls, host, host.mcc$self().level());
            }
        }
        int vanillaLength = buf.readVarInt();
        var vanilla = buf.readBytes(vanillaLength);
        try {
            if (legacy != null && vanillaLength > 0) legacy.mcc$readSpawnExtra(vanilla);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Entities").warn("{} failed to read its vanilla spawn data: {}", legacy.getClass().getName(), e.toString());
        } finally {
            vanilla.release();
        }
        // FML numbered the entity and its parts before the mod read its own data (which may register the parts with the client world)
        if (legacy != null) {
            try {
                legacy.setEntityId(legacy.getEntityId());
                legacy.mcc$boundParts();
            } catch (RuntimeException | LinkageError e) {
                LoggerFactory.getLogger("LegacyConnector/Entities").warn("{} failed to take its number: {}", legacy.getClass().getName(), e.toString());
            }
        }
        int thrower = buf.readVarInt();
        try {
            applyOwner(legacy, host.mcc$self().level(), thrower);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Entities").debug("owner of {} not applied: {}", host, e.toString());
        }
        var watched = buf.readNbt();
        try {
            if (legacy != null && watched != null) legacy.mcc$dataWatcher().mcc$fromTag(watched);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Entities").debug("watched values of {} not applied: {}", host, e.toString());
        }
        int length = buf.readVarInt();
        var payload = buf.readBytes(length);
        try {
            IEntityAdditionalSpawnData data = length > 0 ? LegacySpawnExtras.of(legacy) : null;
            if (data != null && !readGuava(legacy, payload)) data.readSpawnData(payload);
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/Entities").warn("{} failed to read its spawn data: {}", legacy.getClass().getName(), e.toString());
        } finally {
            payload.release();
        }
        return legacy;
    }

    // 1.6.4 and older (Forge 6 to 9) took Guava's ByteArrayDataOutput/Input in the two methods; the shim interface takes a ByteBuf, so such a mod's
    // class does not implement it (calling it is an AbstractMethodError). The old form is found on the class and called with Guava streams.

    private static java.lang.invoke.MethodHandle guavaMethod(Class<?> type, String name, Class<?> arg) {
        for (Class<?> k = type; k != null && k != Object.class; k = k.getSuperclass()) {
            var m = org.kylebeep.legacyconnector.util.OwnMethods.own(k, name, arg);
            if (m != null) return m;
        }
        return null;
    }

    private static boolean writeGuava(Entity legacy, io.netty.buffer.ByteBuf payload) {
        var m = guavaMethod(legacy.getClass(), "writeSpawnData", com.google.common.io.ByteArrayDataOutput.class);
        if (m == null) return false;
        com.google.common.io.ByteArrayDataOutput out = com.google.common.io.ByteStreams.newDataOutput();
        org.kylebeep.legacyconnector.util.OwnMethods.invoke(m, legacy, out);
        payload.writeBytes(out.toByteArray());
        return true;
    }

    private static boolean readGuava(Entity legacy, io.netty.buffer.ByteBuf payload) {
        var m = guavaMethod(legacy.getClass(), "readSpawnData", com.google.common.io.ByteArrayDataInput.class);
        if (m == null) return false;
        byte[] bytes = new byte[payload.readableBytes()];
        payload.readBytes(bytes);
        org.kylebeep.legacyconnector.util.OwnMethods.invoke(m, legacy, com.google.common.io.ByteStreams.newDataInput(bytes));
        return true;
    }
}
