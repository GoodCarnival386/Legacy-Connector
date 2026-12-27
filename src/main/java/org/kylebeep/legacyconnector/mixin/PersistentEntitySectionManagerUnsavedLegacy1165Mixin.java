package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.kylebeep.legacyconnector.v1_16_5.migrate.UnsavedEntities1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/** An entity a mod up to 1.16.5 never saves sleeps in its section until its chunk is really unloaded ({@link UnsavedEntities1165}). */
@Mixin(PersistentEntitySectionManager.class)
public abstract class PersistentEntitySectionManagerUnsavedLegacy1165Mixin<T extends EntityAccess> implements UnsavedEntities1165.Sections {
    @Shadow @Final
    EntitySectionStorage<T> sectionStorage;

    @ModifyExpressionValue(method = "storeChunkSections", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;collect(Ljava/util/stream/Collector;)Ljava/lang/Object;"))
    private Object legacyconnector$written(Object entities) {
        return entities instanceof List<?> list ? UnsavedEntities1165.written(list) : entities;
    }

    @Override
    public void legacyconnector$chunkGone(long chunk) {
        List<EntityAccess> gone = null;
        for (var section : this.sectionStorage.getExistingSectionsInChunk(chunk).toList()) {
            for (T entity : section.getEntities().toList()) {
                if (!UnsavedEntities1165.staysWithChunk(entity)) continue;
                if (gone == null) gone = new ArrayList<>();
                List<EntityAccess> found = gone;
                entity.getPassengersAndSelf().filter(e -> !(e instanceof Player)).forEach(found::add);
            }
        }
        // the level callback takes it out of its section and frees its id
        if (gone != null) for (EntityAccess entity : gone) entity.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
    }
}
