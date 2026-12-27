package legacyconnector.v1_12_2.net.minecraft.world.gen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;

/** A superflat preset ({@code 3;minecraft:bedrock,2*minecraft:dirt,minecraft:grass;1;village}): layers, biome id and features. */
public class FlatGeneratorInfo {
    private final List<FlatLayerInfo> flatLayers = new ArrayList<>();
    private final Map<String, Map<String, String>> worldFeatures = new HashMap<>();
    private int biomeToUse;

    public FlatGeneratorInfo() {
    }

    public int getBiome() {
        return biomeToUse;
    }

    public void setBiome(int biome) {
        this.biomeToUse = biome;
    }

    public Map<String, Map<String, String>> getWorldFeatures() {
        return worldFeatures;
    }

    public List<FlatLayerInfo> getFlatLayers() {
        return flatLayers;
    }

    /** Stacks the layers: each starts where the one below ends. */
    public void updateLayers() {
        int y = 0;
        for (FlatLayerInfo layer : flatLayers) {
            layer.setMinY(y);
            y += layer.getLayerCount();
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("3;");
        for (int i = 0; i < flatLayers.size(); ++i) {
            if (i > 0) sb.append(',');
            sb.append(flatLayers.get(i));
        }
        sb.append(';').append(biomeToUse).append(';');
        int n = 0;
        for (var e : worldFeatures.entrySet()) {
            if (n++ > 0) sb.append(',');
            sb.append(e.getKey().toLowerCase(java.util.Locale.ROOT));
            Map<String, String> options = e.getValue();
            if (!options.isEmpty()) {
                sb.append('(');
                int m = 0;
                for (var o : options.entrySet()) {
                    if (m++ > 0) sb.append(' ');
                    sb.append(o.getKey()).append('=').append(o.getValue());
                }
                sb.append(')');
            }
        }
        return sb.toString();
    }

    /** One layer: {@code [count*]name[:meta]}, the name with or without its domain. */
    private static FlatLayerInfo parseLayer(String text) {
        int count = 1;
        int star = text.indexOf('*');
        if (star > 0) {
            count = Integer.parseInt(text.substring(0, star));
            text = text.substring(star + 1);
        }
        String[] parts = text.split(":");
        int meta = 0;
        String name;
        if (parts.length >= 3) {
            name = parts[0] + ":" + parts[1];
            meta = Integer.parseInt(parts[2]);
        } else if (parts.length == 2 && parts[1].chars().allMatch(Character::isDigit)) {
            name = "minecraft:" + parts[0];
            meta = Integer.parseInt(parts[1]);
        } else {
            name = parts.length == 2 ? parts[0] + ":" + parts[1] : "minecraft:" + parts[0];
        }
        if (meta < 0 || meta > 15) meta = 0;
        Block block = Block.getBlockFromName(name);
        return block == null ? null : new FlatLayerInfo(3, count, block, meta);
    }

    /** A layer of the versions before 3: {@code [<count>x]<block id>[:meta]}. */
    private static FlatLayerInfo parseNumericLayer(int version, String text) {
        String[] countAndBlock = text.split("x", 2);
        int count = countAndBlock.length == 2 ? Integer.parseInt(countAndBlock[0]) : 1;
        String[] idAndMeta = countAndBlock[countAndBlock.length - 1].split(":", 2);
        int meta = idAndMeta.length > 1 ? Integer.parseInt(idAndMeta[1]) : 0;
        if (meta < 0 || meta > 15) meta = 0;
        Block block = Block.getBlockById(Integer.parseInt(idAndMeta[0]));
        return block == null ? null : new FlatLayerInfo(version, count, block, meta);
    }

    /**
     * The layers of a preset's layer part, bottom first and cut off at 256 blocks; null when the text is empty or one layer cannot be read
     * (private in 1.12.2; mods reach it by reflection or an access transformer).
     */
    public static List<FlatLayerInfo> getLayersFromString(int version, String layers) {
        if (layers == null || layers.isEmpty()) return null;
        List<FlatLayerInfo> out = new ArrayList<>();
        int y = 0;
        for (String text : layers.split(",")) {
            FlatLayerInfo layer;
            try {
                layer = version >= 3 ? parseLayer(text) : parseNumericLayer(version, text);
            } catch (NumberFormatException e) {
                return null;
            }
            if (layer == null) return null;
            int count = Math.max(0, Math.min(layer.getLayerCount(), 256 - y));
            if (count != layer.getLayerCount()) layer = layer.mcc$withCount(count);
            layer.setMinY(y);
            y += count;
            out.add(layer);
        }
        return out;
    }

    /** Reads a preset of any version (0 to 3; a text without {@code ;} is a version 0 layer list); the default preset for what cannot be read. */
    public static FlatGeneratorInfo createFlatGeneratorFromString(String preset) {
        if (preset == null) return getDefaultFlatGenerator();
        String[] parts = preset.split(";", -1);
        int version = parts.length == 1 ? 0 : MathHelper.getInt(parts[0], 0);
        if (version < 0 || version > 3) return getDefaultFlatGenerator();
        FlatGeneratorInfo info = new FlatGeneratorInfo();
        int at = parts.length == 1 ? 0 : 1;
        List<FlatLayerInfo> layers = getLayersFromString(version, parts[at++]);
        if (layers == null || layers.isEmpty()) return getDefaultFlatGenerator();
        info.flatLayers.addAll(layers);
        info.updateLayers();
        int biome = Biome.getIdForBiome(Biomes.PLAINS);
        if (version > 0 && parts.length > at) biome = MathHelper.getInt(parts[at++], biome);
        info.setBiome(biome);
        if (version > 0 && parts.length > at) {
            for (String feature : parts[at].toLowerCase(java.util.Locale.ROOT).split(",")) {
                String[] f = feature.split("\\(", 2);
                if (f[0].isEmpty()) continue;
                Map<String, String> options = new HashMap<>();
                info.worldFeatures.put(f[0], options);
                if (f.length > 1 && f[1].endsWith(")") && f[1].length() > 1) {
                    for (String option : f[1].substring(0, f[1].length() - 1).split(" ")) {
                        String[] pair = option.split("=", 2);
                        if (pair.length == 2) options.put(pair[0], pair[1]);
                    }
                }
            }
        } else {
            info.worldFeatures.put("village", new HashMap<>());
        }
        return info;
    }

    /** Bedrock, two dirt, grass; plains; villages. */
    public static FlatGeneratorInfo getDefaultFlatGenerator() {
        FlatGeneratorInfo info = new FlatGeneratorInfo();
        info.setBiome(1);
        String[] names = {"minecraft:bedrock", "minecraft:dirt", "minecraft:grass"};
        int[] counts = {1, 2, 1};
        for (int i = 0; i < names.length; i++) {
            Block b = Block.getBlockFromName(names[i]);
            if (b != null) info.flatLayers.add(new FlatLayerInfo(3, counts[i], b));
        }
        info.updateLayers();
        info.worldFeatures.put("village", new HashMap<>());
        return info;
    }
}
