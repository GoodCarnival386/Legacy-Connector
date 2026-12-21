package legacyconnector.v1_12_2.net.minecraft.util;

import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;

/** A named sound; vanilla ones are wrappers over the modern events. */
public class SoundEvent extends IForgeRegistryEntry.Impl<SoundEvent> {
    public static final legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced<ResourceLocation, SoundEvent> REGISTRY =
            org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.view(org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.SOUND_EVENTS, null);

    private final ResourceLocation soundName;
    /** The modern sound event, when it is a vanilla one. */
    public net.minecraft.sounds.SoundEvent mcc$modern;

    public SoundEvent(ResourceLocation soundName) {
        this.soundName = soundName;
    }

    /**
     * Minecraft 1.9 and 1.10: {@code SoundEvent.registerSound(String)}, a private static method mods reached by reflection to add their sounds. The sound is
     * registered under the given name (the active mod's namespace when it has none).
     */
    public static SoundEvent registerSound(String soundNameIn) {
        ResourceLocation name = soundNameIn.indexOf(':') >= 0 ? new ResourceLocation(soundNameIn)
                : new ResourceLocation(IForgeRegistryEntry.Impl.mcc$activeModId(), soundNameIn);
        SoundEvent event = new SoundEvent(name);
        event.setRegistryName(name);
        org.kylepitcock.legacyconnector.v1_11_2.bridge.Redirects1112.register(event);
        return event;
    }

    public ResourceLocation getSoundName() {
        return soundName;
    }

    /**
     * The modern event to play: the vanilla one, or for a mod sound an unregistered event of the mod's (modern) namespace, sent
     * to clients by name (the client plays it from the mod's sounds.json).
     */
    public net.minecraft.sounds.SoundEvent mcc$event() {
        var m = mcc$modern;
        if (m != null) return m;
        ResourceLocation name = getRegistryName() != null ? getRegistryName() : soundName;
        if (name == null) return null;
        var id = net.minecraft.resources.ResourceLocation.tryBuild(org.kylepitcock.legacyconnector.core.Ids.modernModId(name.getNamespace()),
                name.getPath().toLowerCase(java.util.Locale.ROOT));
        if (id == null) return null;
        var registered = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(id);
        m = registered != null ? registered : net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id);
        mcc$modern = m;
        return m;
    }
}
