package org.kylebeep.legacyconnector.core;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;

/** What a mob that picks things up sees in an item: a sword by its material's damage, armour by its points, a bow, or none of them. */
public record MobGear(Kind kind, float value) {
    public enum Kind { SWORD, ARMOR, BOW, OTHER }

    public static final MobGear BOW = new MobGear(Kind.BOW, 0.0F), OTHER = new MobGear(Kind.OTHER, 0.0F);

    public static MobGear sword(float materialDamage) {
        return new MobGear(Kind.SWORD, materialDamage);
    }

    public static MobGear armor(int points) {
        return new MobGear(Kind.ARMOR, points);
    }

    /** A modern item that stands for one of an old mod. */
    public interface Weighed {
        MobGear mcc$gear();
    }

    private static MobGear of(Item item) {
        if (item instanceof Weighed old) return old.mcc$gear();
        if (item instanceof SwordItem sword) return sword(sword.getTier().getAttackDamageBonus());
        if (item instanceof ArmorItem armor) return armor(armor.getDefense());
        return item instanceof BowItem ? BOW : OTHER;
    }

    public static boolean isArmor(Item item) {
        return of(item).kind == Kind.ARMOR;
    }

    public enum Answer { TAKE, LEAVE, EQUAL }

    /** Whether a mob takes {@code found} for what it has; null when neither is an old mod's and the game decides. */
    public static Answer compare(Item found, Item has) {
        if (!(found instanceof Weighed) && !(has instanceof Weighed)) return null;
        MobGear a = of(found), b = of(has);
        if (a.kind == Kind.OTHER) return found instanceof Weighed || b.kind != Kind.OTHER ? Answer.LEAVE : null;
        if (a.kind != b.kind) return a.kind == Kind.BOW ? Answer.LEAVE : Answer.TAKE;
        return a.value == b.value ? Answer.EQUAL : a.value > b.value ? Answer.TAKE : Answer.LEAVE;
    }
}
