package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.kylebeep.legacyconnector.v1_19_2.migrate.PackConstructor1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Packs1192;

/**
 * 1.16's ways to make a repository pack from an opened pack: {@code new Pack(id, required, supplier, pack, metadata, position, source[, hidden])} and the
 * repository's factory {@code PackConstructor.create(id, required, supplier, pack, metadata, position, source)} (SRG {@code ResourcePackInfo$IFactory}).
 * 1.16 titled the pack with the opened pack's name and described it with its metadata; 1.17 gave the factory the title instead of the pack. Both go
 * to 1.19.2's constructor ({@link PackConstructor1192}, which makes the 1.21.1 pack) with that title.
 */
public final class Packs1165 {
    private Packs1165() {}

    public static Pack newPack(String id, boolean required, Supplier<PackResources> resources, PackResources pack, PackMetadataSection metadata,
            Pack.Position position, PackSource source) {
        return newPack(id, required, resources, pack, metadata, position, source, false);
    }

    /** Forge 36's variant with {@code hidden} (a pack the selection screen does not list). */
    public static Pack newPack(String id, boolean required, Supplier<PackResources> resources, PackResources pack, PackMetadataSection metadata,
            Pack.Position position, PackSource source, boolean hidden) {
        return PackConstructor1192.DEFAULT.create(id, title(pack, id), required, resources, metadata, position, source, hidden);
    }

    public static Pack create(PackConstructor1192 constructor, String id, boolean required, Supplier<PackResources> resources, PackResources pack,
            PackMetadataSection metadata, Pack.Position position, PackSource source) {
        return Packs1192.withOpened(pack, () -> constructor.create(id, title(pack, id), required, resources, metadata, position, source, false));
    }

    /**
     * The opened pack a pack constructor written as a lambda was handed beside its supplier (lib-lambdas.tsv): the one its caller opened, and closes when the
     * constructor is done. A caller of a later version opens none; then the pack is opened for its name and metadata and closed at once, as nobody else would.
     */
    public static PackResources open(Supplier<PackResources> resources) {
        PackResources opened = Packs1192.opened();
        if (opened != null) return opened;
        PackResources pack = resources.get();
        if (pack != null) pack.close();
        return pack;
    }

    /** 1.16's title of a pack: its name ({@code PackResources.getName()}, 1.21.1's {@code packId()}). */
    private static Component title(PackResources pack, String id) {
        String name = pack == null ? null : pack.packId();
        return Component.literal(name == null ? id : name);
    }
}
