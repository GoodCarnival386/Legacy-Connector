package org.kylebeep.legacyconnector.v1_20_1.compat.framework;

/**
 * Framework 0.7/0.8's {@code api.network.message.PlayMessage}, the class every play message of a 1.19.2 or 1.20.1 add-on extends. Framework's 1.21.1 build has another
 * class of the same simple name (the holder of a registered type and its codec), which is not this one.
 */
public abstract class PlayMessage<T> implements IMessage<T> {
}
