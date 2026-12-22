package org.kylepitcock.legacyconnector.v1_13_2.migrate;

import net.minecraft.client.model.EntityModel;
import net.minecraft.world.entity.Entity;
import org.kylepitcock.legacyconnector.v1_14_4.migrate.Model1144;

/** 1.13's {@code setRotationAngles(6 floats, entity)}: 1.14 put the entity first. An override is bridged to 1.14's shape, which the 1.14.4 stage carries on. Client only. */
public final class Model1132 {
    private Model1132() {}

    public static void superSetupAnim(Object model, float limbSwing, float amount, float age, float headYaw, float headPitch, float scale, Entity entity) {
        Model1144.superSetupAnim(model, entity, limbSwing, amount, age, headYaw, headPitch, scale);
    }

    public static void callSetupAnim(EntityModel<?> model, float limbSwing, float amount, float age, float headYaw, float headPitch, float scale, Entity entity) {
        Model1144.callSetupAnim(model, entity, limbSwing, amount, age, headYaw, headPitch, scale);
    }
}
