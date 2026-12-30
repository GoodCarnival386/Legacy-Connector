package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Members 1.20.1 had that had no answer: what the layer's helpers say. */
class Gaps1201Test {
    private static ResourceLocation at(String path) {
        return ResourceLocation.fromNamespaceAndPath("test", path);
    }

    private static final PlayerSkin GAME = new PlayerSkin(at("skin"), "url", at("cape"), at("elytra"), PlayerSkin.Model.WIDE, true);

    @Test
    void aPlayerWithNoGetterOfItsOwnKeepsTheGamesRecord() {
        assertSame(GAME, LegacyPlayerSkin1201.apply(new Object(), GAME));
    }

    @Test
    void whatAModsGettersAnswerGoesIntoTheRecord() {
        class Own implements LegacySkinTexture1201, LegacyModelName1201, LegacyCloakTexture1201, LegacyListedPlayer1201 {
            boolean listed = true;

            @Override
            public boolean legacyconnector$listed() {
                return listed;
            }

            @Override
            public ResourceLocation getSkinTextureLocation() {
                // super.getSkinTextureLocation() comes back here through getSkin(): the game's record answers
                assertSame(GAME, LegacyPlayerSkin1201.apply(this, GAME));
                return at("own");
            }

            @Override
            public String getModelName() {
                return "slim";
            }

            @Override
            public ResourceLocation getCloakTextureLocation() {
                return at("own_cape");
            }
        }
        Own own = new Own();
        PlayerSkin skin = LegacyPlayerSkin1201.apply(own, GAME);
        assertEquals(new PlayerSkin(at("own"), "url", at("own_cape"), at("elytra"), PlayerSkin.Model.SLIM, true), skin);
        assertEquals(skin, LegacyPlayerSkin1201.apply(own, GAME), "asked again");
        // 1.20.1 drew no cape for a player without a list entry, whatever the location
        own.listed = false;
        assertNull(LegacyPlayerSkin1201.apply(own, GAME).capeTexture());
    }

    @Test
    void aModsCapeLoadedAnswerDecidesTheCape() {
        LegacyCapeLoaded1201 no = () -> false;
        assertNull(LegacyPlayerSkin1201.apply(no, GAME).capeTexture());
        LegacyCapeLoaded1201 yes = () -> true;
        assertEquals(at("cape"), LegacyPlayerSkin1201.apply(yes, GAME).capeTexture());
    }

    @Test
    void eachBuiltInEnchantmentCategoryIsAClassOfItsOwnInTheOldOrder() {
        List<String> names = List.of("ARMOR", "ARMOR_FEET", "ARMOR_LEGS", "ARMOR_CHEST", "ARMOR_HEAD", "WEAPON", "DIGGER", "FISHING_ROD", "TRIDENT",
                "BREAKABLE", "BOW", "WEARABLE", "CROSSBOW", "VANISHABLE");
        for (int i = 0; i < names.size(); i++) {
            LegacyEnchantmentCategory c = LegacyEnchantmentCategory.values()[i];
            assertEquals(names.get(i), c.name());
            assertEquals(LegacyEnchantmentCategory.class.getName() + "$" + (i + 1), c.getClass().getName());
        }
        assertSame(LegacyEnchantmentCategory.class, LegacyEnchantmentCategory.MACE.getClass());
    }

    @Test
    void vanishableAsksBreakableAsIn1201() {
        // 1.20.1's own class of VANISHABLE ends in BREAKABLE.canEnchant(item): a hook of BREAKABLE counts there too
        GameForTests.boot();
        assertTrue(LegacyEnchantmentCategory.VANISHABLE.canEnchant(Items.IRON_PICKAXE));
        assertTrue(LegacyEnchantmentCategory.VANISHABLE.canEnchant(Items.CARVED_PUMPKIN));
        assertFalse(LegacyEnchantmentCategory.VANISHABLE.canEnchant(Items.STICK));
    }

    @Test
    void whatAHookMakesAWeaponGetsTheSwordTags() {
        GameForTests.boot();
        var out = new java.util.HashMap<String, java.util.function.Supplier<byte[]>>();
        LegacyEnchantments.hookedCategoryTags(LegacyEnchantmentCategory.WEAPON::canEnchant, out);
        assertEquals(java.util.Set.of(), out.keySet(), "no hook, no file");
        LegacyEnchantments.hookedCategoryTags(i -> i == Items.STICK || i == Items.IRON_SWORD, out);
        String own = "{\"replace\":false,\"values\":[\"minecraft:stick\"]}", at = "data/minecraft/tags/item/enchantable/";
        assertEquals(java.util.Set.of(at + "sword.json", at + "sharp_weapon.json"), out.keySet());
        for (var file : out.values()) assertEquals(own, new String(file.get(), java.nio.charset.StandardCharsets.UTF_8));
    }

    @Test
    void theTwoOldEntityTypePredicatesAnswerAsTheyDid() {
        GameForTests.boot();
        var type = EntityTypeView1201.asType(EntityTypePredicate.of(EntityType.PIG));
        assertSame(EntityType.PIG, type.type);
        assertTrue(type.matches(EntityType.PIG));
        assertFalse(type.matches(EntityType.COW));
        assertEquals("\"minecraft:pig\"", type.serializeToJson().toString());
        var tag = EntityTypeView1201.asTag(EntityTypePredicate.of(EntityTypeTags.SKELETONS));
        assertEquals("\"#minecraft:skeletons\"", tag.serializeToJson().toString());
        assertEquals(EntityType.PIG.is(EntityTypeTags.SKELETONS), tag.matches(EntityType.PIG));
        assertFalse(EntityTypeView1201.isTag(EntityTypePredicate.of(EntityType.PIG)));
        assertFalse(EntityTypeView1201.isType(EntityTypePredicate.of(EntityTypeTags.SKELETONS)));
    }

    /** A player class of a mod; made without its constructor. */
    static class Listed extends net.minecraft.client.player.RemotePlayer implements LegacyListedPlayer1201 {
        boolean listed;

        Listed() {
            super(null, null);
        }

        @Override
        public boolean legacyconnector$listed() {
            return listed;
        }
    }

    static class WithItsOwnCape extends Listed implements LegacyCapeLoaded1201 {
        @Override
        public boolean isCapeLoaded() {
            return !listed;
        }
    }

    @Test
    void capeLoadedMeansListedAndAModsOwnAnswerComesFirst() throws ReflectiveOperationException {
        GameForTests.entities();
        Listed player = Allocated.of(Listed.class);
        for (boolean listed : new boolean[] {true, false}) {
            player.listed = listed;
            assertEquals(listed, MiddleClientCompat.isCapeLoaded(player));
            assertEquals(listed, MiddleClientCompat.isElytraLoaded(player));
        }
        assertTrue(MiddleClientCompat.isCapeLoaded(Allocated.of(WithItsOwnCape.class)));
    }

    @Test
    void aPlainRegistryAccessIsAnsweredAsAFrozenOne() {
        RegistryAccess plain = new RegistryAccess.ImmutableRegistryAccess(List.of());
        RegistryAccess.Frozen frozen = MiddleClientCompat.frozen(plain);
        assertEquals(plain.registries().count(), frozen.registries().count());
        assertSame(frozen, MiddleClientCompat.frozen(frozen));
        assertNull(MiddleClientCompat.frozen(null));
    }
}
