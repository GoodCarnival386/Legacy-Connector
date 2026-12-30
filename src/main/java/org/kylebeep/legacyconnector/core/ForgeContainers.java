package org.kylebeep.legacyconnector.core;

import java.io.File;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What Forge's own entries of the old mod list say: Minecraft, the Coder Pack, FML and Forge stood in it beside the mods, under display names that mods which
 * walk the list pass over, and with a file: Forge's own can be opened, that of the Coder Pack
 * and of 1.12.2's Minecraft is a name only.
 */
public final class ForgeContainers {
    private ForgeContainers() {}

    private static volatile File forge;

    /** The display name of the entry with this id; the id itself for anything that is not Forge's own. */
    public static String name(String id) {
        return switch (id) {
            case "Forge", "forge" -> "Minecraft Forge";
            case "FML" -> "Forge Mod Loader";
            case "mcp" -> "Minecraft Coder Pack";
            case "minecraft" -> "Minecraft";
            default -> id;
        };
    }

    /** What Forge named as the file of the Coder Pack and, in 1.12.2, of Minecraft: mods ask it whether it is a file or a folder, and it is neither. */
    private static final File MINECRAFT = new File("minecraft.jar");

    /** The file of the entry with this id, null for 1.7.10's Minecraft, which named none. A library the layer stands in for is in the layer's file. */
    public static File source(String id) {
        return switch (id) {
            case "mcp", "minecraft" -> MINECRAFT;
            case "Minecraft" -> null;
            default -> forge();
        };
    }

    /** Whether a container's file is Forge's own: what lists the mods' files one by one leaves it out (the libraries the layer stands in for name it too). */
    public static boolean isForge(File source) {
        return source != null && source.equals(forge());
    }

    /**
     * Forge's own jar. Here the file of the layer, which takes Forge's place and has its {@code assets/forge}, or NeoForge's when the layer has no file of its
     * own.
     */
    public static File forge() {
        File known = forge;
        if (known != null) return known;
        var list = net.neoforged.fml.ModList.get();
        if (list != null) {
            for (String mod : new String[] {"legacyconnector", "neoforge"}) {
                var file = list.getModFileById(mod);
                Path path = file == null ? null : file.getFile().getFilePath();
                // a file, as Forge's was, not a development build's class folder: mods look for "assets/<mod id>/..." in it with every id of the list, and
                // the id of an API ("mod|API") is no name of a file on Windows (CodeChickenLib fails to load)
                // a jar inside another jar has a path in a file system of its own, which java.io.File cannot name
                if (path != null && path.getFileSystem() == FileSystems.getDefault() && Files.isRegularFile(path)) return forge = path.toFile();
            }
        }
        return new File("minecraftforge-universal.jar"); // before there is a mod list, and in tools
    }
}
