package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Writes both solid overrides of a block's properties ({@code forceSolidOn()} and {@code forceSolidOff()} only ever set one), for {@code Materials1192.setStateMaterial}. */
@Mixin(BlockBehaviour.Properties.class)
public interface BlockPropertiesSolidAccess1192 {
    @Accessor("forceSolidOn")
    void legacyconnector$setForceSolidOn(boolean value);

    @Accessor("forceSolidOff")
    void legacyconnector$setForceSolidOff(boolean value);
}
