package org.kylebeep.legacyconnector.v1_20_1.client;

import net.minecraft.resources.ResourceLocation;

/**
 * The atlas ids {@code Sheets} holds. A mod reads them while it is constructed, as Fabric mods do to register their sprites, and reading the field makes the
 * class on 1.21.1, which builds the materials of every wood type before the mods have registered theirs ("Sheets loaded too early", signs without
 * textures). The reads are answered from here instead ({@code mc-fields.tsv}).
 *
 * <p>Mods compare the ids with {@code ==} ({@code event.getAtlas().location() == Sheets.CHEST_SHEET}), so every read answers the same object, and
 * {@code SheetsIds1201Mixin} has {@code Sheets} hold these objects too ({@link #shared}); the game's atlases are made with what {@code Sheets} holds.
 */
public final class SheetIds1201 {
    private static final ResourceLocation SHULKER = atlas("shulker_boxes");
    private static final ResourceLocation BED = atlas("beds");
    private static final ResourceLocation BANNER = atlas("banner_patterns");
    private static final ResourceLocation SHIELD = atlas("shield_patterns");
    private static final ResourceLocation SIGN = atlas("signs");
    private static final ResourceLocation CHEST = atlas("chest");
    private static final ResourceLocation ARMOR_TRIMS = atlas("armor_trims");

    private SheetIds1201() {}

    /** The object a mod gets for this id, or {@code id} itself when it is none of these. */
    public static ResourceLocation shared(ResourceLocation id) {
        for (ResourceLocation own : new ResourceLocation[] {SHULKER, BED, BANNER, SHIELD, SIGN, CHEST, ARMOR_TRIMS}) if (own.equals(id)) return own;
        return id;
    }

    public static ResourceLocation shulker() {
        return SHULKER;
    }

    public static ResourceLocation bed() {
        return BED;
    }

    public static ResourceLocation banner() {
        return BANNER;
    }

    public static ResourceLocation shield() {
        return SHIELD;
    }

    public static ResourceLocation sign() {
        return SIGN;
    }

    public static ResourceLocation chest() {
        return CHEST;
    }

    public static ResourceLocation armorTrims() {
        return ARMOR_TRIMS;
    }

    private static ResourceLocation atlas(String name) {
        return ResourceLocation.withDefaultNamespace("textures/atlas/" + name + ".png");
    }
}
