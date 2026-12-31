package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;

/** Fabulous graphics post the end of the weather inside the weather's own picture: a pass 1 kept until then was hidden by everything solid. */
class LatePassFabulousTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void stage(RenderLevelStageEvent.Stage stage) throws Exception {
        var event = Allocated.of(RenderLevelStageEvent.class);
        Allocated.set(event, RenderLevelStageEvent.class, "stage", stage);
        var thread = RenderSystem.class.getDeclaredField("renderThread"); // only it may ask for the view
        thread.setAccessible(true);
        Object before = thread.get(null);
        thread.set(null, Thread.currentThread());
        try {
            LatePasses.onStage(event);
        } finally {
            thread.set(null, before);
        }
    }

    private static boolean kept(GraphicsStatus graphics) throws Exception {
        try (var game = new RunningGame(); var bytes = new ByteBufferBuilder(256)) {
            var mode = Allocated.of(OptionInstance.class);
            Allocated.set(mode, OptionInstance.class, "value", graphics);
            Allocated.set(game.minecraft.options, Options.class, "graphicsMode", mode);
            Allocated.set(game.minecraft, Minecraft.class, "gameRenderer", Allocated.of(GameRenderer.class));
            var buffers = Allocated.of(RenderBuffers.class);
            var source = MultiBufferSource.immediate(bytes);
            Allocated.set(buffers, RenderBuffers.class, "bufferSource", source);
            Allocated.set(game.minecraft, Minecraft.class, "renderBuffers", buffers);
            stage(RenderLevelStageEvent.Stage.AFTER_SKY);
            try {
                return LatePasses.defers(source);
            } finally {
                stage(RenderLevelStageEvent.Stage.AFTER_WEATHER);
            }
        }
    }

    @Test
    void onlyFabulousGraphicsDrawItAtOnce() throws Exception {
        assertTrue(kept(GraphicsStatus.FANCY));
        assertTrue(kept(GraphicsStatus.FAST));
        assertFalse(kept(GraphicsStatus.FABULOUS));
        assertTrue(kept(GraphicsStatus.FANCY), "and back");
    }
}
