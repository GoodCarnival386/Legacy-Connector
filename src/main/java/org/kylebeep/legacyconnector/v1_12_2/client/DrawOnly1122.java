package org.kylebeep.legacyconnector.v1_12_2.client;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityAgeable;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFallingBlock;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityXPOrb;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySlime;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityVex;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractChestHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.kylebeep.legacyconnector.client.DrawOnlyEntities;
import org.kylebeep.legacyconnector.core.LimbSwing;
import org.kylebeep.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.VanillaEntities1122;
import org.kylebeep.legacyconnector.v1_12_2.entity.VanillaFields1122;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;
import org.kylebeep.legacyconnector.v1_7_10.entity.ModernAccess;

/**
 * Vanilla 1.12.2 entities made without a world that the layer has no port of their renderer for, drawn
 * through an entity of the game that shows what the legacy one holds ({@link DrawOnlyEntities}).
 */
public final class DrawOnly1122 {
    private DrawOnly1122() {}

    /**
     * Whether the game's renderer should draw an entity of exactly the vanilla class {@code cls} rather than the port found for it, which is that of
     * {@code portClass}, a superclass: the port draws the superclass (a cow for a mooshroom, a zombie for a pig zombie).
     */
    public static boolean betterThanPort(Class<?> cls, Class<?> portClass) {
        EntityType<?> type = VanillaEntities1122.mcc$modernTypeOf(cls);
        if (type == null || cls == portClass) return false;
        if (portClass == null) return true;
        EntityType<?> port = VanillaEntities1122.mcc$modernTypeOf(portClass);
        // a port of an abstract class serves its subclasses; the skeletons' has one texture
        return port != null || type == EntityType.STRAY || type == EntityType.WITHER_SKELETON;
    }

    /** The entity to draw the legacy one with, or null (a mod's class, or no level open). */
    public static net.minecraft.world.entity.Entity of(Entity legacy) {
        var e = DrawOnlyEntities.of(legacy, VanillaEntities1122.mcc$modernTypeOf(legacy.getClass()));
        if (e != null) show(e, legacy);
        return e;
    }

    /**
     * Draws a mob as the game's own of {@code type} at the origin of the current matrix, without shadow, name and leash; false when no level is open. Two of the
     * game's renderers have a scale of their own that the 1.12 renderer gave through its matrix: it is taken back.
     */
    public static boolean standIn(EntityLivingBase legacy, EntityType<?> type, float yaw, float partialTicks) {
        var pose = RenderContext.pose();
        var buffers = RenderContext.buffers();
        if (pose == null || buffers == null || !(DrawOnlyEntities.of(legacy, type) instanceof LivingEntity e)) return false;
        show(e, legacy);
        LimbSwing.swing(e, EntityLivingBase.mcc$get$limbSwing(legacy));
        LimbSwing.amount(e, EntityLivingBase.mcc$get$limbSwingAmount(legacy));
        LimbSwing.prevAmount(e, EntityLivingBase.mcc$get$prevLimbSwingAmount(legacy));
        e.hurtTime = EntityLivingBase.mcc$get$hurtTime(legacy);
        e.deathTime = EntityLivingBase.mcc$get$deathTime(legacy);
        e.attackAnim = e.oAttackAnim = legacy.getSwingProgress(partialTicks);
        e.setInvisible(legacy.isInvisible());
        if (e instanceof net.minecraft.world.entity.monster.Vex v && legacy instanceof EntityVex l) {
            v.setIsCharging(l.isCharging());
            v.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Stacks1122.toModern(l.getHeldItemMainhand()));
            v.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, Stacks1122.toModern(l.getHeldItemOffhand()));
        }
        if (e instanceof net.minecraft.world.entity.animal.horse.AbstractHorse h && legacy instanceof AbstractHorse l) horse(h, l);
        boolean glows = type == EntityType.VEX;
        float back = type == EntityType.DONKEY ? 1.0F / 0.87F : type == EntityType.MULE ? 1.0F / 0.92F : 1.0F;
        pose.pushPose();
        try {
            pose.scale(back, back, back);
            Minecraft.getInstance().getEntityRenderDispatcher().getRenderer((LivingEntity) e).render(e, yaw, partialTicks, pose, buffers,
                    glows ? net.minecraft.client.renderer.LightTexture.FULL_BRIGHT : RenderContext.vertexLight());
        } catch (RuntimeException x) {
            RenderErrors1122.report("drawing " + legacy.getClass().getName() + " as the game's " + type, x);
        } finally {
            pose.popPose();
        }
        return true;
    }

    private static void horse(net.minecraft.world.entity.animal.horse.AbstractHorse e, AbstractHorse legacy) {
        VanillaFields1122.HORSE_HEAD_LEAN.set(e, AbstractHorse.mcc$get$headLean(legacy));
        VanillaFields1122.HORSE_PREV_HEAD_LEAN.set(e, AbstractHorse.mcc$get$prevHeadLean(legacy));
        VanillaFields1122.HORSE_REARING_AMOUNT.set(e, AbstractHorse.mcc$get$rearingAmount(legacy));
        VanillaFields1122.HORSE_PREV_REARING_AMOUNT.set(e, AbstractHorse.mcc$get$prevRearingAmount(legacy));
        VanillaFields1122.HORSE_MOUTH_OPENNESS.set(e, AbstractHorse.mcc$get$mouthOpenness(legacy));
        VanillaFields1122.HORSE_PREV_MOUTH_OPENNESS.set(e, AbstractHorse.mcc$get$prevMouthOpenness(legacy));
        e.tailCounter = AbstractHorse.mcc$get$tailCounter(legacy);
        ModernAccess.setHorseSaddled(e, legacy.isHorseSaddled());
        if (e instanceof net.minecraft.world.entity.animal.horse.AbstractChestedHorse c) c.setChest(legacy instanceof AbstractChestHorse l && l.hasChest());
        if (e instanceof net.minecraft.world.entity.animal.horse.Horse h && legacy instanceof EntityHorse l) {
            if (EntityBridge1122.wrap(h) instanceof EntityHorse view) view.setHorseVariant(l.getHorseVariant());
            h.setBodyArmorItem(new net.minecraft.world.item.ItemStack(switch (l.getHorseArmorType()) {
                case IRON -> net.minecraft.world.item.Items.IRON_HORSE_ARMOR;
                case GOLD -> net.minecraft.world.item.Items.GOLDEN_HORSE_ARMOR;
                case DIAMOND -> net.minecraft.world.item.Items.DIAMOND_HORSE_ARMOR;
                default -> net.minecraft.world.item.Items.AIR;
            }));
        }
    }

    private static void show(net.minecraft.world.entity.Entity e, Entity legacy) {
        DrawOnlyEntities.place(e, Entity.mcc$get$posX(legacy), Entity.mcc$get$posY(legacy), Entity.mcc$get$posZ(legacy), Entity.mcc$get$rotationYaw(legacy),
                Entity.mcc$get$prevRotationYaw(legacy), Entity.mcc$get$rotationPitch(legacy), Entity.mcc$get$prevRotationPitch(legacy), Entity.mcc$get$ticksExisted(legacy));
        if (e instanceof LivingEntity l && legacy instanceof EntityLivingBase b) {
            DrawOnlyEntities.turn(l, EntityLivingBase.mcc$get$rotationYawHead(b), EntityLivingBase.mcc$get$prevRotationYawHead(b),
                    EntityLivingBase.mcc$get$renderYawOffset(b), EntityLivingBase.mcc$get$prevRenderYawOffset(b));
        }
        if (e instanceof AgeableMob a && legacy instanceof EntityAgeable l && a.isBaby() != l.isChild()) a.setBaby(l.isChild());
        if (e instanceof Zombie z && legacy instanceof EntityZombie l && z.isBaby() != l.isChild()) z.setBaby(l.isChild());
        if (e instanceof Slime s && legacy instanceof EntitySlime l && s.getSize() != l.getSlimeSize()) s.setSize(l.getSlimeSize(), false);
        if (e instanceof Rabbit r && legacy instanceof EntityRabbit l) r.setVariant(Rabbit.Variant.byId(l.getRabbitType()));
        if (e instanceof EndCrystal c && legacy instanceof EntityEnderCrystal l) c.setShowBottom(l.shouldShowBottom());
        if (e instanceof ThrownPotion p && legacy instanceof EntityPotion l && l.getPotion() != null) p.setItem(Stacks1122.toModern(l.getPotion()));
        if (e instanceof FallingBlockEntity f && legacy instanceof EntityFallingBlock l && l.getBlock() != null) {
            ModernAccess.setFallingBlockState(f, StatesBridge1122.toModern(l.getBlock()));
        }
        if (e instanceof net.minecraft.world.entity.ExperienceOrb o && legacy instanceof EntityXPOrb l && o.getValue() != l.getXpValue()
                && EntityBridge1122.wrap(o) instanceof EntityXPOrb view) {
            EntityXPOrb.mcc$set$xpValue(view, l.getXpValue());
        }
    }
}
