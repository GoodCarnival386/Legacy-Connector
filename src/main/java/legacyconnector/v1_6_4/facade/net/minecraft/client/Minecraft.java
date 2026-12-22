package legacyconnector.v1_6_4.facade.net.minecraft.client;

import java.io.File;

/** Facade of the 1.7.10 shim's {@code Minecraft} for 1.4.7 and 1.5.2 mods. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class Minecraft {
    private Minecraft() {}

    /**
     * {@code Minecraft.getAppDir(name)}: the per-user application folder {@code .name} (1.4.7 and 1.5.2 kept saves and configs of
     * {@code minecraft} there). The game directory is the folder of {@code minecraft}; any other name is a sibling folder of it, created on demand.
     */
    public static File getAppDir(String name) {
        File game = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft().mcDataDir;
        if (name == null || name.equals("minecraft") || name.equals(".minecraft")) return game;
        File dir = new File(game.getAbsoluteFile().getParentFile(), name.startsWith(".") ? name : "." + name);
        if (!dir.exists() && !dir.mkdirs() && !dir.exists()) throw new RuntimeException("The working directory could not be created: " + dir);
        return dir;
    }

    /**
     * 1.5.2 {@code installResource(path, file)} (a file of the resources folder or a mod's sound): "sound/...", "newsound/...", "streaming/..." and "music/..." files
     * register as sounds of that name; other kinds (the original's "title" images) are ignored.
     */
    public static void installResource(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, String path, File file) {
        if (path == null) return;
        int slash = path.indexOf('/');
        if (slash < 0) return;
        String kind = path.substring(0, slash);
        String name = path.substring(slash + 1);
        if (kind.equalsIgnoreCase("sound") || kind.equalsIgnoreCase("newsound") || kind.equalsIgnoreCase("streaming") || kind.equalsIgnoreCase("music")) {
            legacyconnector.v1_6_4.net.minecraft.client.audio.SoundPool.SOUNDS.addSound(name, file);
        }
    }

    /** 1.4.7 {@code isDebugInfoEnabled()}: whether the F3 overlay is on. */
    public static boolean isDebugInfoEnabled(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self) {
        var settings = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$gameSettings(self);
        return settings != null && legacyconnector.v1_7_10.net.minecraft.client.settings.GameSettings.mcc$get$showDebugInfo(settings);
    }

    /** 1.6.4 {@code Minecraft.pointedEntityLiving}: the crosshair's entity when it is a living one (the shim keeps one pointed entity), else null. */
    public static legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase mcc$get$pointedEntityLiving(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self) {
        legacyconnector.v1_7_10.net.minecraft.entity.Entity pointed = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$pointedEntity(self);
        return pointed instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase living ? living : null;
    }

    /** Write of {@code Minecraft.pointedEntityLiving}: the crosshair target is picked by the game every frame (a mod only mirrored it), so a write changes nothing. */
    public static void mcc$set$pointedEntityLiving(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase value) {
    }

    /**
     * 1.0 to 1.2.5 {@code Minecraft.setWorld(world, message, player)} (the loader names it {@code mcc125$<Feather name>}): single player had no server, so a
     * mod's portal put the player into another dimension by making its world and handing it over here. The integrated server owns the dimensions now and moves
     * the player to the one the world's provider names; the client follows. Null leaves the world. Asking for the dimension the player is in changes nothing.
     */
    public static void mcc125$setWorld(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, legacyconnector.v1_7_10.net.minecraft.world.World world,
            String message, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        if (world == null) {
            self.loadWorld(null);
            return;
        }
        var game = net.minecraft.client.Minecraft.getInstance();
        var local = game.player;
        var provider = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$get$provider(world);
        if (local == null || provider == null) return;
        var server = game.getSingleplayerServer();
        int dimension = provider.dimensionId;
        if (server == null) {
            warnOnce("A mod asked for dimension " + dimension + " on the client of a remote server, which alone can move the player: ignored");
            return;
        }
        java.util.UUID id = local.getUUID();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayer(id);
            if (sp == null || !sp.isAlive()) return;
            var target = org.kylepitcock.legacyconnector.v1_7_10.bridge.DimensionBridge.level(server, dimension);
            if (target == null) {
                warnOnce("A mod sent the player to dimension " + dimension + ", which is registered nowhere: the player stays");
                return;
            }
            if (target == sp.serverLevel()) return;
            org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge.travelToDimension(org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge.wrap(sp), dimension);
        });
    }

    /**
     * 1.0 to 1.2.5 {@code Minecraft.respawnPlayer(remote, dimension, conqueredEnd)}: gives a dead player their new body. The server decides where (bed, respawn
     * anchor or world spawn), so the dimension is not honoured; a living player is left alone, as the server answers no respawn request of one.
     */
    public static void mcc125$respawnPlayer(legacyconnector.v1_7_10.net.minecraft.client.Minecraft self, boolean remote, int dimension, boolean conqueredEnd) {
        var local = net.minecraft.client.Minecraft.getInstance().player;
        if (local != null) local.respawn();
    }

    private static final java.util.Set<String> WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** A portal block asks every tick the player stands in it. */
    private static void warnOnce(String text) {
        if (WARNED.add(text)) org.slf4j.LoggerFactory.getLogger("LegacyConnector/Client").warn(text);
    }
}
