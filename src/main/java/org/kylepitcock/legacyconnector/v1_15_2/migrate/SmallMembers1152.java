package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.fml.ModLoadingStage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Single members of the game and of Forge that later versions dropped. */
public final class SmallMembers1152 {
    private SmallMembers1152() {}

    /** {@code modContainer.getCurrentState()}, told from how far the game is: NeoForge keeps no stage per mod. */
    public static ModLoadingStage currentState(ModContainer mod) {
        if (ServerLifecycleHooks.getCurrentServer() != null) return ModLoadingStage.DONE;
        return BuiltInRegistries.ITEM instanceof net.minecraft.core.MappedRegistry<?> items && items.frozen ? ModLoadingStage.COMMON_SETUP : ModLoadingStage.CONSTRUCT;
    }

    /** {@code effect.addCurativeItem(stack)}: cures are kinds now; the bucket of milk is the one item among them. */
    public static void addCurativeItem(MobEffectInstance effect, ItemStack stack) {
        if (stack.is(Items.MILK_BUCKET)) effect.getCures().add(EffectCures.MILK);
    }

    /** Written to a food: not taken, meat is an item tag now and a food knows no item. */
    public static void setMeat(net.minecraft.world.food.FoodProperties food, boolean meat) {}

    /** {@code Component.flattenStyle(text)}: a copy that carries the whole style itself. */
    public static Component flattenStyle(Component text) {
        return text.copy();
    }

    /** {@code event.getAttacker()}: the one whose hit the entity is just taking, set before the knock back. */
    public static Entity attacker(LivingKnockBackEvent event) {
        return event.getEntity().getLastHurtByMob();
    }
}
