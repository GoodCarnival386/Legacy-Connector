package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipFile;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.GameRegistry;
import org.kylepitcock.legacyconnector.core.ModernNames;
import org.kylepitcock.legacyconnector.core.StaticFields;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Object holders of 1.12.2 API libraries ({@code mods/1.12.2/api/}, loader {@code LegacyApiLibraries1122}): the original mod does not run
 * (a native mod of the same id replaces it), so nothing registers the blocks and items its {@code @GameRegistry.ObjectHolder} classes name,
 * and add-ons read null ({@code TFBlocks.castle_brick}). They hold the native mod's content instead: each holder name is looked up as the
 * native id ({@link ModernNames#modernIdOf}: a table's {@code id} rows for names the native version changed, else the same name), wrapped
 * by the 1.12.2 registries like any native block or item. A holder whose field type is the original mod's own class (a portal block typed
 * {@code BlockTFPortal}) stays null: the native block is no such object. Runs with every object holder pass ({@code Platform1122}).
 */
public final class ApiLibraryHolders1122 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/ApiLibraries");
    private static final String[] PREFIXES = {"legacyconnector_relocated.sbs_1_12_2.", ""};

    private record Holder(Field field, String namespace, String path) {}

    private static volatile List<Holder> holders;
    private static boolean reported;

    private ApiLibraryHolders1122() {}

    /** Fills the API libraries' holders that are still empty. */
    public static synchronized void inject() {
        List<Holder> all = holders;
        if (all == null) holders = all = scan();
        if (all.isEmpty()) return;
        int filled = 0, missing = 0;
        List<String> absent = new ArrayList<>();
        for (Holder h : all) {
            try {
                h.field().setAccessible(true);
                if (h.field().get(null) != null) {
                    filled++;
                    continue;
                }
                var modern = ModernNames.modernIdOf(h.namespace(), h.path());
                if (modern == null) modern = net.minecraft.resources.ResourceLocation.tryBuild(h.namespace(), h.path());
                if (modern == null) continue;
                Registries1122.bridgeModernItems(modern.getNamespace());
                var key = new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation(modern.getNamespace(), modern.getPath());
                Class<?> type = h.field().getType();
                Object value = null;
                if (legacyconnector.v1_12_2.net.minecraft.block.Block.class.isAssignableFrom(type)) value = Registries1122.BLOCKS.find(key);
                else if (legacyconnector.v1_12_2.net.minecraft.item.Item.class.isAssignableFrom(type)) value = Registries1122.ITEMS.find(key);
                else if (legacyconnector.v1_12_2.net.minecraft.potion.Potion.class.isAssignableFrom(type)) value = Vanilla1122.effectForModern(modern);
                if (value != null && type.isInstance(value)) {
                    StaticFields.set(h.field(), value);
                    filled++;
                } else {
                    missing++;
                    if (absent.size() < 20) absent.add(modern + (value == null ? "" : " (not a " + type.getSimpleName() + ")"));
                }
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                missing++;
            }
        }
        if (!reported && filled > 0) {
            reported = true;
            LOG.info("API library object holders: {} hold the native mods' content, {} have none yet{}", filled, missing, absent.isEmpty() ? "" : " " + absent);
        }
    }

    /** Every holder field of the API library jars the loader extracted ({@code .legacyconnector/api/*-legacy-api.jar}). */
    private static List<Holder> scan() {
        List<Holder> out = new ArrayList<>();
        Path dir;
        try {
            dir = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve(".legacyconnector").resolve("api");
        } catch (RuntimeException | LinkageError e) {
            return out;
        }
        if (!Files.isDirectory(dir)) return out;
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try (var jars = Files.list(dir)) {
            for (Path jar : jars.filter(p -> p.getFileName().toString().endsWith("-legacy-api.jar")).toList()) {
                String libraryId = jar.getFileName().toString().replaceFirst("-legacy-api\\.jar$", "").toLowerCase(Locale.ROOT);
                try (ZipFile zip = new ZipFile(jar.toFile())) {
                    for (var entry : zip.stream().toList()) {
                        String name = entry.getName();
                        if (!name.endsWith(".class") || name.contains("$")) continue;
                        Class<?> owner = load(loader, name.substring(0, name.length() - 6).replace('/', '.'));
                        if (owner != null) collect(owner, libraryId, out);
                    }
                } catch (IOException | RuntimeException e) {
                    LOG.debug("Cannot read API library {}: {}", jar, e.toString());
                }
            }
        } catch (IOException e) {
            return out;
        }
        return out;
    }

    private static Class<?> load(ClassLoader loader, String name) {
        for (String p : PREFIXES) {
            try {
                return Class.forName(p + name, false, loader);
            } catch (ClassNotFoundException | LinkageError e) {
                // next
            }
        }
        return null;
    }

    private static void collect(Class<?> owner, String libraryId, List<Holder> out) {
        GameRegistry.ObjectHolder classHolder;
        Field[] fields;
        try {
            classHolder = owner.getAnnotation(GameRegistry.ObjectHolder.class);
            fields = owner.getDeclaredFields();
        } catch (RuntimeException | LinkageError e) {
            return;
        }
        for (Field f : fields) {
            if (!Modifier.isStatic(f.getModifiers())) continue;
            GameRegistry.ObjectHolder own;
            try {
                own = f.getAnnotation(GameRegistry.ObjectHolder.class);
            } catch (RuntimeException | LinkageError e) {
                continue;
            }
            String name;
            if (own != null) name = own.value().contains(":") ? own.value() : libraryId + ":" + own.value();
            else if (classHolder != null) name = classHolder.value() + ":" + f.getName();
            else continue;
            int colon = name.indexOf(':');
            out.add(new Holder(f, name.substring(0, colon).toLowerCase(Locale.ROOT), name.substring(colon + 1).toLowerCase(Locale.ROOT)));
        }
    }
}
