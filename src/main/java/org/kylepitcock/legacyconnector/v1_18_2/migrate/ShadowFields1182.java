package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Random;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.WanderingTraderSpawner;

/**
 * Minecraft fields a 1.18.2 mod's mixin {@code @Shadow}s whose type or form changed by 1.21.1 ({@code $get$} rows of the stage B table):
 * <ul>
 *   <li>{@code WanderingTraderSpawner.random}: a {@code Random} in 1.18.2, a {@code RandomSource} now (Apotheosis and Supplementaries pick their
 *   trader's spawn spot with it): a {@code Random} view of the spawner's own source, so the draws still advance it.</li>
 *   <li>{@code MinecraftServer.registryHolder}: the server's frozen registries, {@code registryAccess()} now (BYG appends its global features).</li>
 * </ul>
 */
public final class ShadowFields1182 {
    private ShadowFields1182() {}

    private static final VarHandle TRADER_RANDOM = handle(WanderingTraderSpawner.class, "random", RandomSource.class);

    private static VarHandle handle(Class<?> owner, String name, Class<?> type) {
        try {
            return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findVarHandle(owner, name, type);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** 1.18.2 {@code WanderingTraderSpawner.random}. */
    public static Random traderRandom(WanderingTraderSpawner spawner) {
        RandomSource source = TRADER_RANDOM == null ? null : (RandomSource) TRADER_RANDOM.get(spawner);
        return Random1182.random(source != null ? source : RandomSource.create());
    }

    /** 1.18.2 {@code MinecraftServer.registryHolder}. */
    public static RegistryAccess.Frozen registryHolder(MinecraftServer server) {
        return server.registryAccess();
    }
}
