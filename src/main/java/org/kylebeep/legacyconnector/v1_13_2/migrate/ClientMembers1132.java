package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** The client members of {@link Members1132}, apart so that a dedicated server never loads their types. */
public final class ClientMembers1132 {
    private ClientMembers1132() {}

    /** {@code minecraft.refreshResources()}: the reload runs on its own. */
    public static void reloadResources(Minecraft minecraft) {
        minecraft.reloadResourcePacks();
    }

    /** {@code humanoidModel.copyModelAngles(from, to)}. */
    public static void copyAngles(Object model, ModelPart from, ModelPart to) {
        to.copyFrom(from);
    }

    /** {@code model.setModelAttributes(other)}: takes over the other model's swing, riding and age state. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void copyAttributes(EntityModel model, EntityModel other) {
        other.copyPropertiesTo(model);
    }
}
