package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBox;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelHorse;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelRenderer;
import testmod1710.Animals1710;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The horse model of 1.7.10: boxes and pose as in the original class. */
class HorseModel1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static ModelRenderer part(ModelHorse model, String name) throws ReflectiveOperationException {
        var field = ModelHorse.class.getDeclaredField(name);
        field.setAccessible(true);
        return (ModelRenderer) field.get(model);
    }

    @Test
    void theNeckReachesFromTheBodyIntoTheHead() throws ReflectiveOperationException {
        var neck = (ModelBox) part(new ModelHorse(), "neck").cubeList.get(0);
        assertEquals(-9.8F, neck.posY1);
        assertEquals(4.2F, neck.posY2, 1.0E-4F);
    }

    @Test
    void aStandingHorse() throws ReflectiveOperationException {
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        var model = new ModelHorse();
        model.setLivingAnimations(horse, 0.0F, 0.0F, 0.0F);
        assertEquals(0.5235988F, part(model, "head").rotateAngleX, 1.0E-5F);
        assertEquals(0.02F, part(model, "mouthTop").rotationPointY, 1.0E-5F);
        assertEquals(0.02F, part(model, "mouthTop").rotationPointZ, 1.0E-5F);
        assertEquals(-1.3089F, part(model, "tailBase").rotateAngleX, 1.0E-5F);
        assertEquals(-1.5707F, part(model, "tailTip").rotateAngleX, 1.0E-5F);
        assertEquals(16.0F, part(model, "backLeftHoof").rotationPointY, 1.0E-4F);
        assertEquals(11.0F, part(model, "backLeftHoof").rotationPointZ, 1.0E-4F);
    }

    /** A leg on its way forward bends: the shin turns further than the thigh, and the stirrup straps swing along. */
    @Test
    void aWalkingHorseBendsItsLegs() throws ReflectiveOperationException {
        var horse = HostedMob1710.of(Animals1710.Horse.class);
        horse.setHorseSaddled(true);
        var model = new ModelHorse();
        model.setLivingAnimations(horse, (float) Math.PI / 0.6662F, 1.0F, 0.0F);
        assertEquals(0.8F, part(model, "frontLeftLeg").rotateAngleX, 1.0E-3F);
        assertEquals(1.3F, part(model, "frontLeftShin").rotateAngleX, 1.0E-3F);
        assertEquals(-0.8F, part(model, "frontRightShin").rotateAngleX, 1.0E-3F);
        assertEquals(-1.0F, part(model, "backLeftShin").rotateAngleX, 1.0E-3F);
        assertEquals(-8.0F + 7.0F * (float) Math.sin(0.8), part(model, "frontLeftHoof").rotationPointZ, 1.0E-2F);
        assertEquals(0.8F / 3.0F, part(model, "horseLeftSaddleRope").rotateAngleX, 1.0E-3F);
        assertEquals(2.0F, part(model, "horseLeftSaddleRope").rotationPointY, 1.0E-5F);
    }
}
