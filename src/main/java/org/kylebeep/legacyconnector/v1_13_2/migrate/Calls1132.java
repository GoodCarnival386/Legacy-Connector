package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyLootContextBuilder1192;

/** Calls of 1.13.2 mods that 1.14 dropped or changed, each as the 1.13.2 method answered it. */
public final class Calls1132 {
    private Calls1132() {}

    // ------------------------------------------------------------------ levels

    /** {@code worldInfo.func_202836_i()}: the dimension in the save's own player tag, which a client never had: 0 there. The tag is not part of the level data any more. */
    public static int playerDimension(LevelData data) {
        return 0;
    }

    /** {@code AnvilChunkLoader.readWorldEntityPos(tag, world, x, y, z, spawn)}: the entity and its riders, every one put at the place; null when it could not be added. */
    public static Entity readEntity(CompoundTag tag, Level level, double x, double y, double z, boolean spawn) {
        return EntityType.loadEntityRecursive(tag, level, entity -> {
            entity.moveTo(x, y, z, entity.getYRot(), entity.getXRot());
            return spawn && !World1132.addEntity(level, entity) ? null : entity;
        });
    }

    /** {@code worldServer.getEntityTracker()}. */
    public static Tracker1132 tracker(ServerLevel level) {
        return new Tracker1132(level);
    }

    /** {@code blockChest.getContainer(state, world, pos, evenIfBlocked)}: one or both halves; null without a chest there, or one that cannot be opened. */
    public static Container chest(Object block, BlockState state, Level level, BlockPos pos, boolean evenIfBlocked) {
        return net.minecraft.world.level.block.ChestBlock.getContainer((net.minecraft.world.level.block.ChestBlock) block, state, level, pos, evenIfBlocked);
    }

    // ------------------------------------------------------------------ entities

    /** {@code capabilities.setFlySpeed}'s value was handed over as a double. */
    public static void setFlyingSpeed(Abilities abilities, double speed) {
        abilities.setFlyingSpeed((float) speed);
    }

    /** {@code ocelot.isSitting()}: the tamed ones, which sat, are cats since 1.14; an ocelot never does. */
    public static boolean ocelotSits(net.minecraft.world.entity.animal.Ocelot ocelot) {
        return false;
    }

    public static EntityType<net.minecraft.world.entity.animal.horse.Mule> mule() {
        return EntityType.MULE;
    }

    public static EntityType<net.minecraft.world.entity.item.FallingBlockEntity> fallingBlock() {
        return EntityType.FALLING_BLOCK;
    }

    /** {@code new EntityPotion(world, thrower, stack)}. */
    public static ThrownPotion potion(Level level, LivingEntity thrower, ItemStack stack) {
        ThrownPotion potion = new ThrownPotion(level, thrower);
        potion.setItem(stack);
        return potion;
    }

    // ------------------------------------------------------------------ recipes and trades

    /** {@code TileEntityFurnace.isBurning(inventory)}: its first field, the ticks left to burn. */
    public static boolean isBurning(Container furnace) {
        return Menus1132.getField(furnace, 0) > 0;
    }

    /** {@code new MerchantRecipe(first, second, sold)}: seven uses; a trade taught a villager nothing before 1.14. */
    public static int sevenUses() {
        return 7;
    }

    public static int noExperience() {
        return 0;
    }

    public static float noMultiplier() {
        return 0.0F;
    }

    /** {@code Tags.Items.GEMS_QUARRTZ}, as Forge 25 spelled it until 25.0.223 had it right. */
    public static org.kylebeep.legacyconnector.v1_17_1.migrate.Tag1171<?> quartzGems() {
        return org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyTagWrapper1152.forgeItemField("GEMS_QUARTZ");
    }

    // ------------------------------------------------------------------ loot

    /** The random a mod's own condition is asked with: the context's. */
    public static Random random(Object context) {
        return Loot1132.random((LootContext) context);
    }

    public static LootContext context(Object context) {
        return (LootContext) context;
    }

    /** {@code LootConditionManager.testAllConditions(conditions, random, context)}: none at all is a yes. */
    public static boolean testConditions(LootItemCondition[] conditions, Random random, LootContext context) {
        if (conditions == null) return true;
        for (LootItemCondition condition : conditions) if (!condition.test(context)) return false;
        return true;
    }

    /** {@code context.getKiller()}: who stands behind the damage. */
    public static Entity killer(LootContext context) {
        DamageSource source = context.getParamOrNull(LootContextParams.DAMAGE_SOURCE);
        return source == null ? null : source.getEntity();
    }

    /** {@code builder.withDamageSource(source)}. */
    public static LegacyLootContextBuilder1192 withDamage(LegacyLootContextBuilder1192 builder, DamageSource source) {
        return builder.withOptionalParameter(LootContextParams.DAMAGE_SOURCE, source);
    }

    // ------------------------------------------------------------------ client

    /** The pitch a name plate is turned by: the other way round for the view from the front. */
    public static float facingPitch(float pitch, boolean fromTheFront) {
        return fromTheFront ? -pitch : pitch;
    }

    /** {@code GameRenderer.drawNameplate(font, text, x, y, z, yOffset, yaw, pitch, fromTheFront, sneaking)}. */
    public static void nameTag(net.minecraft.client.gui.Font font, String text, float x, float y, float z, int yOffset, float yaw, float pitch, boolean fromTheFront,
            boolean sneaking) {
        org.kylebeep.legacyconnector.v1_14_4.migrate.Renderers1144.nameTag(font, text, x, y, z, yOffset, yaw, facingPitch(pitch, fromTheFront), sneaking);
    }

    /** {@code window.getScaleFactor(guiScale)} asked the game itself whether its font is the unicode one, which needs an even scale. */
    public static boolean unicodeFont() {
        return net.minecraft.client.Minecraft.getInstance().isEnforceUnicode();
    }

    /** Forge 25's {@code tileEntity.shouldRenderInPass(pass)}: drawn in the first pass only. */
    public static boolean firstPass(net.minecraft.world.level.block.entity.BlockEntity entity, int pass) {
        return pass == 0;
    }

    /** {@code level.getSaveHandler()} of a level held as {@code IWorld}. */
    public static org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelStorage1152 levelStorage(net.minecraft.world.level.LevelAccessor accessor) {
        return org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyLevelStorage1152.of(accessor instanceof net.minecraft.world.level.Level level ? level
                : org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152.level(accessor));
    }
}
