package org.kylebeep.legacyconnector.mixin.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * LIBRARY COMPAT (Cloth Config): a translated mod's bundled old copy gives way to the installed build, which renamed {@code KeyCodeBuilder}'s save consumer.
 * The method is added by the plugin ({@code ClothOldNames}): its return type cannot be named here.
 */
@Pseudo
@Mixin(targets = "me.shedaniel.clothconfig2.impl.builders.KeyCodeBuilder", remap = false)
public abstract class ClothKeyCodeBuilderMixin {
}
