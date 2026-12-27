package com.mrcrayfish.framework.api;

import com.mrcrayfish.framework.api.network.FrameworkNetworkBuilder;
import java.util.function.BiFunction;
import net.minecraft.resources.ResourceLocation;

/** The entry point of Framework 0.13 with the builder a test puts in; only the tests see it. */
public class FrameworkAPI {
    public static BiFunction<ResourceLocation, Integer, FrameworkNetworkBuilder> builders;

    public static FrameworkNetworkBuilder createNetworkBuilder(ResourceLocation id, int version) {
        return builders.apply(id, version);
    }
}
