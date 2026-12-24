package org.kylebeep.legacyconnector.v1_20_1.client;

import com.google.common.collect.MapMaker;
import com.google.gson.JsonElement;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;

/**
 * The normal of a baked model face as Forge 1.20.1 wrote it: that of the face's direction ({@code ForgeHooksClient.fillNormal}), unless the face says
 * {@code "forge_data": {"calculate_normals": true}}. (Forge's client option {@code calculateAllNormals}, off by default, has no counterpart.) NeoForge 1.21.1
 * calculates the true normal of every face, as Forge 1.16.5 to 1.19.2 did, so an element turned by 45 degrees took other light in a slot, in the hand and
 * on the ground than in 1.20.1. Applies to the models of 1.20.1 mods only.
 */
public final class FaceNormals1201 {
    private FaceNormals1201() {}

    private static final ThreadLocal<Boolean> BY_DIRECTION = new ThreadLocal<>();
    private static final Map<String, Boolean> OWNERS = new ConcurrentHashMap<>();
    /** Face data read with {@code calculate_normals}, which 1.21.1's record has no field for (weak, by identity). */
    private static final Set<ExtraFaceData> CALCULATED = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());

    /** Begins the bake of the model {@code name}; an unnamed one (a part inside another model) belongs to the model around it. Answers what {@link #end} restores. */
    public static Boolean begin(String name) {
        Boolean outer = BY_DIRECTION.get();
        int colon = name == null ? -1 : name.indexOf(':');
        if (colon > 0) BY_DIRECTION.set(OWNERS.computeIfAbsent(name.substring(0, colon), FaceNormals1201::from1201));
        return outer;
    }

    public static void end(Boolean outer) {
        if (outer == null) BY_DIRECTION.remove();
        else BY_DIRECTION.set(outer);
    }

    private static boolean from1201(String modId) {
        return Forge1201Runtime.modIds().contains(modId) && "1.20.1".equals(Forge1201Runtime.sourceVersion(modId));
    }

    /** Remembers {@code data}, just read from {@code json}, when it asks for calculated normals. */
    public static void read(JsonElement json, ExtraFaceData data) {
        if (json != null && json.isJsonObject() && json.getAsJsonObject().get("calculate_normals") instanceof com.google.gson.JsonPrimitive p && p.isBoolean() && p.getAsBoolean())
            CALCULATED.add(data);
    }

    /** Whether the face being baked with {@code data} has the normal of its direction. */
    public static boolean byDirection(ExtraFaceData data) {
        return Boolean.TRUE.equals(BY_DIRECTION.get()) && !CALCULATED.contains(data);
    }

    /** {@code fillNormal(faceData, facing, false)} of Forge 1.20.1 (47.4.0). */
    public static void fill(int[] vertices, Direction facing) {
        Vec3i n = facing.getNormal();
        int packed = (n.getX() * 127 & 255) | (n.getY() * 127 & 255) << 8 | (n.getZ() * 127 & 255) << 16;
        for (int i = 0; i < 4; i++) vertices[i * 8 + 7] = packed;
    }
}
