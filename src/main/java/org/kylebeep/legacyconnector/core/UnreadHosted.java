package org.kylebeep.legacyconnector.core;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.LoggerFactory;

/**
 * Block entities and entities of translated mods whose own loading throws. 1.21.1 logs it and goes on without the object, and the next save of the chunk
 * is without its data. Here the saved data is kept as it is, and read again at every load, so that a fixed build finds it. Never for other mods.
 */
public final class UnreadHosted {
    /** Under this key of a marker entity's persistent data: the entity it stands for. */
    public static final String ENTITY_KEY = "legacyconnector_unread_entity";

    /** A block entity that stands in for one whose data could not be read, and saves that data instead of its own. */
    public interface Holder {
        void legacyconnector$keepUnread(CompoundTag saved);
    }

    private UnreadHosted() {}

    private static ResourceLocation hosted(CompoundTag tag, Predicate<String> isHosted) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        return id != null && isHosted.test(id.getNamespace()) ? id : null;
    }

    private static void report(ResourceLocation id, String where) {
        LegacyProblems.record(LegacyProblems.Kind.NBT_FAILURE, id.getNamespace(), id + " " + where, "could not be loaded; its saved data is kept");
        LoggerFactory.getLogger("LegacyConnector/SavedData").warn("{} at {} could not be loaded (see above); its saved data is kept as it is", id, where);
    }

    /** What to have at {@code pos} after loading {@code tag} failed: a new block entity of its type that keeps the data, or null as before. */
    public static BlockEntity blockEntity(BlockPos pos, BlockState state, CompoundTag tag, Predicate<String> isHosted) {
        ResourceLocation id = hosted(tag, isHosted);
        if (id == null) return null;
        var type = net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null || !type.isValid(state)) return null;
        try {
            BlockEntity fresh = type.create(pos, state);
            if (!(fresh instanceof Holder)) return null;
            ((Holder) fresh).legacyconnector$keepUnread(tag.copy());
            report(id, pos.toShortString());
            return fresh;
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/SavedData").warn("No block entity could keep the data of {} at {}: {}", id, pos.toShortString(), e.toString());
            return null;
        }
    }

    /**
     * After an entity was loaded from {@code tag}: what failed is replaced by a marker (no tick, no model, no collision, so no code of the mod runs on a
     * half-read object) that keeps the data, and a marker that keeps an entity which loads now is that entity again.
     */
    public static Optional<Entity> entity(Optional<Entity> loaded, CompoundTag tag, Level level, Predicate<String> isHosted) {
        if (loaded.isPresent()) {
            Entity entity = loaded.get();
            if (entity.getType() != EntityType.MARKER || !entity.getPersistentData().contains(ENTITY_KEY)) return loaded;
            CompoundTag kept = entity.getPersistentData().getCompound(ENTITY_KEY);
            if (hosted(kept, isHosted) == null) return loaded;
            try {
                Optional<Entity> again = EntityType.create(kept.copy(), level);
                return again.isPresent() ? again : loaded;
            } catch (RuntimeException | LinkageError e) {
                return loaded;
            }
        }
        ResourceLocation id = hosted(tag, isHosted);
        if (id == null || !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return loaded;
        Entity marker = EntityType.MARKER.create(level);
        if (marker == null) return loaded;
        ListTag pos = tag.getList("Pos", Tag.TAG_DOUBLE);
        marker.setPos(pos.getDouble(0), pos.getDouble(1), pos.getDouble(2));
        if (tag.hasUUID("UUID")) marker.setUUID(tag.getUUID("UUID"));
        CompoundTag kept = tag.copy();
        kept.remove("Passengers"); // the riders are loaded, and saved, as entities of their own
        marker.getPersistentData().put(ENTITY_KEY, kept);
        report(id, marker.blockPosition().toShortString());
        return Optional.of(marker);
    }
}
