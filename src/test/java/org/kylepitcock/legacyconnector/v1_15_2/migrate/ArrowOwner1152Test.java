package org.kylepitcock.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Modifier;
import java.util.UUID;
import net.minecraft.world.entity.projectile.Projectile;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.14's and 1.15's public arrow field {@code ownerUUID} (#717). */
class ArrowOwner1152Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theOwnersIdIsReadAndWritten() throws Exception {
        assertTrue(Modifier.isPrivate(Projectile.class.getDeclaredField("ownerUUID").getModifiers()), "the rows are needed while the field is private");
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var arrow = (net.minecraft.world.entity.projectile.Arrow) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(net.minecraft.world.entity.projectile.Arrow.class);
        var shooter = (net.minecraft.world.entity.monster.Zombie) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(net.minecraft.world.entity.monster.Zombie.class);
        UUID id = new UUID(1, 2);
        shooter.setUUID(id);
        arrow.setOwner(shooter);
        assertEquals(id, Misc1152.arrowOwnerUuid(arrow));
        Misc1152.setArrowOwnerUuid(arrow, null);
        assertNull(Misc1152.arrowOwnerUuid(arrow));
        assertNull(arrow.getOwner(), "the owner the arrow remembered is dropped with the id");
    }
}
