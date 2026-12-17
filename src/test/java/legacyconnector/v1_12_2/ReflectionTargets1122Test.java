package legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/**
 * 1.12.2 private fields mods reach by reflection: they must exist on the shim class (else the lookup falls back to a dummy field), either as
 * plain fields or as phantoms with static accessors of the field's type.
 */
class ReflectionTargets1122Test {
    private static final String P = "legacyconnector.v1_12_2.net.minecraft.";

    /** As the other 1.12.2 tests that touch modern game classes: the distribution is set before {@code FMLEnvironment} first loads. */
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Class<?> type(String name) throws ClassNotFoundException {
        return Class.forName(P + name, false, ReflectionTargets1122Test.class.getClassLoader());
    }

    @Test
    void plainFieldsExist() throws Exception {
        assertEquals(java.net.URI.class, type("client.gui.GuiScreen").getDeclaredField("clickedLinkURI").getType());
        assertEquals(boolean.class, type("potion.PotionEffect").getDeclaredField("isSplashPotion").getType());
    }

    @Test
    void phantomFieldsHaveAccessors() throws Exception {
        phantom("entity.EntityAreaEffectCloud", "potion", type("potion.PotionType"));
        phantom("client.multiplayer.WorldClient", "entityList", java.util.Set.class);
        phantom("world.end.DragonFightManager", "bossInfo", type("world.BossInfoServer"));
    }

    private static void phantom(String owner, String field, Class<?> fieldType) throws Exception {
        Class<?> c = type(owner);
        assertEquals(fieldType, c.getDeclaredField(field).getType());
        var getter = c.getDeclaredMethod("mcc$get$" + field, c);
        var setter = c.getDeclaredMethod("mcc$set$" + field, c, fieldType);
        assertEquals(fieldType, getter.getReturnType());
        assertEquals(true, Modifier.isStatic(getter.getModifiers()) && Modifier.isStatic(setter.getModifiers()));
    }

    @Test
    void dragonBarViewSharesTheModernBar() {
        var modern = new net.minecraft.server.level.ServerBossEvent(net.minecraft.network.chat.Component.literal("Ender Dragon"),
                net.minecraft.world.BossEvent.BossBarColor.PINK, net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10);
        modern.setProgress(0.25F);
        var bar = legacyconnector.v1_12_2.net.minecraft.world.BossInfoServer.mcc$wrap(modern);
        assertSame(modern, bar.mcc$modern());
        assertEquals(modern.getId(), bar.getUniqueId());
        assertEquals(legacyconnector.v1_12_2.net.minecraft.world.BossInfo.Overlay.NOTCHED_10, bar.getOverlay());
        assertEquals(0.25F, bar.getPercent());
        bar.setPercent(0.5F);
        assertEquals(0.5F, modern.getProgress());
    }

    @Test
    void beaconColourIsOpaqueArgb() {
        assertEquals(0xFFFF8000, org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122BlockCore.mcc$argb(new float[] {1F, 0.5F, 0F}));
        assertEquals(0xFFFFFFFF, org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122BlockCore.mcc$argb(new float[] {2F, 1F, 1.5F}));
    }
}
