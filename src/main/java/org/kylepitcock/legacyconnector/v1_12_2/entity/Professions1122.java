package org.kylepitcock.legacyconnector.v1_12_2.entity;

import com.google.common.collect.ImmutableSet;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.npc.VillagerProfession;
import org.kylepitcock.legacyconnector.core.entity.LegacyProfessions;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;
import org.kylepitcock.legacyconnector.core.registry.LegacyRegistrar;
import org.slf4j.LoggerFactory;

/**
 * The villager professions 1.8.9 to 1.12.2 mods register become modern ones under the same id, with the mod's villager and zombie skins (see
 * {@link LegacyProfessions}). A 1.12 villager also had one of the profession's careers; a modern profession has one list of trades, so the trades of
 * all its careers are offered ({@link VillagerTrades1122}) and it is named after the first.
 */
public final class Professions1122 {
    private static final Map<VillagerRegistry.VillagerProfession, VillagerProfession> MODERN = new IdentityHashMap<>();
    private static final Map<VillagerProfession, VillagerRegistry.VillagerProfession> LEGACY = new IdentityHashMap<>();

    private Professions1122() {}

    /** A mod registered a profession (the registry's callback; not called for the vanilla ones). */
    public static synchronized void registered(VillagerRegistry.VillagerProfession legacy) {
        var name = legacy.getRegistryName();
        if (name == null || MODERN.containsKey(legacy)) return;
        ResourceLocation key = name.mcc$modern();
        try {
            // legacy professions name no workplace
            var profession = new VillagerProfession(key.getPath(), holder -> false, holder -> false, ImmutableSet.of(), ImmutableSet.of(), null);
            VillagerProfession modern = LegacyRegistrar.register(BuiltInRegistries.VILLAGER_PROFESSION, key, profession);
            if (modern != profession) return; // the id is another mod's
            if (MODERN.isEmpty()) GeneratedPack.addContributor(Professions1122::names);
            MODERN.put(legacy, modern);
            LEGACY.put(modern, legacy);
            LegacyProfessions.add(modern, key, () -> texture(legacy.getSkin()), () -> texture(legacy.getZombieSkin()));
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/Villagers").warn("Could not register villager profession {}: {}", key, e.toString());
        }
    }

    private static ResourceLocation texture(legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation location) {
        return location == null || location.getPath().isEmpty() ? null : location.mcc$modern();
    }

    /** The modern profession of a mod's, or null. */
    public static synchronized VillagerProfession modern(VillagerRegistry.VillagerProfession legacy) {
        return MODERN.get(legacy);
    }

    /** The mod's profession behind a modern one, or null. */
    public static synchronized VillagerRegistry.VillagerProfession legacy(VillagerProfession modern) {
        return LEGACY.get(modern);
    }

    /** The names (1.12: {@code entity.Villager.<career>} in the mod's lang files), read late: careers are added after the registration. */
    private static synchronized void names(PackType type, Map<String, Supplier<byte[]>> out) {
        if (type != PackType.CLIENT_RESOURCES || MODERN.isEmpty()) return;
        Map<String, JsonObject> byLanguage = new TreeMap<>();
        LEGACY.values().forEach(legacy -> {
            ResourceLocation key = legacy.getRegistryName().mcc$modern();
            String career = legacy.mcc$careers().isEmpty() ? key.getPath() : legacy.mcc$careers().get(0).getName();
            String modern = "entity.minecraft.villager." + key.getNamespace() + "." + key.getPath();
            byLanguage.computeIfAbsent("en_us.json", l -> new JsonObject()).addProperty(modern, readable(career));
            translations(key.getNamespace(), "entity.Villager." + career)
                    .forEach((file, name) -> byLanguage.computeIfAbsent(file, l -> new JsonObject()).addProperty(modern, name));
        });
        byLanguage.forEach((file, json) -> {
            byte[] bytes = json.toString().getBytes(StandardCharsets.UTF_8);
            out.put("assets/legacyconnector_villagers/lang/" + file, () -> bytes);
        });
    }

    /** What the mod's own (converted) lang files say for the key, by file name. */
    private static Map<String, String> translations(String mod, String key) {
        Map<String, String> found = new TreeMap<>();
        var info = net.neoforged.fml.ModList.get() == null ? null : net.neoforged.fml.ModList.get().getModFileById(mod);
        var folder = info == null ? null : info.getFile().findResource("assets", mod, "lang");
        if (folder == null || !Files.isDirectory(folder)) return found;
        try (var files = Files.newDirectoryStream(folder, "*.json")) {
            for (var file : files) {
                try (var in = Files.newInputStream(file)) {
                    net.minecraft.locale.Language.loadFromJson(in, (k, v) -> {
                        if (k.equals(key)) found.put(file.getFileName().toString(), v);
                    });
                } catch (IOException | RuntimeException e) {
                    // a broken lang file names nothing
                }
            }
        } catch (IOException | RuntimeException e) {
            // no lang files to read
        }
        return found;
    }

    /** A career's id as words ("mymod.jam_seller" is "Jam Seller"). */
    static String readable(String career) {
        var out = new StringBuilder();
        String last = career.substring(Math.max(career.lastIndexOf('.'), career.lastIndexOf(':')) + 1);
        for (String word : last.replaceAll("([a-z])([A-Z])", "$1 $2").split("[_ -]+")) {
            if (word.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return out.length() == 0 ? "Villager" : out.toString();
    }
}
