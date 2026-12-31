package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.FileNotFoundException;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundCategory;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundEventAccessorComposite;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundHandler;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundList;
import legacyconnector.v1_7_10.net.minecraft.client.resources.IResource;
import legacyconnector.v1_7_10.net.minecraft.client.resources.IResourceManager;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code SoundHandler.loadSoundResource}: an event a mod adds itself, by 1.7.10's rules. */
class SoundResource1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** Has every file but those named "absent". */
    private static final IResourceManager FILES = new IResourceManager() {
        @Override
        public Set getResourceDomains() {
            return Set.of();
        }

        @Override
        public IResource getResource(ResourceLocation location) throws FileNotFoundException {
            if (location.getResourcePath().contains("absent")) throw new FileNotFoundException();
            return null;
        }

        @Override
        public List getAllResources(ResourceLocation location) {
            return List.of();
        }
    };

    private static SoundList list(boolean replace, SoundList.SoundEntry... entries) {
        SoundList list = new SoundList();
        list.setSoundCategory(SoundCategory.PLAYERS);
        list.setReplaceExisting(replace);
        for (SoundList.SoundEntry e : entries) list.getSoundList().add(e);
        return list;
    }

    private static SoundList.SoundEntry entry(String name, SoundList.SoundEntry.Type type, float pitch, float volume, int weight) {
        SoundList.SoundEntry e = new SoundList.SoundEntry();
        e.setSoundEntryName(name);
        e.setSoundEntryType(type);
        e.setSoundEntryPitch(pitch);
        e.setSoundEntryVolume(volume);
        e.setSoundEntryWeight(weight);
        return e;
    }

    private static void load(SoundHandler handler, String name, SoundList list) throws ReflectiveOperationException {
        var m = SoundHandler.class.getDeclaredMethod("loadSoundResource", ResourceLocation.class, SoundList.class);
        m.setAccessible(true);
        m.invoke(handler, new ResourceLocation(name), list);
    }

    @Test
    void theFilesAndEventsOfAnEntryAreItsPool() throws Exception {
        SoundHandler handler = new SoundHandler(FILES, null);
        var file = SoundList.SoundEntry.Type.FILE;
        load(handler, "soundtest:breath", list(false, entry("random/breath", file, 0.5F, 0.25F, 3), entry("absent", file, 1, 1, 7)));
        SoundEventAccessorComposite breath = handler.getSound(new ResourceLocation("soundtest:breath"));
        assertEquals(3, breath.func_148721_a(), "a file that is not there is left out");
        assertSame(SoundCategory.PLAYERS, breath.getSoundCategory());
        var picked = breath.func_148720_g();
        assertEquals("soundtest:sounds/random/breath.ogg", picked.getSoundPoolEntryLocation().toString());
        assertEquals(0.5, picked.getPitch(), 1e-6);
        assertEquals(0.25, picked.getVolume(), 1e-6);

        load(handler, "soundtest:other", list(false, entry("breath", SoundList.SoundEntry.Type.SOUND_EVENT, 1, 1, 1),
                entry("nothing", SoundList.SoundEntry.Type.SOUND_EVENT, 1, 1, 1)));
        SoundEventAccessorComposite other = handler.getSound(new ResourceLocation("soundtest:other"));
        assertEquals(3, other.func_148721_a(), "as heavy as the event it names; one nobody knows weighs nothing");
        assertEquals("soundtest:sounds/random/breath.ogg", other.func_148720_g().getSoundPoolEntryLocation().toString());
    }

    @Test
    void aSecondEntryJoinsOrReplaces() throws Exception {
        SoundHandler handler = new SoundHandler(FILES, null);
        var file = SoundList.SoundEntry.Type.FILE;
        var name = new ResourceLocation("soundtest:twice");
        load(handler, "soundtest:twice", list(false, entry("a", file, 1, 1, 1)));
        SoundEventAccessorComposite first = handler.getSound(name);
        load(handler, "soundtest:twice", list(false, entry("mod:b", file, 1, 1, 2)));
        assertSame(first, handler.getSound(name));
        assertEquals(3, first.func_148721_a());
        load(handler, "soundtest:twice", list(true, entry("mod:c", file, 1, 1, 1)));
        assertNotSame(first, handler.getSound(name));
        assertEquals("mod:sounds/c.ogg", handler.getSound(name).func_148720_g().getSoundPoolEntryLocation().toString());
    }
}
