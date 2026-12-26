package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenVillage;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_12_2.net.minecraftforge.event.terraingen.InitMapGenEvent;

/** A mod's villages in the place of the game's, given to the world generator the way Forge offered. */
public class OwnVillages1122 extends MapGenVillage {
    @Override
    public boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        return chunkX == 3 && chunkZ == 4;
    }

    /** The game's villages, closer together (Vampirism for 1.12.2 writes these fields, Biomes O' Plenty for 1.7.10 in a subclass). */
    public static class Closer {
        @SubscribeEvent
        public void onInitMapGen(InitMapGenEvent event) {
            if (event.getType() != InitMapGenEvent.EventType.VILLAGE) return;
            legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.setPrivateValue(MapGenVillage.class, (MapGenVillage) event.getNewGen(), 18, "distance", "field_82665_g");
            legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.ReflectionHelper.setPrivateValue(MapGenVillage.class, (MapGenVillage) event.getNewGen(), 6, "minTownSeparation", "field_82666_h");
        }
    }

    public static class Subclass {
        public static class Villages extends MapGenVillage {}

        @SubscribeEvent
        public void onInitMapGen(InitMapGenEvent event) {
            if (event.getType() == InitMapGenEvent.EventType.VILLAGE) event.setNewGen(new Villages());
        }
    }

    public static class Handler {
        @SubscribeEvent
        public void onInitMapGen(InitMapGenEvent event) {
            if (event.getType() == InitMapGenEvent.EventType.VILLAGE) event.setNewGen(new OwnVillages1122());
            if (event.getType() == InitMapGenEvent.EventType.MINESHAFT) throw new IllegalStateException("a broken handler");
        }
    }
}
