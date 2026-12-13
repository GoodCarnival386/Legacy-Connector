package org.kylepitcock.legacyconnector.compat.thaumaturge;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.api.LegacyItems;
import org.kylepitcock.legacyconnector.api.LegacyVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Role table: the {@code ConfigItems} / {@code ConfigBlocks} fields Thaumcraft 4 add-ons build stacks of, as Thaumaturge items. A field listed in
 * {@code thaumcraft4-roles.tsv} (field, then meta=Thaumaturge id) becomes a legacy item whose stack of meta {@code n} is that Thaumaturge item
 * ({@code ItemBridge.wrapModernSubtypes}); for a block field the stand-in block's item is that wrapper ({@code ItemBridge.aliasBlockItem}), so
 * {@code new ItemStack(ConfigBlocks.blockCosmeticSolid, 1, 6)} is Thaumaturge's arcane stone. Ids Thaumaturge does not have are left out, and the
 * meta then has no equivalent (its recipes are skipped).
 */
final class Tc4Roles {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Thaumcraft4");

    private Tc4Roles() {}

    private static boolean ownInterface(Class<?> k) {
        for (; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Class<?> i : k.getInterfaces()) if (i.getName().startsWith("thaumcraft.")) return true;
        }
        return false;
    }

    static void apply(ClassLoader cl) {
        int fields = 0, metas = 0, missing = 0, ownItems = 0;
        try (InputStream in = Tc4Roles.class.getResourceAsStream("/legacyconnector/thaumcraft4-roles.tsv")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\t");
                if (p.length < 3) continue;
                try {
                    Class<?> c = Class.forName("thaumcraft.common.config." + p[0], true, cl);
                    Field f = c.getField(p[1]);
                    if (p[2].startsWith("=class:")) {
                        // an add-on casts the block's item to Thaumcraft's own item class: that class, built for the stand-in block
                        Object b = f.get(null);
                        Object own = Class.forName(p[2].substring(7), true, cl).getConstructor().newInstance();
                        LegacyItems.setBlockItem(LegacyVersion.V1_7_10, b, own);
                        ownItems++;
                        continue;
                    }
                    net.minecraft.world.item.Item[] all = new net.minecraft.world.item.Item[64];
                    int max = -1, here = 0;
                    for (String e : p[2].trim().split("\\s+")) {
                        int eq = e.indexOf('=');
                        int meta = Integer.parseInt(e.substring(0, eq));
                        String id = e.substring(eq + 1);
                        ResourceLocation rl = id.indexOf(':') >= 0 ? ResourceLocation.parse(id) : ResourceLocation.fromNamespaceAndPath("thaumaturge", id);
                        if (!BuiltInRegistries.ITEM.containsKey(rl)) {
                            missing++;
                            continue;
                        }
                        all[meta] = BuiltInRegistries.ITEM.get(rl);
                        max = Math.max(max, meta);
                        here++;
                    }
                    if (here == 0) continue;
                    Object current = f.get(null);
                    if (current != null && !(current instanceof Block) && ownInterface(current.getClass())) {
                        // add-ons cast it to Thaumcraft's own interface (IEssentiaContainerItem): the original class stays
                        LOG.info("Thaumcraft 4 roles: {} keeps its own class ({})", p[1], current.getClass().getSimpleName());
                        continue;
                    }
                    Item wrapper = (Item) LegacyItems.legacyItemOf(LegacyVersion.V1_7_10, "thaumcraft:" + p[1], java.util.Arrays.copyOf(all, max + 1));
                    if (current instanceof Block b) {
                        LegacyItems.setBlockItem(LegacyVersion.V1_7_10, b, wrapper);
                    } else {
                        f.set(null, wrapper);
                    }
                    fields++;
                    metas += here;
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    LOG.warn("Thaumcraft 4 roles: {} {} not mapped: {}", p[0], p[1], e.toString());
                }
            }
        } catch (IOException e) {
            LOG.warn("Thaumcraft 4 roles: table unreadable: {}", e.toString());
            return;
        }
        LOG.info("Thaumcraft 4 roles: {} fields of ConfigItems/ConfigBlocks stand for Thaumaturge items ({} metas; {} ids not in Thaumaturge); {} blocks keep their own item class", fields, metas, missing, ownItems);
    }
}
