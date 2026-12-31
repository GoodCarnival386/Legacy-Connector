package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;

/** {@code Entity.getSlot(401)}: up to 1.20.1 the armour of a horse (400 is its saddle, 500 the first slot of its chest). 1.21.1 knows the other two only. */
public final class HorseArmorSlot1201 {
    private HorseArmorSlot1201() {}

    private static final int ARMOR = 401;

    public static SlotAccess getSlot(Entity entity, int slot) {
        return orArmor(entity, slot, entity.getSlot(slot));
    }

    /** {@code super.getSlot(slot)}. */
    public static SlotAccess superSlot(Object self, int slot) {
        String caller = SuperCalls.superCaller(self, "getSlot(I)Lnet/minecraft/world/entity/SlotAccess;");
        SlotAccess parents;
        try {
            var method = SuperCalls.superMethod(self, caller, "getSlot", MethodType.methodType(SlotAccess.class, int.class));
            parents = method == null ? SlotAccess.NULL : (SlotAccess) method.invokeExact(slot);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
        return orArmor(self, slot, parents);
    }

    /** A mod's own answer stays; where nobody has one, a horse that can wear armour answers with it. */
    private static SlotAccess orArmor(Object self, int slot, SlotAccess answer) {
        if (slot != ARMOR || answer != SlotAccess.NULL || !(self instanceof AbstractHorse horse) || !horse.canUseSlot(EquipmentSlot.BODY)) return answer;
        return new SlotAccess() {
            @Override
            public ItemStack get() {
                return horse.getBodyArmorItem();
            }

            @Override
            public boolean set(ItemStack stack) {
                if (!stack.isEmpty() && !horse.isBodyArmorItem(stack)) return false;
                horse.setBodyArmorItem(stack);
                return true;
            }
        };
    }
}
