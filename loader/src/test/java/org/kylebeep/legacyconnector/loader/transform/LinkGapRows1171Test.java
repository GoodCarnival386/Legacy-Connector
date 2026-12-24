package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Members a 1.17.1 jar (and the later versions that still had them) named without a row: each row must reach every version whose original has the member. */
class LinkGapRows1171Test {
    private static final String W = "org/kylebeep/legacyconnector/";

    private static void call(String key, String helper, String... versions) {
        for (String v : versions) {
            Mc1201Tables.Call c = Mc1201Tables.forSource(v).calls.get(key);
            assertNotNull(c, v + " lacks " + key);
            assertEquals(helper, c.helper().startsWith("=") ? c.helper() : c.helper() + "." + c.helperName(), v);
        }
    }

    private static void field(String key, String post, String... versions) {
        for (String v : versions) {
            Mc1201Tables.Field f = Mc1201Tables.forSource(v).fields.get(key);
            assertNotNull(f, v + " lacks " + key);
            assertEquals(post, f.post(), v);
        }
    }

    private static void member(String key, String name, String... versions) {
        for (String v : versions) assertEquals(name, Mc1201Tables.forSource(v).members.get(key), v + " " + key);
    }

    /** The versions were read in Forge's patches and classes for each version and in the authlib each version shipped. */
    @Test
    void whatForgeAndAuthlibKept() {
        String state = "com/mojang/blaze3d/platform/GlStateManager.";
        call("net/minecraft/server/level/ServerLevel.initCapabilities()V", W + "v1_15_2/migrate/Wrappers1152.initCapabilities", "1.15.2", "1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1");
        call("com/mojang/authlib/yggdrasil/YggdrasilAuthenticationService.<init>(Ljava/net/Proxy;Ljava/lang/String;)V", W + "v1_16_5/migrate/OtherMc1165.newAuthenticationService",
                "1.16.5", "1.17.1", "1.18.2", "1.19.2");
        for (String xy : List.of("X", "Y")) {
            field(state + "lastBrightness" + xy + ":F", W + "v1_16_5/migrate/GlFixed1165.lastBrightness" + xy, "1.16.5");   // 1.16 sent light through the call Forge watched
            field(state + "lastBrightness" + xy + ":F", W + "v1_20_1/migrate/ForgeMembers1201.lastBrightness" + xy, "1.17.1", "1.18.2", "1.19.2", "1.20.1");
            call(state + "$put$lastBrightness" + xy + "(F)V", W + "v1_20_1/migrate/ForgeMembers1201.lastBrightness" + xy, "1.17.1", "1.18.2", "1.19.2", "1.20.1");
        }
        member("net/minecraft/client/KeyMapping.getKeyModifierDefault()Lnet/neoforged/neoforge/client/settings/KeyModifier;", "getDefaultKeyModifier", "1.16.5", "1.17.1");
        member("net/minecraft/client/KeyMapping.hasKeyCodeModifierConflict(Lnet/minecraft/client/KeyMapping;)Z", "hasKeyModifierConflict", "1.16.5", "1.17.1");
        member("net/minecraft/client/renderer/entity/ItemRenderer.ENCHANT_GLINT_LOCATION:Lnet/minecraft/resources/ResourceLocation;", "ENCHANTED_GLINT_ITEM",
                "1.16.5", "1.17.1", "1.18.2", "1.19.2");
    }
}
