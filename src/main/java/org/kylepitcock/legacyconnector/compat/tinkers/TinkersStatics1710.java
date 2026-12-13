package org.kylepitcock.legacyconnector.compat.tinkers;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.LibraryStatics1710;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Compat label, keyed by mod id {@code tconstruct} (1.7.10) and the native successors ({@code modernfoundry}, {@code tconstruct}): next to
 * a native Tinkers' Construct the 1.7.10 one is a class library that never runs ({@code TinkersReplaced1710}), so its content holders
 * ({@code TinkerSmeltery.moltenIronFluid}, {@code TinkerTools.toolRod}, ...) stay null and add-ons that read them fail. This table names the
 * native object each holder becomes ({@link LibraryStatics1710} fills them before the add-ons' preInit), and registers the smeltery's
 * named fluid types ({@code FluidType.getFluidType("Iron")}) for the filled fluids.
 *
 * <p>Only holders with one clear native counterpart are listed: the molten fluids, the smeltery's controller and fuel tank, the crafting
 * stations and the plain tool parts. A 1.7.10 part or pattern item with material subtypes becomes the one native item of that part without
 * a material; multi-block items whose subtypes are different blocks ({@code searedBlock}: table, faucet, basin) and the tool items
 * ({@code ToolCore} fields) stay null.
 */
public final class TinkersStatics1710 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/FoundryTinkers");

    private TinkersStatics1710() {}

    /** 1.7.10 fluid holders whose fluid name is not {@code <metal>.molten} from {@code molten<Metal>Fluid}, to the 1.7.10 fluid name. */
    private static final Map<String, String> FLUID_NAMES = Map.ofEntries(
            Map.entry("pigIronFluid", "pigiron.molten"),
            Map.entry("glueFluid", "glue"),
            Map.entry("bloodFluid", "blood"),
            Map.entry("blueSlimeFluid", "slime.blue"),
            Map.entry("moltenAlubrassFluid", "aluminumbrass.molten"),
            Map.entry("moltenStoneFluid", "stone.seared"),
            Map.entry("moltenEmeraldFluid", "emerald.liquid"),
            Map.entry("moltenShinyFluid", "platinum.molten"),
            Map.entry("moltenEnderFluid", "ender"));

    private static final String[][] BLOCKS = {
            {"tconstruct.smeltery.TinkerSmeltery", "smeltery", "smeltery_controller"},
            {"tconstruct.smeltery.TinkerSmeltery", "lavaTank", "seared_fuel_tank"},
            {"tconstruct.smeltery.TinkerSmeltery", "clearGlass", "clear_glass"},
            {"tconstruct.smeltery.TinkerSmeltery", "glassPane", "clear_glass_pane"},
            {"tconstruct.tools.TinkerTools", "toolForge", "tinkers_anvil"},
            {"tconstruct.tools.TinkerTools", "craftingStationWood", "crafting_station"},
    };

    private static final String[][] ITEMS = {
            {"tconstruct.tools.TinkerTools", "blankPattern", "pattern"},
            {"tconstruct.tools.TinkerTools", "toolRod", "tool_handle"},
            {"tconstruct.tools.TinkerTools", "toughRod", "tough_handle"},
            {"tconstruct.tools.TinkerTools", "binding", "tool_binding"},
            {"tconstruct.tools.TinkerTools", "pickaxeHead", "pick_head"},
            {"tconstruct.tools.TinkerTools", "hatchetHead", "small_axe_head"},
            {"tconstruct.tools.TinkerTools", "swordBlade", "small_blade"},
            {"tconstruct.tools.TinkerTools", "broadAxeHead", "broad_axe_head"},
            {"tconstruct.tools.TinkerTools", "largePlate", "large_plate"},
    };

    /**
     * The smeltery's {@code FluidType} entries (name, fluid holder, base temperature, tool part material, render block), as
     * {@code TinkerSmeltery.preInit} registers them. Add-ons look them up by name ({@code FluidType.getFluidType("Iron").fluid}); an entry
     * is registered only when its fluid holder holds a native fluid.
     */
    private static final Object[][] FLUID_TYPES = {
            {"Iron", "moltenIronFluid", 600, true, "minecraft:iron_block"},
            {"Gold", "moltenGoldFluid", 400, false, "minecraft:gold_block"},
            {"Tin", "moltenTinFluid", 400, false, null},
            {"Copper", "moltenCopperFluid", 550, true, "minecraft:copper_block"},
            {"Aluminum", "moltenAluminumFluid", 350, false, null},
            {"NaturalAluminum", "moltenAluminumFluid", 350, false, null},
            {"Cobalt", "moltenCobaltFluid", 650, true, null},
            {"Ardite", "moltenArditeFluid", 650, true, null},
            {"AluminumBrass", "moltenAlubrassFluid", 350, false, null},
            {"Alumite", "moltenAlumiteFluid", 800, true, null},
            {"Manyullyn", "moltenManyullynFluid", 750, true, null},
            {"Bronze", "moltenBronzeFluid", 500, true, null},
            {"Steel", "moltenSteelFluid", 700, true, null},
            {"Obsidian", "moltenObsidianFluid", 750, true, "minecraft:obsidian"},
            {"Ender", "moltenEnderFluid", 500, false, null},
            {"Glass", "moltenGlassFluid", 625, false, "minecraft:sand"},
            {"Stone", "moltenStoneFluid", 800, true, "minecraft:stone"},
            {"Emerald", "moltenEmeraldFluid", 575, false, "minecraft:emerald_block"},
            {"Quartz", "moltenQuartzFluid", 575, false, "minecraft:quartz_block"},
            {"PigIron", "pigIronFluid", 610, true, null},
            {"Glue", "glueFluid", 125, false, null},
    };

    /** Fills the holders of the 1.7.10 library when a native Tinkers' Construct replaces it. */
    public static void fill() {
        String ns = NativeTinkers.id();
        if (ns == null) return;
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try {
            Class.forName("tconstruct.library.TConstructRegistry", false, loader);
        } catch (ClassNotFoundException | LinkageError absent) {
            return; // no 1.7.10 Tinkers' Construct library in the pack
        }
        FoundryData1710.NS = ns;
        Map<String, Map<String, ResourceLocation>> table = new LinkedHashMap<>();
        fluids(loader, table);
        for (String[][] rows : new String[][][] {BLOCKS, ITEMS}) {
            for (String[] row : rows) table.computeIfAbsent(row[0], k -> new LinkedHashMap<>()).put(row[1], ResourceLocation.fromNamespaceAndPath(ns, row[2]));
        }
        LibraryStatics1710.Result r = LibraryStatics1710.fill(loader, table);
        int own = ownFluids(loader);
        int types = fluidTypes(loader);
        LOG.info("Tinkers' Construct 1.7.10 content holders for add-ons: {} hold {} content, {} were already set, {} have no counterpart there, "
                + "{} hold the library's own molten fluid; {} smeltery fluid types registered", r.filled(), NativeTinkers.displayName(ns), r.kept(),
                r.missing(), own, types);
    }

    /**
     * Fluid holders the native mod has no fluid for ({@code moltenTinFluid}, {@code moltenArditeFluid}, ...) get the fluid of their 1.7.10
     * name as the original registered it in its preInit: an already registered one (another legacy mod's, or a modern mod's fluid of that
     * name), else a new legacy fluid, which becomes a modern fluid like every legacy mod's own. Returns how many were set.
     */
    private static int ownFluids(ClassLoader loader) {
        int count = 0;
        for (String owner : new String[] {"tconstruct.smeltery.TinkerSmeltery", "tconstruct.world.TinkerWorld"}) {
            Class<?> cls;
            try {
                cls = Class.forName(owner, true, loader);
            } catch (ClassNotFoundException | LinkageError e) {
                continue;
            }
            for (var f : cls.getFields()) {
                String legacyName = legacyFluidName(f.getName());
                if (legacyName == null || !java.lang.reflect.Modifier.isStatic(f.getModifiers())
                        || !f.getType().isAssignableFrom(legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid.class)) continue;
                try {
                    if (f.get(null) != null) continue;
                    var fluid = legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry.getFluid(legacyName);
                    if (fluid == null) {
                        // the original's molten metal: hot, bright, thick
                        fluid = new legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid(legacyName).setLuminosity(12).setDensity(3000)
                                .setViscosity(6000).setTemperature(1300);
                        legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry.registerFluid(fluid);
                    }
                    org.kylepitcock.legacyconnector.core.StaticFields.set(f, fluid);
                    count++;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    LOG.debug("Could not set {}.{}: {}", owner, f.getName(), e.toString());
                }
            }
        }
        return count;
    }

    /** The 1.7.10 fluid name of a fluid holder ({@code moltenTinFluid}: {@code tin.molten}), or null when the field is no fluid holder. */
    static String legacyFluidName(String field) {
        String legacyName = FLUID_NAMES.get(field);
        if (legacyName == null && field.startsWith("molten") && field.endsWith("Fluid") && field.length() > 11) {
            legacyName = field.substring(6, field.length() - 5).toLowerCase(java.util.Locale.ROOT) + ".molten";
        }
        return legacyName;
    }

    /** Registers the {@link #FLUID_TYPES} whose holder now holds a fluid; returns how many. */
    private static int fluidTypes(ClassLoader loader) {
        try {
            Class<?> smeltery = Class.forName("tconstruct.smeltery.TinkerSmeltery", true, loader);
            Class<?> type = Class.forName("tconstruct.library.crafting.FluidType", true, loader);
            java.lang.reflect.Method get = type.getMethod("getFluidType", String.class);
            java.lang.reflect.Method register = null;
            for (var m : type.getMethods()) {
                if (m.getName().equals("registerFluidType") && m.getParameterCount() == 6) register = m;
            }
            if (register == null) return 0;
            int count = 0;
            for (Object[] row : FLUID_TYPES) {
                Object fluid;
                try {
                    fluid = smeltery.getField((String) row[1]).get(null);
                } catch (NoSuchFieldException absent) {
                    continue; // this library version has no such holder (1.8.8 lacks moltenQuartzFluid): the other types still register
                }
                if (fluid == null || get.invoke(null, row[0]) != null) continue;
                String blockId = row[4] != null ? (String) row[4] : "minecraft:iron_block";
                var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(blockId));
                Object legacyBlock = org.kylepitcock.legacyconnector.v1_7_10.bridge.BlockBridge.legacyBlock(block.defaultBlockState());
                register.invoke(null, row[0], legacyBlock, 0, row[2], fluid, row[3]);
                count++;
            }
            return count;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LOG.warn("Could not register the Tinkers' Construct 1.7.10 smeltery fluid types: {}", e.toString());
            return 0;
        }
    }

    /** {@code molten<Metal>Fluid} and the named fluid holders, to the native fluid of the same 1.7.10 fluid name. */
    private static void fluids(ClassLoader loader, Map<String, Map<String, ResourceLocation>> table) {
        for (String owner : new String[] {"tconstruct.smeltery.TinkerSmeltery", "tconstruct.world.TinkerWorld"}) {
            Class<?> cls;
            try {
                cls = Class.forName(owner, false, loader);
            } catch (ClassNotFoundException | LinkageError e) {
                continue;
            }
            for (var f : cls.getFields()) {
                String name = f.getName();
                String legacyName = legacyFluidName(name);
                if (legacyName == null) continue;
                String id = FoundryData1710.nativeFluid(legacyName, s -> BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse(s)));
                if (id != null) table.computeIfAbsent(owner, k -> new LinkedHashMap<>()).put(name, ResourceLocation.parse(id));
            }
        }
    }
}
