package org.kylepitcock.legacyconnector.v1_18_2.fluids;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;

/**
 * Forge 40 fluids on NeoForge 1.21.1. A 1.18.2 fluid described its properties with {@code FluidAttributes}, which Forge 41 replaced with the
 * registered {@code FluidType}:
 * <ul>
 *     <li>{@code new ForgeFlowingFluid.Properties(still, flowing, attributesBuilder)} becomes NeoForge's properties with a fluid type built from the
 *     builder ({@link #properties}); source and flowing fluid share it, as they share the builder;</li>
 *     <li>a fluid class overriding {@code createAttributes()} reports a type built from its attributes ({@link #fluidType(Object)}, the bridge of
 *     {@code mc-bridges.tsv});</li>
 *     <li>{@code fluid.getAttributes()} answers the attributes behind the fluid's type, or a view over another mod's type ({@link #attributes}).</li>
 * </ul>
 * The types are registered during NeoForge's fluid type registration, which runs after the fluids', under the (source) fluid's id.
 */
public final class Fluids1182 {
    private static final Logger LOG = LogUtils.getLogger();
    private static final List<Shared> SHARED = new ArrayList<>();
    private static final Map<Object, LegacyFluidType1182> OWN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<Fluid, FluidAttributes1182> FOREIGN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final List<LegacyFluidType1182> REGISTERED = new java.util.concurrent.CopyOnWriteArrayList<>();

    private Fluids1182() {}

    /** One builder's type, shared by the source and the flowing fluid of the properties. */
    private static final class Shared implements Supplier<FluidType> {
        final Supplier<? extends Fluid> still;
        final FluidAttributes1182.Builder builder;
        private volatile LegacyFluidType1182 type;

        Shared(Supplier<? extends Fluid> still, FluidAttributes1182.Builder builder) {
            this.still = still;
            this.builder = builder;
        }

        @Override
        public LegacyFluidType1182 get() {
            LegacyFluidType1182 t = type;
            if (t == null) {
                synchronized (this) {
                    if (type == null) type = new LegacyFluidType1182(builder.build(still.get()));
                    t = type;
                }
            }
            return t;
        }
    }

    /** {@code new ForgeFlowingFluid.Properties(still, flowing, attributes)}. */
    public static BaseFlowingFluid.Properties properties(Supplier<? extends Fluid> still, Supplier<? extends Fluid> flowing, FluidAttributes1182.Builder builder) {
        Shared shared = new Shared(still, builder);
        synchronized (SHARED) {
            SHARED.add(shared);
        }
        return new BaseFlowingFluid.Properties(shared, still, flowing);
    }

    /** {@code getFluidType()} of a fluid class that overrides {@code createAttributes()}: one type per fluid, built on first use. */
    public static FluidType fluidType(Object self) {
        return OWN.computeIfAbsent(self, f -> new LegacyFluidType1182(((AttributesFluid1182) f).createAttributes()));
    }

    /** {@code fluid.getAttributes()}. */
    public static FluidAttributes1182 attributes(Fluid fluid) {
        FluidType type;
        try {
            type = fluid.getFluidType();
        } catch (NullPointerException unbound) {
            // read while blocks register (a light level function over fluid states), before NeoForge binds the vanilla fluid types: the defaults,
            // which is what Forge 36's empty fluid answered; not kept, so a later read gets the real type
            return new FluidAttributes1182.Foreign(fluid, Unbound.TYPE);
        }
        if (type instanceof LegacyFluidType1182 own) return own.attributes();
        return FOREIGN.computeIfAbsent(fluid, FluidAttributes1182.Foreign::new);
    }

    /** A fluid type of default values, for reads before the fluid types are bound. */
    private static final class Unbound {
        static final FluidType TYPE = new FluidType(FluidType.Properties.create());
    }

    /** The registered types of the hosted mods' fluids (client extensions, atlas sprites). */
    public static Collection<LegacyFluidType1182> types() {
        return REGISTERED;
    }

    public static void register(RegisterEvent e) {
        if (!e.getRegistryKey().equals(NeoForgeRegistries.Keys.FLUID_TYPES)) return;
        List<Shared> shared;
        synchronized (SHARED) {
            shared = new ArrayList<>(SHARED);
        }
        for (Shared s : shared) {
            try {
                register(e, s.still.get(), s.get());
            } catch (RuntimeException | LinkageError ex) {
                LOG.warn("1.18.2 fluid attributes: no fluid type for a fluid of {}: {}", s.builder.getClass().getName(), ex.toString());
            }
        }
        for (Fluid f : BuiltInRegistries.FLUID) {
            if (!(f instanceof AttributesFluid1182)) continue;
            try {
                if (f.getFluidType() instanceof LegacyFluidType1182 t) register(e, f, t);
            } catch (RuntimeException | LinkageError ex) {
                LOG.warn("1.18.2 fluid attributes: no fluid type for {}: {}", BuiltInRegistries.FLUID.getKey(f), ex.toString());
            }
        }
        LOG.info("1.18.2 fluid attributes: {} fluid types registered", REGISTERED.size());
    }

    private static void register(RegisterEvent e, Fluid fluid, LegacyFluidType1182 type) {
        if (REGISTERED.contains(type)) return;
        ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
        if (id == null || fluid == Fluids.EMPTY || NeoForgeRegistries.FLUID_TYPES.containsKey(id)) return;
        e.register(NeoForgeRegistries.Keys.FLUID_TYPES, id, () -> type);
        REGISTERED.add(type);
    }
}
