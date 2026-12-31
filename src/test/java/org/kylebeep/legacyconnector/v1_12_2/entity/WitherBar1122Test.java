package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.world.BossInfo;
import legacyconnector.v1_12_2.net.minecraft.world.BossInfoServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** The bar of the game's wither is the one an old mod finds in it, and the one it puts there is the one that is shown. */
class WitherBar1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    public static class Own extends EntityWither {
        public Own(legacyconnector.v1_12_2.net.minecraft.world.World world) {
            super(world);
        }
    }

    private static Object shown(WitherBoss wither) {
        return new ModernField1122(WitherBoss.class, "bossEvent").getObject(wither);
    }

    @Test
    void theGamesWitherShowsTheModsBar() throws ReflectiveOperationException {
        var wither = new WitherBoss(EntityType.WITHER, BlocksLevel.of(Map.of()).withWorldData());
        var view = (EntityWither) EntityBridge1122.wrap(wither);
        var bar = EntityWither.mcc$get$bossInfo(view);
        assertSame(shown(wither), bar.mcc$modern());
        assertSame(bar, EntityWither.mcc$get$bossInfo(view));
        assertEquals(BossInfo.Color.PURPLE, bar.getColor());
        var own = new BossInfoServer(new TextComponentString("Mine"), BossInfo.Color.GREEN, BossInfo.Overlay.NOTCHED_6);
        EntityWither.mcc$set$bossInfo(view, own);
        assertSame(own.mcc$modern(), shown(wither));
        assertSame(own, EntityWither.mcc$get$bossInfo(view));
    }

    @Test
    void aModsWitherKeepsItsOwn() throws ReflectiveOperationException {
        var wither = HostedMob1122.of(Own.class);
        var bar = EntityWither.mcc$get$bossInfo(wither);
        assertNotNull(bar);
        var own = new BossInfoServer(new TextComponentString("Mine"), BossInfo.Color.GREEN, BossInfo.Overlay.NOTCHED_6);
        EntityWither.mcc$set$bossInfo(wither, own);
        assertSame(own, EntityWither.mcc$get$bossInfo(wither));
        wither.setCustomNameTag("Named");
        assertEquals("Named", own.mcc$modern().getName().getString());
    }
}
