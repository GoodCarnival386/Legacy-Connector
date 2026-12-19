package org.kylepitcock.legacyconnector.compat.kubejs;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import org.kylepitcock.legacyconnector.core.scripts.ScriptRecipeJson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** {@link ZenHost} on the running game: the layer's item lookups (as the data path), ore tags, the legacy ore dictionaries and mods. */
final class GameZenHost implements ZenHost {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ZenScript");

    @Override
    public String modernItemId(String version, String name, int meta) {
        return ScriptRecipeJson.game(version).modernId(name, meta);
    }

    @Override
    public String oreTag(String ore) {
        try {
            return ScriptRecipeJson.game("1.7.10").tag(ore).toString();
        } catch (RuntimeException e) {
            // an ore name no tag path can hold as it is (1.7.10 names such as "mod:machineFrame")
            return "legacyconnector:oredict/" + ore.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT)
                    .replaceAll("[^a-z0-9/._-]", "_");
        }
    }

    @Override
    public List<ItemRef> oreItems(String version, String ore) {
        Set<String> ids = new LinkedHashSet<>();
        try {
            if (version.startsWith("1.7")) {
                for (var stack : legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary.getOres(ore)) {
                    ItemStack modern = stack.mcc$modern();
                    if (!modern.isEmpty()) ids.add(BuiltInRegistries.ITEM.getKey(modern.getItem()).toString());
                }
            } else if (version.startsWith("1.12")) {
                for (var stack : legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary.getOres(ore)) {
                    ItemStack modern = org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(stack);
                    if (!modern.isEmpty()) ids.add(BuiltInRegistries.ITEM.getKey(modern.getItem()).toString());
                }
            }
        } catch (RuntimeException | LinkageError e) {
            // no legacy ore dictionary of that version: the tag below
        }
        try {
            var tag = BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(oreTag(ore))));
            tag.ifPresent(set -> set.forEach(h -> ids.add(BuiltInRegistries.ITEM.getKey(h.value()).toString())));
        } catch (RuntimeException e) {
            // tags not bound yet
        }
        List<ItemRef> out = new ArrayList<>();
        for (String id : ids) out.add(new ItemRef(id, 0));
        return out;
    }

    @Override
    public Object itemProperty(String version, String name, int meta, String property) {
        String id = modernItemId(version, name, meta);
        if (id == null) return null;
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item == Items.AIR) return null;
        ItemStack stack = new ItemStack(item);
        return switch (property) {
            case "displayName" -> stack.getHoverName().getString();
            case "name" -> item.getDescriptionId();
            case "maxStackSize" -> stack.getMaxStackSize();
            case "maxDamage" -> stack.getMaxDamage();
            case "damageable" -> stack.isDamageableItem();
            case "ores" -> {
                List<String> ores = new ArrayList<>();
                item.builtInRegistryHolder().tags().forEach(t -> ores.add(t.location().toString()));
                yield ores;
            }
            default -> null;
        };
    }

    @Override
    public List<ItemRef> itemsByRegex(String regex) {
        List<ItemRef> out = new ArrayList<>();
        Pattern p;
        try {
            p = Pattern.compile(regex);
        } catch (PatternSyntaxException e) {
            return out;
        }
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (p.matcher(id.toString()).matches()) out.add(new ItemRef(id.toString(), 0));
        }
        return out;
    }

    @Override
    public boolean modLoaded(String id) {
        if (id == null || id.isEmpty()) return false;
        try {
            if (org.kylepitcock.legacyconnector.core.LegacyMods.byLegacyId(id) != null) return true;
        } catch (RuntimeException | LinkageError ignored) {
            // no legacy mods
        }
        ModList list = ModList.get();
        return list != null && (list.isLoaded(id) || list.isLoaded(id.toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<String> loadedMods() {
        Set<String> out = new LinkedHashSet<>();
        try {
            for (var m : org.kylepitcock.legacyconnector.core.LegacyMods.all()) {
                if (m.container != null) out.add(m.container.getModId());
            }
        } catch (RuntimeException | LinkageError ignored) {
            // no legacy mods
        }
        ModList list = ModList.get();
        if (list != null) list.getMods().forEach(m -> out.add(m.getModId()));
        return new ArrayList<>(out);
    }

    @Override
    public boolean liquidExists(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name.indexOf(':') < 0 ? "minecraft:" + name.toLowerCase(Locale.ROOT) : name);
        if (id != null && BuiltInRegistries.FLUID.containsKey(id)) return true;
        try {
            return legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry.getFluid(name) != null;
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    @Override
    public void log(String level, String message) {
        switch (level) {
            case "error" -> LOG.error(message);
            case "warn" -> LOG.warn(message);
            default -> LOG.info(message);
        }
    }
}
