package legacyconnector.v1_6_4.facade.net.minecraft.world;

import legacyconnector.v1_7_10.net.minecraftforge.client.IRenderHandler;

/** Facade of the 1.7.10 shim's {@code WorldProvider}: Forge 4 (Minecraft 1.3) called a dimension's sky renderer its sky provider. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class WorldProvider {
    private WorldProvider() {}

    public static IRenderHandler getSkyProvider(legacyconnector.v1_7_10.net.minecraft.world.WorldProvider self) {
        return self.getSkyRenderer();
    }

    public static void setSkyProvider(legacyconnector.v1_7_10.net.minecraft.world.WorldProvider self, IRenderHandler sky) {
        self.setSkyRenderer(sky);
    }
}
