package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import io.netty.buffer.ByteBuf;
import java.lang.reflect.Method;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.util.TriState;

/**
 * Citadel 2.x for 1.20.1 against Citadel 2.7 for 1.21.1 ({@code lib-calls.tsv}, {@code lib-classes.tsv}): its events carry a {@code TriState} result
 * instead of Forge's {@code Event.Result}, and some 1.20.1 classes and helpers are gone. Citadel is not a compile dependency of the layer, so its
 * objects arrive as {@code Object}.
 */
public final class CitadelCompat {
    private CitadelCompat() {
    }

    /**
     * {@code event.setResult(Result)}: the event's {@code TriState} result. Every Forge 1.20.1 event took a result, used only by those that read it; a
     * Citadel 2.7 event without one ignores it, as such an event did.
     */
    public static void setResult(Object event, Event$Result result) {
        TriState state = switch (result) {
            case ALLOW -> TriState.TRUE;
            case DENY -> TriState.FALSE;
            default -> TriState.DEFAULT;
        };
        Method m;
        try {
            m = event.getClass().getMethod("setResult", TriState.class);
        } catch (NoSuchMethodException e) {
            return; // an event without a result
        }
        try {
            m.invoke(event, state);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Citadel event " + event.getClass().getName() + " refused setResult(" + state + ")", e);
        }
    }

    /** {@code event.getResult()}: DEFAULT for an event without a result, as Forge answered for one nobody set. */
    public static Event$Result getResult(Object event) {
        Method m;
        try {
            m = event.getClass().getMethod("getResult");
        } catch (NoSuchMethodException e) {
            return Event$Result.DEFAULT;
        }
        try {
            Object state = m.invoke(event);
            if (state == TriState.TRUE) return Event$Result.ALLOW;
            if (state == TriState.FALSE) return Event$Result.DENY;
            return Event$Result.DEFAULT;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Citadel event " + event.getClass().getName() + " refused getResult()", e);
        }
    }

    /** {@code PacketBufferUtils.writeItemStack(buf, stack)} (gone in 2.7): the item stack as 1.20.1's {@code FriendlyByteBuf.writeItem} wrote it. */
    public static void writeItemStack(ByteBuf buf, ItemStack stack) {
        MiscCompat.writeItem(buf instanceof FriendlyByteBuf f ? f : new FriendlyByteBuf(buf), stack);
    }

    /** {@code PacketBufferUtils.readItemStack(buf)} (gone in 2.7). */
    public static ItemStack readItemStack(ByteBuf buf) {
        return MiscCompat.readItem(buf instanceof FriendlyByteBuf f ? f : new FriendlyByteBuf(buf));
    }

    /**
     * Citadel 1.20.1's {@code CustomArmorMaterial} (gone in 2.7): an armour material from its numbers, the base class of mods' own materials (1.21.1
     * builds the registered material from it, {@link ArmorCompat}). Durability is the same for every piece, protection is indexed by the piece, and a
     * material without a repair item repairs with nothing, as before.
     */
    public static class CustomArmorMaterial implements LegacyArmorMaterial {
        private final String name;
        private final int durability;
        private final int[] damageReduction;
        private final int encantability;
        private final SoundEvent sound;
        private final float toughness;
        private Ingredient ingredient;
        public float knockbackResistance;

        public CustomArmorMaterial(String name, int durability, int[] damageReduction, int encantability, SoundEvent sound, float toughness, float knockbackResistance) {
            this.name = name;
            this.durability = durability;
            this.damageReduction = damageReduction;
            this.encantability = encantability;
            this.sound = sound;
            this.toughness = toughness;
            this.knockbackResistance = knockbackResistance;
        }

        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return durability;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return damageReduction[type.ordinal()];
        }

        @Override
        public int getEnchantmentValue() {
            return encantability;
        }

        @Override
        public SoundEvent getEquipSound() {
            return sound;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return ingredient == null ? Ingredient.EMPTY : ingredient;
        }

        public void setRepairMaterial(Ingredient ingredient) {
            this.ingredient = ingredient;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public float getToughness() {
            return toughness;
        }

        @Override
        public float getKnockbackResistance() {
            return knockbackResistance;
        }
    }
}
