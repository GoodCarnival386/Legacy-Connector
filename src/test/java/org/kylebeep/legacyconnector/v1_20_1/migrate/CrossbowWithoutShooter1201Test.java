package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.reflect.Method;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** The charge time a crossbow answers when nobody holds it: 25 ticks, 5 less per level, as up to 1.20.6. */
class CrossbowWithoutShooter1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    /** The mixin's handler, called as a plain method (mixins are not applied here); the answer in ticks as {@code getChargeDuration} makes them. */
    private static int ticks(ItemStack stack, LivingEntity shooter, Operation<Float> game) throws ReflectiveOperationException {
        Method handler = Class.forName("org.kylebeep.legacyconnector.mixin.CrossbowChargeNoShooter1201Mixin")
                .getDeclaredMethod("legacyconnector$noShooter", ItemStack.class, LivingEntity.class, float.class, Operation.class);
        handler.setAccessible(true);
        return (int) ((float) handler.invoke(null, stack, shooter, 1.25F, game) * 20.0F);
    }

    @Test
    void theOldTimeIsAnsweredWithoutAskingTheGame() throws ReflectiveOperationException {
        Operation<Float> game = arguments -> {
            throw new AssertionError("asked without a shooter");
        };
        HolderOwner<Enchantment> owner = new HolderOwner<>() {
        };
        Holder<Enchantment> quickCharge = Holder.Reference.createStandAlone(owner, Enchantments.QUICK_CHARGE);
        for (int level = 0; level <= 5; level++) {
            ItemStack stack = new ItemStack(Items.CROSSBOW);
            if (level > 0) {
                ItemEnchantments.Mutable all = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                all.set(quickCharge, level);
                stack.set(DataComponents.ENCHANTMENTS, all.toImmutable());
            }
            assertEquals(25 - 5 * level, ticks(stack, null, game), "level " + level);
        }
    }

    @Test
    void withAShooterTheGameAnswers() throws ReflectiveOperationException {
        assertEquals(10, ticks(new ItemStack(Items.CROSSBOW), Allocated.of(Zombie.class), arguments -> 0.5F));
    }
}
