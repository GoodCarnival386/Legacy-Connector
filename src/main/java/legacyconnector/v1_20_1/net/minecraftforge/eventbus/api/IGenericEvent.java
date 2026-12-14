package legacyconnector.v1_20_1.net.minecraftforge.eventbus.api;

import java.lang.reflect.Type;

/** Forge's {@code IGenericEvent}, gone from NeoForge's bus: an event that carries the type its generic listeners filter by. */
public interface IGenericEvent<T> {
    Type getGenericType();
}
