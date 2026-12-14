package legacyconnector.v1_20_1.net.minecraftforge.eventbus.api;

import java.lang.reflect.Type;

/**
 * Forge's {@code GenericEvent}, gone from NeoForge's bus. Libraries built their own registry or attach events on it (a mod's {@code RegistryEvent<T>
 * extends GenericEvent<T>}); generic listeners added through {@code addGenericListener} filter by {@link #getGenericType()}
 * ({@code ForgeApi1201.busAddGenericListener}).
 */
public class GenericEvent<T> extends net.neoforged.bus.api.Event implements IGenericEvent<T> {
    private Class<T> type;

    public GenericEvent() {
    }

    protected GenericEvent(Class<T> type) {
        this.type = type;
    }

    @Override
    public Type getGenericType() {
        return type;
    }
}
