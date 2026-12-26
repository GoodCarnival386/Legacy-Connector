package legacyconnector.v1_7_10.com.gtnewhorizon.gtnhmixins;

/**
 * GTNH Mixins' {@code IEarlyMixinLoader} (a coremod plugin that names mixin configs). The library itself is an engine mod the layer never loads;
 * its API is kept here so the mods that implement it link and load. Of those mixins the layer applies accessors and the interfaces they add to the game's classes; it
 * asks for them all the same before the mods load, because mods read their config in {@code getMixins}.
 */
public interface IEarlyMixinLoader {
    String getMixinConfig();

    java.util.List<String> getMixins(java.util.Set<String> loadedCoreMods);
}
