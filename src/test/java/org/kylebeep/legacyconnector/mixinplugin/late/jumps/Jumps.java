package org.kylebeep.legacyconnector.mixinplugin.late.jumps;

import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodGetters1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylebeep.legacyconnector.v1_7_10.bridge.HookedPlace;

/** Runs in a JVM of its own on the game's classes with the layer's mixins; prints how fast each goes up. */
public final class Jumps {
    private Jumps() {}

    /** The 1.12.2 view of a mob after the coremod: the getter of its base class answers 1. */
    public static class Changed extends legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving {
        Changed() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public float getJumpUpwardsMotion() {
            return 1.0F;
        }
    }

    public static class AMob extends Pig {
        AMob() {
            super(null, null);
        }

        float asked() {
            return getJumpPower();
        }

        @Override
        public double getAttributeValue(Holder<Attribute> attribute) {
            return 0.42F;
        }

        @Override
        protected float getBlockJumpFactor() {
            return 1;
        }

        @Override
        public boolean hasEffect(Holder<MobEffect> effect) {
            return false;
        }

        @Override
        public boolean isSprinting() {
            return false;
        }

        @Override
        public boolean canBeSeenByAnyone() {
            return false;
        }

        @Override
        public double getVisibilityPercent(Entity looking) {
            return 1;
        }
    }

    public static class ASlime extends Slime {
        ASlime() {
            super(null, null);
        }

        @Override
        public double getAttributeValue(Holder<Attribute> attribute) {
            return 0.42F;
        }

        @Override
        protected float getBlockJumpFactor() {
            return 1;
        }

        @Override
        public boolean hasEffect(Holder<MobEffect> effect) {
            return false;
        }
    }

    public static class AMagmaCube extends MagmaCube {
        AMagmaCube() {
            super(null, null);
        }

        @Override
        public int getSize() {
            return 2;
        }

        @Override
        public double getAttributeValue(Holder<Attribute> attribute) {
            return 0.42F;
        }

        @Override
        protected float getBlockJumpFactor() {
            return 1;
        }

        @Override
        public boolean hasEffect(Holder<MobEffect> effect) {
            return false;
        }
    }

    public static class AHorse extends Horse {
        AHorse() {
            super(null, null);
        }

        void ridden() {
            executeRidersJump(0.5F, Vec3.ZERO);
        }

        @Override
        public double getAttributeValue(Holder<Attribute> attribute) {
            return 0.42F;
        }

        @Override
        protected float getBlockJumpFactor() {
            return 1;
        }

        @Override
        public boolean hasEffect(Holder<MobEffect> effect) {
            return false;
        }
    }

    public static class Someone extends Player {
        Someone() {
            super(null, BlockPos.ZERO, 0, null);
        }

        @Override
        public double getAttributeValue(Holder<Attribute> attribute) {
            return 0.42F;
        }

        @Override
        protected float getBlockJumpFactor() {
            return 1;
        }

        @Override
        public boolean hasEffect(Holder<MobEffect> effect) {
            return false;
        }

        @Override
        public boolean isSprinting() {
            return false;
        }

        @Override
        public void awardStat(net.minecraft.resources.ResourceLocation stat, int by) {}

        @Override
        public void causeFoodExhaustion(float by) {}

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }

    public static class Hooks {
        public static boolean yes() {
            return true;
        }
    }

    private static <T extends LivingEntity> T made(Class<T> type, double x) throws ReflectiveOperationException {
        T mob = Allocated.of(type);
        Allocated.set(mob, Entity.class, "deltaMovement", Vec3.ZERO);
        Allocated.set(mob, Entity.class, "position", new Vec3(x, 0, 0));
        var view = Allocated.of(Changed.class);
        Allocated.set(view, legacyconnector.v1_12_2.net.minecraft.entity.Entity.class, "mcc$entity", mob);
        var remember = EntityBridge1122.class.getDeclaredMethod("remember", Entity.class, legacyconnector.v1_12_2.net.minecraft.entity.Entity.class);
        remember.setAccessible(true);
        remember.invoke(null, mob, view);
        return mob;
    }

    private static void up(String name, LivingEntity mob) {
        System.out.println("HIT " + name + "=" + String.format(Locale.ROOT, "%.2f", mob.getDeltaMovement().y));
    }

    @SuppressWarnings("unchecked")
    public static void run() throws Exception {
        GameForTests.entities();
        NeoForge.EVENT_BUS.start();
        var changed = CoremodGetters1122.Getter.class.getDeclaredField("changed");
        changed.setAccessible(true);
        ((Set<String>) changed.get(CoremodGetters1122.JUMP)).add(Changed.class.getName());
        Allocated.set(CoremodGetters1122.JUMP, CoremodGetters1122.Getter.class, "any", true);

        AMob mob = made(AMob.class, 0);
        mob.jumpFromGround();
        up("mob", mob);
        System.out.println("HIT asked=" + String.format(Locale.ROOT, "%.2f", mob.asked())); // by another than the jump
        Someone player = made(Someone.class, 0);
        player.jumpFromGround();
        up("player", player);
        ASlime slime = made(ASlime.class, 0);
        slime.jumpFromGround();
        up("slime", slime);
        AMagmaCube magma = made(AMagmaCube.class, 0);
        magma.jumpFromGround();
        up("magma", magma);
        AHorse horse = made(AHorse.class, 0);
        horse.ridden();
        up("horse", horse);

        TargetingConditions looks = TargetingConditions.forCombat().range(10);
        AMob near = made(AMob.class, 3), far = made(AMob.class, 20);
        for (String[] t : new String[][] {{"goes on", "answers:false:1"}, {"hidden", "answers:true:0"}, {"near", "answers:true:1"}, {"far", "answers:true:1"}}) {
            HookedPlace.with("1.12.2", CoremodSites1122.TARGET_HIDDEN, Hooks.class, "yes", "()Z", t[1],
                    () -> System.out.println("HIT target " + t[0] + "=" + looks.test(mob, t[0].equals("far") ? far : near)));
        }
    }
}
