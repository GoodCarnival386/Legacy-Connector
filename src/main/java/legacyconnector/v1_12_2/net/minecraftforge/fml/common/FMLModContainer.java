package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

/** Forge's container of an {@code @Mod} class; mods cast the active container to it. */
public abstract class FMLModContainer implements ModContainer {
    /** Mods (Pulsar) register their own listeners on a container's lifecycle bus. */
    private final com.google.common.eventbus.EventBus eventBus = new com.google.common.eventbus.EventBus();

    public com.google.common.eventbus.EventBus mcc$bus() {
        return eventBus;
    }

    /** FML's pack over the mod's folder or jar (by name: the classes are the client's). */
    @Override
    public Class<?> getCustomResourcePackClass() {
        if (getSource() == null) return null;
        try {
            String pack = "legacyconnector.v1_12_2.net.minecraftforge.fml.client.FML" + (getSource().isDirectory() ? "Folder" : "File") + "ResourcePack";
            return Class.forName(pack, true, FMLModContainer.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            return null;
        }
    }

    /**
     * FML's table of lifecycle handler methods by event class; mods (InfinityLib) read it by reflection and add their own handlers, which the
     * platform then calls next to the {@code @Mod.EventHandler} methods.
     */
    private final com.google.common.collect.ListMultimap<Class<?>, java.lang.reflect.Method> eventMethods = com.google.common.collect.ArrayListMultimap.create();

    public com.google.common.collect.ListMultimap<Class<?>, java.lang.reflect.Method> mcc$eventMethods() {
        return eventMethods;
    }
}
