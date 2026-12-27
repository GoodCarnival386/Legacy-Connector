package legacyconnector.v1_12_2.net.minecraft.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIronGolem;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityPolarBear;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityShulker;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitch;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityParrot;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySheep;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityWolf;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * A mod's own wolf, golem or bear is no modern Wolf, IronGolem or PolarBear: its model has to ask the mob itself how it stands, as 1.12.2's did.
 * The numbers are those of 1.12.2's classes.
 */
class MobPoses1122Test {
    private static final float PI = (float) Math.PI;

    /** A parrot reaches the game's registries: read before the game is up, they stay broken for every later test of the run. */
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A mob nobody put into a world: only what the model asks is answered. */
    private static <T extends Entity> T mob(Class<T> type) throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return type.cast(((sun.misc.Unsafe) f.get(null)).allocateInstance(type));
    }

    static class Wolf extends EntityWolf {
        Wolf() { super((World) null); }
        @Override public boolean isSitting() { return true; }
        @Override public boolean isAngry() { return true; }
        @Override public float getInterestedAngle(float partial) { return 0.25F; }
        @Override public float getShakeAngle(float partial, float offset) { return offset; }
    }

    static class Golem extends EntityIronGolem {
        int attack, rose;
        Golem() { super((World) null); }
        @Override public int getAttackTimer() { return attack; }
        @Override public int getHoldRoseTick() { return rose; }
    }

    static class Bear extends EntityPolarBear {
        Bear() { super((World) null); }
        @Override public float getStandingAnimationScale(float partial) { return 1.0F; }
    }

    static class Sheep extends EntitySheep {
        Sheep() { super((World) null); }
        @Override public float getHeadRotationPointY(float partial) { return 1.0F; }
        @Override public float getHeadRotationAngleX(float partial) { return 0.5F; }
    }

    static class Rabbit extends EntityRabbit {
        Rabbit() { super((World) null); }
        @Override public float getJumpCompletion(float partial) { return 0.5F; }
    }

    static class Ocelot extends EntityOcelot {
        Ocelot() { super((World) null); }
        @Override public boolean isSitting() { return true; }
    }

    static class Zombie extends EntityZombie {
        boolean raised;
        Zombie() { super((World) null); }
        @Override public boolean isArmsRaised() { return raised; }
    }

    static class Parrot extends EntityParrot {
        boolean party, sits, flies;
        Parrot() { super((World) null); }
        @Override public boolean isPartying() { return party; }
        @Override public boolean isSitting() { return sits; }
        @Override public boolean isFlying() { return flies; }
    }

    static class Shulker extends EntityShulker {
        float peek;
        Shulker() { super((World) null); }
        @Override public float getClientPeekAmount(float partial) { return peek; }
    }

    static class Witch extends EntityWitch {
        Witch() { super((World) null); }
        @Override public int getEntityId() { return 7; }
    }

    static class Stand extends legacyconnector.v1_12_2.net.minecraft.entity.item.EntityArmorStand {
        Stand() { super((World) null); }
        @Override public boolean isSneaking() { return true; }
    }

    static class Dragon extends legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon {
        Dragon() { super((World) null); }
    }

    static class Cub extends EntityPolarBear {
        boolean child;
        Cub() { super((World) null); }
        @Override public boolean isChild() { return child; }
        @Override public float getRenderSizeModifier() { return 1.5F; }
    }

    @Test
    void anEntityThatSneaksIsLoweredWhole() throws Exception {
        org.junit.jupiter.api.Assertions.assertTrue(org.kylebeep.legacyconnector.v1_12_2.client.EntityPose1122.sneaking(mob(Stand.class)));
        org.junit.jupiter.api.Assertions.assertFalse(org.kylebeep.legacyconnector.v1_12_2.client.EntityPose1122.sneaking(mob(Cub.class)));
    }

    @Test
    void aModsDragonHoversUntilToldOtherwise() throws Exception {
        var dragon = mob(Dragon.class);
        var data = Entity.class.getDeclaredField("dataManager");
        data.setAccessible(true);
        data.set(dragon, new legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager(dragon));
        ((legacyconnector.v1_12_2.net.minecraft.network.datasync.EntityDataManager) data.get(dragon))
                .register(legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon.PHASE, 10);
        double[] body = {0.0D, 3.0D}, neck = {0.0D, 5.0D};
        assertEquals(4.0F, dragon.getHeadPartYOffset(4, body, neck), 1e-5F, "hovering, the neck hangs down evenly");
        dragon.getPhaseManager().setPhase(legacyconnector.v1_12_2.net.minecraft.entity.boss.dragon.phase.PhaseList.HOLDING_PATTERN);
        assertEquals(2.0F, dragon.getHeadPartYOffset(4, body, neck), 1e-5F, "in flight it follows the path");
        assertEquals(0.0F, dragon.getHeadPartYOffset(6, body, neck), 1e-5F);
    }

    @Test
    void aShadowGrowsWithTheMobAndIsHalvedForAYoungOne() throws Exception {
        var renderer = mobRenderer();
        var cub = mob(Cub.class);
        assertEquals(1.05F, renderer.mcc$shadowSize(cub), 1e-5F);
        cub.child = true;
        assertEquals(0.525F, renderer.mcc$shadowSize(cub), 1e-5F);
        assertEquals(0.7F, renderer.mcc$shadowSize(null), 1e-5F);
    }

    private static legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render<?> mobRenderer() throws ReflectiveOperationException {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var type = legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPolarBear.class;
        var renderer = (legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render<?>) ((sun.misc.Unsafe) f.get(null)).allocateInstance(type);
        var size = legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.Render.class.getDeclaredField("shadowSize");
        size.setAccessible(true);
        size.setFloat(renderer, 0.7F);
        return renderer;
    }

    @Test
    void aWolfSitsAndShakesItself() throws Exception {
        var model = new ModelWolf();
        model.setLivingAnimations(mob(Wolf.class), 1.0F, 1.0F, 0.0F);
        assertEquals(PI / 4F, model.wolfBody.rotateAngleX, 1e-5F);
        assertEquals(0.0F, model.wolfTail.rotateAngleY, 1e-5F);
        assertEquals(0.25F, model.wolfHeadMain.rotateAngleZ, 1e-5F);
        assertEquals(-0.16F, model.wolfBody.rotateAngleZ, 1e-5F);
    }

    @Test
    void aGolemStrikesAndOffersAFlower() throws Exception {
        var model = new ModelIronGolem();
        var golem = mob(Golem.class);
        golem.attack = 10;
        model.setLivingAnimations(golem, 0.0F, 0.0F, 0.0F);
        assertEquals(-0.5F, model.ironGolemRightArm.rotateAngleX, 1e-5F);
        golem.attack = 0;
        golem.rose = 70;
        model.setLivingAnimations(golem, 0.0F, 0.0F, 0.0F);
        assertEquals(-0.775F, model.ironGolemRightArm.rotateAngleX, 1e-5F);
    }

    @Test
    void aBearRearsUp() throws Exception {
        var model = new ModelPolarBear();
        model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, mob(Bear.class));
        assertEquals(11.0F, model.body.rotationPointY, 1e-5F);
        assertEquals(-12.0F, model.head.rotationPointY, 1e-5F);
    }

    @Test
    void aSheepGrazesARabbitHopsAnOcelotSitsAZombieReachesOut() throws Exception {
        var sheep = new ModelSheep2();
        sheep.setLivingAnimations(mob(Sheep.class), 0.0F, 0.0F, 0.0F);
        sheep.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, mob(Sheep.class));
        assertEquals(15.0F, sheep.head.rotationPointY, 1e-5F);
        assertEquals(0.5F, sheep.head.rotateAngleX, 1e-5F);

        var rabbit = new ModelRabbit();
        rabbit.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, mob(Rabbit.class));
        var foot = ModelRabbit.class.getDeclaredField("rabbitLeftFoot");
        foot.setAccessible(true);
        assertEquals(50.0F * PI / 180F, ((ModelRenderer) foot.get(rabbit)).rotateAngleX, 1e-3F);

        var ocelot = new ModelOcelot();
        ocelot.setLivingAnimations(mob(Ocelot.class), 0.0F, 0.0F, 0.0F);
        var body = ModelOcelot.class.getDeclaredField("ocelotBody");
        body.setAccessible(true);
        assertEquals(8.0F, ((ModelRenderer) body.get(ocelot)).rotationPointY, 1e-5F);

        var zombie = new ModelZombie();
        var mob = mob(Zombie.class);
        zombie.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, mob);
        assertEquals(-PI / 2.25F, zombie.bipedRightArm.rotateAngleX, 1e-5F);
        mob.raised = true;
        zombie.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, mob);
        assertEquals(-PI / 1.5F, zombie.bipedRightArm.rotateAngleX, 1e-5F);
    }

    @Test
    void aParrotSitsFliesAndDances() throws Exception {
        var model = new ModelParrot();
        var parrot = mob(Parrot.class);
        parrot.sits = true;
        model.setLivingAnimations(parrot, 0.0F, 0.0F, 0.0F);
        assertEquals(23.9F, model.legLeft.rotationPointY, 1e-4F);
        assertEquals(-0.0299F + PI / 2F, model.legLeft.rotateAngleX, 1e-4F);
        assertEquals(17.59F, model.head.rotationPointY, 1e-4F);
        parrot.party = true;
        model.setLivingAnimations(parrot, 0.0F, 0.0F, 0.0F);
        assertEquals(-0.34906584F, model.legLeft.rotateAngleZ, 1e-5F);
        parrot.party = parrot.sits = false;
        parrot.flies = true;
        model.setLivingAnimations(parrot, 0.0F, 0.0F, 0.0F);
        assertEquals(-0.0299F + PI * 2F / 9F, model.legLeft.rotateAngleX, 1e-4F);
        assertEquals(0.0F, model.legLeft.rotateAngleZ, 1e-5F);
    }

    @Test
    void aShulkerOpensItsLid() throws Exception {
        var model = new ModelShulker();
        var shulker = mob(Shulker.class);
        model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, shulker);
        assertEquals(24.0F, model.lid.rotationPointY, 1e-4F, "closed");
        assertEquals(0.0F, model.lid.rotateAngleY, 1e-5F);
        shulker.peek = 1.0F;
        model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, shulker);
        assertEquals(8.0F, model.lid.rotationPointY, 1e-4F, "wide open");
        assertEquals(16.0F * PI * 0.125F, model.lid.rotateAngleY, 1e-3F);
    }

    @Test
    void aWitchLiftsHerNoseToThePotion() throws Exception {
        var model = new ModelWitch(0.0F);
        var witch = mob(Witch.class);
        Entity.mcc$set$ticksExisted(witch, 20);
        model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, witch);
        assertEquals(Math.sin(1.4) * 4.5 * Math.PI / 180, model.villagerNose.rotateAngleX, 1e-3);
        assertNotEquals(0.0F, model.villagerNose.rotateAngleZ);
        model.holdingItem = true;
        model.setRotationAngles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0625F, witch);
        assertEquals(-0.9F, model.villagerNose.rotateAngleX, 1e-5F);
        assertEquals(0.1875F, model.villagerNose.offsetY, 1e-5F);
        assertEquals(-0.09375F, model.villagerNose.offsetZ, 1e-5F);
    }
}
