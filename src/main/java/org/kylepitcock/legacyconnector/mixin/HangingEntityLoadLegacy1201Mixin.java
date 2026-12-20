package org.kylepitcock.legacyconnector.mixin;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * 1.20.1's {@code HangingEntity.readAdditionalSaveData} read the attached block's position and logged a position too far away; 1.21.1 moved it to
 * {@code BlockAttachedEntity}. Put back with the same body ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}), so mods' injections into it, such as
 * a change of how that log line is written, apply.
 */
@Mixin(value = HangingEntity.class, priority = 100)
public abstract class HangingEntityLoadLegacy1201Mixin extends BlockAttachedEntity {
    @Unique
    private static final Logger LEGACYCONNECTOR$LOGGER = LogUtils.getLogger();

    protected HangingEntityLoadLegacy1201Mixin(EntityType<? extends BlockAttachedEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        BlockPos at = new BlockPos(tag.getInt("TileX"), tag.getInt("TileY"), tag.getInt("TileZ"));
        if (!at.closerThan(this.blockPosition(), 16.0)) {
            LEGACYCONNECTOR$LOGGER.error("Hanging entity at invalid position: {}", at);
        } else {
            this.pos = at;
        }
    }
}
