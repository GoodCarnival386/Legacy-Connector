package org.kylebeep.legacyconnector.v1_12_2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.loading.FMLPaths;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.RunningGame;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;

/** A player at (3, 2, 5) from a camera at the origin, with its 1.12.2 view, for the tests of the render events around it. */
final class DrawnPlayer1122 implements AutoCloseable {
    static final double X = 3, Y = 2, Z = 5;

    final RemotePlayer player;
    private final RunningGame game;

    DrawnPlayer1122() throws Exception {
        if (FMLPaths.GAMEDIR.get() == null) {
            var game = FMLPaths.class.getDeclaredMethod("loadAbsolutePaths", java.nio.file.Path.class);
            game.setAccessible(true);
            game.invoke(null, java.nio.file.Files.createTempDirectory("events1122"));
        }
        this.game = new RunningGame();
        var camera = Allocated.of(Camera.class);
        Allocated.set(camera, Camera.class, "position", Vec3.ZERO);
        var renderer = Allocated.of(GameRenderer.class);
        Allocated.set(renderer, GameRenderer.class, "mainCamera", camera);
        Allocated.set(game.minecraft, net.minecraft.client.Minecraft.class, "gameRenderer", renderer);
        player = Allocated.of(RemotePlayer.class);
        Allocated.set(player, Entity.class, "position", new Vec3(X, Y, Z));
        // its skin, which names the player renderer
        var info = Allocated.of(PlayerInfo.class);
        Supplier<PlayerSkin> skin = () -> new PlayerSkin(null, null, null, null, PlayerSkin.Model.WIDE, true);
        Allocated.set(info, PlayerInfo.class, "skinLookup", skin);
        Allocated.set(player, AbstractClientPlayer.class, "playerInfo", info);
        var view = Allocated.of(EntityPlayerMP.class);
        Allocated.set(view, legacyconnector.v1_12_2.net.minecraft.entity.Entity.class, "mcc$entity", player);
        var remember = EntityBridge1122.class.getDeclaredMethod("remember", Entity.class, legacyconnector.v1_12_2.net.minecraft.entity.Entity.class);
        remember.setAccessible(true);
        remember.invoke(null, player, view);
    }

    /** The entity's pose stack as the dispatcher hands it on: one entry above the frame's, moved by {@code y} up from the entity. */
    static PoseStack dispatched(double y) {
        var pose = new PoseStack();
        pose.pushPose();
        pose.translate(X, Y + y, Z);
        return pose;
    }

    /** Runs one of the layer's listeners. */
    static void hear(String listener, net.neoforged.bus.api.Event event) throws Exception {
        for (var m : ClientEvents1122.class.getDeclaredMethods()) {
            if (!m.getName().equals(listener)) continue;
            m.setAccessible(true);
            m.invoke(null, event);
            return;
        }
        throw new AssertionError("no listener " + listener);
    }

    @Override
    public void close() throws ReflectiveOperationException {
        game.close();
    }
}
