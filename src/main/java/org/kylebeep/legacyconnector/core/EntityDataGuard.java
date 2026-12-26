package org.kylebeep.legacyconnector.core;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SyncedDataHolder;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.LoggerFactory;

/**
 * Keeps one entity data value that cannot be encoded from ending the player's connection (and, the entity being saved, from keeping the world closed):
 * the packet is encoded on the network thread, where the failure disconnects. Such an entry is left out, with one log line.
 *
 * <p>A legacy mod's entity is tried with every value it sends; other entities (which may carry data a legacy mod added) once per serializer and
 * value class.
 */
public final class EntityDataGuard {
    private EntityDataGuard() {}

    private record Kind(Object serializer, Class<?> value) {}

    private static final Set<Kind> ENCODED = ConcurrentHashMap.newKeySet();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    /**
     * The default an entity's data starts with. Old mods defined an optional value with null (Ice and Fire 1.15.2's dread horse, its commander): the old
     * game never read a default, 1.21.1 compares with it when the entity is first sent and failed, so the entity could not be spawned.
     */
    public static Object defaultValue(EntityDataSerializer<?> serializer, Object value) {
        if (value != null) return value;
        if (serializer == EntityDataSerializers.OPTIONAL_UNSIGNED_INT) return OptionalInt.empty();
        if (serializer == EntityDataSerializers.OPTIONAL_UUID || serializer == EntityDataSerializers.OPTIONAL_BLOCK_POS
                || serializer == EntityDataSerializers.OPTIONAL_BLOCK_STATE || serializer == EntityDataSerializers.OPTIONAL_GLOBAL_POS
                || serializer == EntityDataSerializers.OPTIONAL_COMPONENT) return Optional.empty();
        return null;
    }

    public static List<SynchedEntityData.DataValue<?>> filter(SyncedDataHolder holder, List<SynchedEntityData.DataValue<?>> values) {
        if (values == null || !(holder instanceof Entity entity)) return values;
        boolean legacy = LegacyProblems.isLegacyNamespace(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace());
        List<SynchedEntityData.DataValue<?>> kept = null;
        for (int i = 0; i < values.size(); i++) {
            SynchedEntityData.DataValue<?> v = values.get(i);
            Throwable failure = tryEncode(entity, v, legacy);
            if (failure != null && kept == null) kept = new ArrayList<>(values.subList(0, i));
            if (failure == null) {
                if (kept != null) kept.add(v);
            } else if (REPORTED.add(entity.getClass().getName() + "#" + v.id())) {
                LoggerFactory.getLogger("LegacyConnector/EntityData").error("{}: entity data {} ({}) cannot be sent to clients and is left out",
                        entity.getClass().getName(), v.id(), v.value() == null ? null : v.value().getClass().getName(), failure);
            }
        }
        return kept == null ? values : kept;
    }

    private static Throwable tryEncode(Entity entity, SynchedEntityData.DataValue<?> v, boolean always) {
        Kind kind = new Kind(v.serializer(), v.value() == null ? null : v.value().getClass());
        if (!always && ENCODED.contains(kind)) return null;
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), entity.registryAccess(), ConnectionType.NEOFORGE);
        try {
            v.write(buffer);
            ENCODED.add(kind);
            return null;
        } catch (Exception | LinkageError e) {
            return e;
        } finally {
            buffer.release();
        }
    }
}
