package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.io.File;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.validation.DirectoryValidator;
import org.kylebeep.legacyconnector.v1_16_5.migrate.FolderRepositorySource1165;

/**
 * {@code new FolderRepositorySource(folder, packSource)} of 1.17 to 1.19.2, still one of the game's folder sources. The original's packs did not depend on a
 * pack type or a symlink check, so the type and the validator the superclass keeps are never asked: the packs come from 1.16's algorithm, which is the same
 * in those versions ({@link FolderRepositorySource1165}).
 */
public final class FolderSource1192 extends FolderRepositorySource implements RepositorySource1192 {
    private final FolderRepositorySource1165 packs;

    private FolderSource1192(File folder, PackSource packSource) {
        super(path(folder), anyType(), packSource, anyLink());
        this.packs = new FolderRepositorySource1165(folder, packSource);
    }

    public static FolderRepositorySource of(File folder, PackSource packSource) {
        return new FolderSource1192(folder, packSource);
    }

    // the arguments 1.21.1's constructor wants, for a mod's own subclass too (its super call, mc-calls.tsv)

    public static Path path(File folder) {
        return folder.toPath();
    }

    public static PackType anyType() {
        return PackType.SERVER_DATA;
    }

    public static DirectoryValidator anyLink() {
        return new DirectoryValidator(path -> true);
    }

    private static final ClassValue<Boolean> OLD_SHAPE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                Class<?> declares = org.kylebeep.legacyconnector.util.Declared.publicOwner(type, "loadPacks", Consumer.class, PackConstructor1192.class);
                return declares != FolderRepositorySource.class && declares != RepositorySource1192.class;
            } catch (NoSuchMethodException | LinkageError e) {
                return false;
            }
        }
    };

    /** Whether a mod's subclass overrides the two-argument {@code loadPacks} of 1.17 to 1.19.2, which the game no longer calls. */
    public static boolean overridesOldShape(Class<?> source) {
        return OLD_SHAPE.get(source);
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer, PackConstructor1192 constructor) {
        packs.loadPacks(consumer, constructor);
    }

    @Override
    public void loadPacks(Consumer<Pack> consumer) {
        loadPacks(Packs1192.skipNull(consumer), PackConstructor1192.DEFAULT);
    }
}
