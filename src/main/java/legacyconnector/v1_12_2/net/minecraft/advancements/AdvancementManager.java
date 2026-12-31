package legacyconnector.v1_12_2.net.minecraft.advancements;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_12_2.advancement.ServerAdvancements1122;

/**
 * The server's advancements. As in 1.12.2 one static list is behind every manager; it is the running server's own tree ({@link ServerAdvancements1122}).
 */
public class AdvancementManager {
    public static final AdvancementManager INSTANCE = new AdvancementManager();
    /** 1.12's Gson of advancement files: builders, text components and their styles, enums by lower-case name. */
    public static final com.google.gson.Gson GSON = new com.google.gson.GsonBuilder()
            .registerTypeHierarchyAdapter(Advancement.Builder.class, (com.google.gson.JsonDeserializer<Advancement.Builder>) (json, type, context) ->
                    Advancement.Builder.deserialize(legacyconnector.v1_12_2.net.minecraft.util.JsonUtils.getJsonObject(json, "advancement"), context))
            .registerTypeHierarchyAdapter(legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent.class,
                    new legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent.Serializer())
            .registerTypeHierarchyAdapter(legacyconnector.v1_12_2.net.minecraft.util.text.Style.class,
                    new legacyconnector.v1_12_2.net.minecraft.util.text.Style.Serializer())
            .registerTypeAdapterFactory(new legacyconnector.v1_12_2.net.minecraft.util.EnumTypeAdapterFactory())
            .create();

    /**
     * What mods reach by reflection to change the advancements while a world runs (Animania adds its own in WorldEvent.Load: it empties the list, reads
     * the built-in ones and its jars', and loads them all again).
     */
    private static final AdvancementList ADVANCEMENT_LIST = AdvancementList.mcc$ofServer();
    private boolean hasErrored;

    /** The manager the worlds start with: its advancements were loaded by the game. */
    public AdvancementManager() {
    }

    /** 1.12's constructor (the world's advancements folder; the game reads the data packs instead). It loads, so a mod's own manager is asked to. */
    public AdvancementManager(java.io.File advancementsFolder) {
        reload();
    }

    /** {@code loadCustomAdvancements}: what the world's data packs add, the ones that are neither the game's nor a mod's. */
    private Map<ResourceLocation, Advancement.Builder> loadCustomAdvancements() {
        Map<ResourceLocation, Advancement.Builder> out = new HashMap<>();
        ServerAdvancements1122.read(out, namespace -> !namespace.equals("minecraft") && !ServerAdvancements1122.ofMod(namespace));
        return out;
    }

    /** {@code loadBuiltInAdvancements}: the game's own, without those in the map already. */
    private void loadBuiltInAdvancements(Map<ResourceLocation, Advancement.Builder> into) {
        ServerAdvancements1122.read(into, "minecraft"::equals);
    }

    public Advancement getAdvancement(ResourceLocation id) {
        return ADVANCEMENT_LIST.getAdvancement(id);
    }

    public Iterable<Advancement> getAdvancements() {
        return ADVANCEMENT_LIST.getAdvancements();
    }

    /** Empties the list and fills it again with what the data packs gave: the world's, the game's, the mods'. */
    public void reload() {
        this.hasErrored = false;
        ADVANCEMENT_LIST.clear();
        Map<ResourceLocation, Advancement.Builder> all = loadCustomAdvancements();
        loadBuiltInAdvancements(all);
        this.hasErrored |= legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.loadAdvancements(all);
        ADVANCEMENT_LIST.loadAdvancements(all);
        ServerAdvancements1122.layout();
    }

    public boolean hasErrored() {
        return this.hasErrored;
    }

    public boolean isLoaded() {
        return net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer() != null;
    }
}
