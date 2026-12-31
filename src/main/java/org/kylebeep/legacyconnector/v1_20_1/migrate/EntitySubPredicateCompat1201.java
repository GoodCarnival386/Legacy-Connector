package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.lang.invoke.MethodHandle;
import net.minecraft.advancements.critereon.EntitySubPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** 1.20.1's {@code EntitySubPredicate.type()} and {@code serializeCustomData()}; 1.21.1 has {@code codec()} alone. A class's own method is asked first. */
public final class EntitySubPredicateCompat1201 {
    private EntitySubPredicateCompat1201() {}

    private static MethodHandle own(Object predicate, String name, Class<?> returns) {
        OwnMethods1201.Own own = OwnMethods1201.nearest(predicate.getClass(), OwnMethods1201::belowTheGame, name, returns);
        return own == null ? null : own.handle();
    }

    public static LegacyEntitySubPredicate1201.Type type(EntitySubPredicate predicate) {
        MethodHandle own = own(predicate, "type", LegacyEntitySubPredicate1201.Type.class);
        if (own != null) return (LegacyEntitySubPredicate1201.Type) OwnMethods1201.invoke(own, predicate);
        ResourceLocation id = BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE.getKey(predicate.codec());
        if (id == null) return null;
        return LegacyEntitySubPredicate1201.Types.TYPES.get(id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? id.getPath() : id.toString());
    }

    @SuppressWarnings("unchecked")
    public static JsonObject serializeCustomData(EntitySubPredicate predicate) {
        MethodHandle own = own(predicate, "serializeCustomData", JsonObject.class);
        if (own != null) return (JsonObject) OwnMethods1201.invoke(own, predicate);
        MapCodec<EntitySubPredicate> codec = (MapCodec<EntitySubPredicate>) predicate.codec();
        return codec.codec().encodeStart(MigrateContext.registries().createSerializationContext(JsonOps.INSTANCE), predicate).getOrThrow().getAsJsonObject();
    }
}
