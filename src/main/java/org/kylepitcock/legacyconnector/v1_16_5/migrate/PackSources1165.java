package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.reflect.Field;
import java.util.AbstractSet;
import java.util.Collections;
import java.util.Iterator;
import java.util.Set;

import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;

/**
 * {@code PackRepository.sources} read by reflection ({@code ObfuscationReflectionHelper.getPrivateValue}, {@code ReflectiveFields1201}): the live set of
 * the repository's sources, except that adding a 1.16 client pack finder ({@code DownloadingPackFinder1165}, a mod's replacement of the game's server
 * pack finder) makes it the game's finder ({@code ClientPackSource1165.adopt}) instead of a second source: 1.21.1's repository already lists the
 * built-in packs through its own client pack source, and server packs come from the download queue. Adding a source of the old shape (1.16-1.19
 * {@code RepositorySource}) adds it as {@code addPackFinder} does.
 */
public final class PackSources1165 {
    private static final String FINDER = "org.kylepitcock.legacyconnector.v1_16_5.client.DownloadingPackFinder1165";

    private PackSources1165() {
    }

    public static Set<Object> view(PackRepository repository) {
        return new View(repository);
    }

    /** Whether {@code o} is a 1.16 client pack finder, without loading that client class (a server has none). */
    static boolean isClientFinder(Object o) {
        for (Class<?> c = o == null ? null : o.getClass(); c != null; c = c.getSuperclass()) if (c.getName().equals(FINDER)) return true;
        return false;
    }

    @SuppressWarnings("unchecked")
    static Set<RepositorySource> real(PackRepository repository) {
        try {
            Field f = PackRepository.class.getDeclaredField("sources");
            f.setAccessible(true);
            return (Set<RepositorySource>) f.get(repository);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Collections.emptySet();
        }
    }

    private static final class View extends AbstractSet<Object> {
        private final PackRepository repository;

        View(PackRepository repository) {
            this.repository = repository;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        @Override
        public Iterator<Object> iterator() {
            return (Iterator) real(repository).iterator();
        }

        @Override
        public int size() {
            return real(repository).size();
        }

        @Override
        public boolean add(Object o) {
            if (isClientFinder(o)) {
                org.kylepitcock.legacyconnector.v1_16_5.client.ClientPackSource1165.adopt(o);
                return true;
            }
            if (o instanceof RepositorySource source) {
                if (real(repository).contains(source)) return false;
                repository.addPackFinder(source);
                return true;
            }
            if (o instanceof org.kylepitcock.legacyconnector.v1_19_2.migrate.RepositorySource1192 old) {
                org.kylepitcock.legacyconnector.v1_19_2.migrate.Packs1192.addPackFinder(repository, old);
                return true;
            }
            throw new ClassCastException("not a pack source: " + o);
        }
    }
}
