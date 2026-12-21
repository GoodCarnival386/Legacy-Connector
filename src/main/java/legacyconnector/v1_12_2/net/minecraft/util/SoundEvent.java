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
     * 1.11.2's registration of a sound by name ("modid:name"; Forge 1.11 backed {@link #REGISTRY} with its sound registry, so the sound
     * was a registered one): registered in the sound registry here, read back through {@link #REGISTRY}.
     */
    public static void registerSound(String soundNameIn) {
        ResourceLocation name = new ResourceLocation(soundNameIn);
        var registry = org.kylepitcock.legacyconnector.v1_12_2.bridge.Registries1122.SOUND_EVENTS;
        if (registry.containsKey(name)) return;
        SoundEvent sound = new SoundEvent(name);
        sound.setRegistryName(name);
        registry.register(sound);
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
