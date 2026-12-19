package org.kylepitcock.legacyconnector.v1_18_2.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Forge 37 to 40's {@code IItemRenderProperties.getArmorModel(entity, stack, slot, default)}, which answered null for "use the default model"
 * (Forge 41: {@code getHumanoidArmorModel}, which answers the default itself; NeoForge copies the default's pose onto whatever it gets, so a null
 * would fail there). A mod class overriding the old method implements this interface (stage B mc-bridges.tsv, {@code self:} row) and gets
 * {@code getHumanoidArmorModel}, which is {@link #humanoid}.
 */
public interface LegacyArmorModel1182 {
    HumanoidModel<?> getArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original);

    /** The bridged {@code getHumanoidArmorModel}: the mod's model, or the default one where the mod answered null. */
    static HumanoidModel<?> humanoid(Object self, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        HumanoidModel<?> model = ((LegacyArmorModel1182) self).getArmorModel(entity, stack, slot, original);
        return model != null ? model : original;
    }

    /** A call of the old method on any client extensions (the default answers null in Forge 40, so the call keeps null for "no replacement"). */
    static HumanoidModel<?> call(IClientItemExtensions ext, LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (ext instanceof LegacyArmorModel1182 legacy) return legacy.getArmorModel(entity, stack, slot, original);
        HumanoidModel<?> model = ext.getHumanoidArmorModel(entity, stack, slot, original);
        return model == original ? null : model;
    }
}
