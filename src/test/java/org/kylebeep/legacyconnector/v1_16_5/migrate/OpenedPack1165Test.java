package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_19_2.migrate.PackConstructor1192;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Packs1192;

/** Pack.create of 1.14.4 to 1.16.5 opened the pack once, handed it to the constructor and closed it afterwards: an open zip cannot be replaced on Windows. */
class OpenedPack1165Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private final List<String> log = new ArrayList<>();

    private Supplier<PackResources> packs(boolean metadata) {
        return () -> {
            log.add("open");
            return (PackResources) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {PackResources.class}, (self, method, args) -> switch (method.getName()) {
                case "close" -> {
                    log.add("close");
                    yield null;
                }
                case "getMetadataSection" -> metadata ? new PackMetadataSection(Component.literal("d"), 4, java.util.Optional.empty()) : null;
                case "packId" -> "mine";
                case "hashCode" -> System.identityHashCode(self);
                case "equals" -> self == args[0];
                default -> null;
            });
        };
    }

    /** A 1.16 mod's constructor written as a lambda, as lib-lambdas.tsv adapts it. */
    private PackConstructor1192 constructor(List<PackResources> handed) {
        return (id, title, required, resources, metadata, position, source, hidden) -> {
            handed.add(Packs1165.open(resources));
            log.add("make");
            return null;
        };
    }

    @Test
    void theConstructorGetsTheOpenedPackAndItIsClosedAfterwards() {
        Packs1192.create("id", false, packs(true), constructor(new ArrayList<>()), Pack.Position.TOP, PackSource.DEFAULT);
        assertEquals(List.of("open", "make", "close"), log);
        assertNull(Packs1192.opened());
    }

    @Test
    void aPackWithoutMetadataIsClosedToo() {
        Packs1192.create("id", false, packs(false), constructor(new ArrayList<>()), Pack.Position.TOP, PackSource.DEFAULT);
        assertEquals(List.of("open", "close"), log);
    }

    @Test
    void thePackAModPassesItselfIsHandedOn() {
        var handed = new ArrayList<PackResources>();
        var resources = packs(true);
        PackResources own = resources.get();
        Packs1165.create(constructor(handed), "id", false, resources, own, null, Pack.Position.TOP, PackSource.DEFAULT);
        assertSame(own, handed.get(0));
        assertEquals(List.of("open", "make"), log, "the mod closes its own");
    }

    @Test
    void aCallerThatOpensNoneLeavesNoneOpen() {
        constructor(new ArrayList<>()).create("id", Component.empty(), false, packs(true), null, Pack.Position.TOP, PackSource.DEFAULT, false);
        assertEquals(List.of("open", "close", "make"), log);
    }
}
