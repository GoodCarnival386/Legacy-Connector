package legacyconnector.v1_12_2.net.minecraft.world;

/** 1.12.2 demo world: the settings of the demo's fixed world (mods' main menus start it with these). */
public class WorldServerDemo extends WorldServer {
    private static final long DEMO_WORLD_SEED = "North Carolina".hashCode();
    public static final WorldSettings DEMO_WORLD_SETTINGS = new WorldSettings(DEMO_WORLD_SEED, GameType.SURVIVAL, true, false, WorldType.DEFAULT)
            .enableBonusChest();

    public WorldServerDemo(net.minecraft.world.level.LevelAccessor access) {
        super(access);
    }

    /** One a mod makes itself ({@code WorldServer}'s constructor of the same arguments), with the demo's settings. */
    public WorldServerDemo(legacyconnector.v1_12_2.net.minecraft.server.MinecraftServer server, legacyconnector.v1_12_2.net.minecraft.world.storage.ISaveHandler saveHandler,
            legacyconnector.v1_12_2.net.minecraft.world.storage.WorldInfo info, int dimensionId, legacyconnector.v1_12_2.net.minecraft.profiler.Profiler profiler) {
        super(server, saveHandler, info, dimensionId, profiler);
        info.populateFromWorldSettings(DEMO_WORLD_SETTINGS);
    }
}
