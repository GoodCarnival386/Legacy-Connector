package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;
import net.neoforged.bus.api.BusBuilder;

/** Small Forge 1.18.2 / Minecraft 1.18.2 members whose shape changed by 1.21.1 (forward stage B call rows). */
public final class Misc1182 {
    private Misc1182() {}

    /** DataFixerUpper 4's {@code DataResult.error(String)} (DFU 6 takes a supplier of the message). */
    public static DataResult<?> dataError(String message) {
        return DataResult.error(() -> message);
    }

    /** {@code DataResult.error(String, partialResult)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static DataResult<?> dataError(String message, Object partial) {
        return DataResult.error(() -> message, partial);
    }

    /** 1.18.2's {@code StringRepresentable.fromEnum(values, byName)}: 1.19 finds the constant by its serialized name itself. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Codec<?> fromEnum(Supplier values, Function byName) {
        return StringRepresentable.fromEnum(values);
    }

    /**
     * Forge 1.18.2's {@code ConfigValue.get()}: before the config file was loaded it gave the default (mods read common values in their constructor);
     * Forge 41 and NeoForge throw. Once loaded, the value as read.
     */
    @SuppressWarnings({"rawtypes"})
    public static Object configGet(net.neoforged.neoforge.common.ModConfigSpec.ConfigValue value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }

    /** Forge 1.18.2's {@code new BusBuilder()} (an interface with a factory since). */
    public static BusBuilder busBuilder() {
        return BusBuilder.builder();
    }
}
