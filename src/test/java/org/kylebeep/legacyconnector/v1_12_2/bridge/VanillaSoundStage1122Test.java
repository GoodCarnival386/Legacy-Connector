package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VanillaSoundStage1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void originalSoundIdsPopulate() {
        // the game's sounds come first in a game; another test of this process may have registered some before, the game's own too: those keep their numbers
        var before = new java.util.HashSet<>(Registries1122.SOUND_EVENTS.getKeys());
        int first = Registries1122.SOUND_EVENTS.getKeys().size();
        Registries1122R.initializeVanillaSoundEvents();
        var oldName = new ResourceLocation("minecraft:entity.armorstand.break");
        var renamedModern = net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.armor_stand.break");
        var registry = Registries1122.SOUND_EVENTS;
        assertSame(SoundEvents.ENTITY_ARMORSTAND_BREAK, registry.getValue(oldName));
        assertEquals(oldName, SoundEvents.ENTITY_ARMORSTAND_BREAK.getRegistryName());
        assertSame(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(renamedModern), SoundEvents.ENTITY_ARMORSTAND_BREAK.mcc$modern);
        int expectedId = first;
        for (String legacyName : VanillaSoundIds1122.IDS.values()) {
            var registered = registry.getValue(new ResourceLocation("minecraft", legacyName));
            assertNotNull(registered, legacyName);
            if (before.contains(new ResourceLocation("minecraft", legacyName))) continue;
            assertEquals(expectedId, registry.getID(registered), legacyName);
            assertSame(registered, registry.getValue(expectedId), legacyName);
            expectedId++;
        }
        assertEquals(549, VanillaSoundIds1122.IDS.size());
        assertEquals(registry.getKeys().size(), expectedId);
        var names = List.copyOf(VanillaSoundIds1122.IDS.values());
        assertEquals("ambient.cave", names.get(0));
        assertEquals("block.brewing_stand.brew", names.get(9));
    }

    @Test void everyOldSoundNamePlaysAGameSound() {
        var silent = new java.util.ArrayList<String>();
        for (String name : VanillaSoundIds1122.IDS.values()) {
            // a mod's own event over the name, as new SoundEvent(new ResourceLocation("minecraft:entity.endermen.teleport"))
            var event = new legacyconnector.v1_12_2.net.minecraft.util.SoundEvent(new ResourceLocation("minecraft", name)).mcc$event();
            if (event == null || !net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(event.getLocation())) silent.add(name);
        }
        // imitations a parrot no longer does
        assertEquals(List.of("entity.parrot.imitate.enderman", "entity.parrot.imitate.polar_bear", "entity.parrot.imitate.wolf",
                "entity.parrot.imitate.zombie_pigman"), silent);
    }

    @Test void renamedSoundsGoBothWays() {
        var old = net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.endermen.teleport");
        var now = net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.enderman.teleport");
        assertEquals(now, Vanilla1122.soundId(old));
        assertEquals(old, Vanilla1122.legacySoundId(now));
        assertEquals("entity.slime.death_small", Vanilla1122.soundId(net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.small_slime.death")).getPath());
        assertEquals("entity.illusioner.cast_spell",
                Vanilla1122.soundId(net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.illusion_illager.cast_spell")).getPath());
        var same = net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity.cow.ambient");
        assertEquals(same, Vanilla1122.soundId(same));
        assertEquals(same, Vanilla1122.legacySoundId(same));
        var mods = net.minecraft.resources.ResourceLocation.parse("somemod:entity.endermen.teleport");
        assertEquals(mods, Vanilla1122.soundId(mods));
        var event = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(now);
        assertEquals(new ResourceLocation("minecraft:entity.endermen.teleport"),
                org.kylebeep.legacyconnector.v1_12_2.entity.Sounds1122.legacy(event).getSoundName());
    }
}
