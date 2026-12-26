package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 1.13.2's {@code HorseArmorType}, which 1.14 replaced with the armour item itself. The members keep their 1.13 ids. */
public enum HorseArmorType1132 {
    NONE(0, null, null),
    IRON(5, "iron", "meo"),
    GOLD(7, "gold", "goo"),
    DIAMOND(11, "diamond", "dio");

    private final int protection;
    private final String texture;
    private final String hash;

    HorseArmorType1132(int protection, String name, String hash) {
        this.protection = protection;
        this.texture = name == null ? null : "textures/entity/horse/armor/horse_armor_" + name + ".png";
        this.hash = hash;
    }

    /** {@code getOrdinal}. */
    public int func_188579_a() {
        return ordinal();
    }

    /** {@code getProtection}. */
    public int func_188578_c() {
        return protection;
    }

    /** The same, under the name the translation gives the call (1.14's horse armour item has a {@code getProtection} too). */
    public int getProtection() {
        return protection;
    }

    /** {@code getHash}: part of the key of a horse's layered texture. */
    public String func_188574_d() {
        return hash;
    }

    /** {@code getTextureName}: null without armour. */
    public String func_188573_b() {
        return texture;
    }

    /** {@code getByOrdinal}. */
    public static HorseArmorType1132 func_188575_a(int ordinal) {
        return values()[Math.floorMod(ordinal, values().length)];
    }

    /** {@code getByItem}. */
    public static HorseArmorType1132 func_188576_a(Item item) {
        if (item == Items.IRON_HORSE_ARMOR) return IRON;
        if (item == Items.GOLDEN_HORSE_ARMOR) return GOLD;
        return item == Items.DIAMOND_HORSE_ARMOR ? DIAMOND : NONE;
    }

    /** {@code getByItemStack}. */
    public static HorseArmorType1132 func_188580_a(ItemStack stack) {
        return func_188576_a(stack.getItem());
    }

    /** {@code isHorseArmor(Item)}. */
    public static boolean func_188577_b(Item item) {
        return func_188576_a(item) != NONE;
    }

    public static boolean isHorseArmor(ItemStack stack) {
        return func_188576_a(stack.getItem()) != NONE;
    }
}
