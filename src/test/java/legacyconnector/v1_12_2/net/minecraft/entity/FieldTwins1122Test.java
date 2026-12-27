package legacyconnector.v1_12_2.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122;

/** Fields of living entities 1.12.2 mods read, which stayed at 0 although the modern entity has the value. */
class FieldTwins1122Test {
    @BeforeAll
    static void game() {
        GameForTests.living();
    }

    @Test
    void whereTheServerLastSaidItIs() throws ReflectiveOperationException {
        var modern = new PrimedTnt(EntityType.TNT, BlocksLevel.of(Map.of()));
        var view = new Entity(modern) {};
        modern.syncPacketPositionCodec(1.5D, 64.0D, -0.25D);
        assertEquals(6144L, Entity.mcc$get$serverPosX(view));
        assertEquals(262144L, Entity.mcc$get$serverPosY(view));
        assertEquals(-1024L, Entity.mcc$get$serverPosZ(view));
        Entity.mcc$set$serverPosZ(view, 4096L);
        assertEquals(4096L, Entity.mcc$get$serverPosZ(view));
        assertEquals(6144L, Entity.mcc$get$serverPosX(view));
    }

    @Test
    void aPlayersValuesAreTheModernPlayers() throws ReflectiveOperationException {
        assertTrue(VanillaFields1122.LIVING_USE_LEFT.is(int.class));
        assertTrue(VanillaFields1122.ENTITY_FIRST_TICK.is(boolean.class));
        var modern = AServerPlayer.of(BlocksLevel.of(Map.of()), GameType.SURVIVAL);
        var player = new EntityPlayerMP(modern);
        modern.removeArrowTime = 9;
        assertEquals(9, EntityLivingBase.mcc$get$arrowHitTimer(player));
        EntityLivingBase.mcc$set$arrowHitTimer(player, 4);
        assertEquals(4, modern.removeArrowTime);
        EntityLivingBase.mcc$set$lastDamage(player, 3.5F);
        assertEquals(3.5F, EntityLivingBase.mcc$get$lastDamage(player));
        EntityLivingBase.mcc$set$activeItemStackUseCount(player, 17);
        assertEquals(17, modern.getUseItemRemainingTicks());
        assertEquals(17, EntityLivingBase.mcc$get$activeItemStackUseCount(player));
        assertEquals(0.0F, EntityPlayer.mcc$get$renderOffsetX(player));
        EntityPlayer.mcc$set$renderOffsetX(player, 1.0F);
        assertEquals(1.0F, EntityPlayer.mcc$get$renderOffsetX(player));
    }
}
