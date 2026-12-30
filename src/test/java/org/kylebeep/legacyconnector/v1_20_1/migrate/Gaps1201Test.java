package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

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
    void aPlainRegistryAccessIsAnsweredAsAFrozenOne() {
        RegistryAccess plain = new RegistryAccess.ImmutableRegistryAccess(List.of());
        RegistryAccess.Frozen frozen = MiddleClientCompat.frozen(plain);
        assertEquals(plain.registries().count(), frozen.registries().count());
        assertSame(frozen, MiddleClientCompat.frozen(frozen));
        assertNull(MiddleClientCompat.frozen(null));
    }
}
