package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import com.mojang.brigadier.ResultConsumer;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.20.1 calls 1.21.1 reshaped: advancement reward recipes as an array, a brigadier result consumer as the command result callback. */
class ReshapedCalls1201Test {

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void advancementRecipesAreTheListAsAnArrayInOrder() {
        ResourceLocation a = ResourceLocation.fromNamespaceAndPath("m", "a"), b = ResourceLocation.fromNamespaceAndPath("m", "b");
        AdvancementRewards rewards = new AdvancementRewards(0, List.of(), List.of(a, b), Optional.empty());
        assertArrayEquals(new ResourceLocation[] {a, b}, RemovedCalls1201.advancementRecipes(rewards));
        assertArrayEquals(new ResourceLocation[0], RemovedCalls1201.advancementRecipes(AdvancementRewards.EMPTY));
    }

    @Test
    void aResultConsumerHearsEveryResultWithTheStackItWasSetOn() {
        CommandSourceStack source = new CommandSourceStack(CommandSource.NULL, Vec3.ZERO, Vec2.ZERO, null, 4, "test", Component.literal("test"), null, null);
        AtomicReference<CommandContext<CommandSourceStack>> seen = new AtomicReference<>();
        int[] got = {-1, -1};
        ResultConsumer<CommandSourceStack> consumer = (ctx, success, result) -> {
            seen.set(ctx);
            got[0] = success ? 1 : 0;
            got[1] = result;
        };
        CommandSourceStack with = RemovedCalls1201.withCallback(source, consumer);
        assertNotSame(source, with, "a new stack, as in 1.20.1");
        with.callback().onResult(true, 7);
        assertEquals(1, got[0]);
        assertEquals(7, got[1]);
        assertSame(with, seen.get().getSource(), "the consumer reads its source from the context");
        with.callback().onResult(false, 0);
        assertEquals(0, got[0]);
        assertTrue(RemovedCalls1201.withCallback(source, null).callback() == net.minecraft.commands.CommandResultCallback.EMPTY, "no consumer: no callback");
    }
}
