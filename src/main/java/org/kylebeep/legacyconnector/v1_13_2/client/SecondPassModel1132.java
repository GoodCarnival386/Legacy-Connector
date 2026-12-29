package org.kylebeep.legacyconnector.v1_13_2.client;

import net.minecraft.world.entity.Entity;

/** 1.13's {@code IMultipassModel}: a model with a part drawn after all entities (a boat's inside, which hides the water). Its renderer calls it itself. */
public interface SecondPassModel1132 {
    void renderSecondPass(Entity entity, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch, float scale);
}
