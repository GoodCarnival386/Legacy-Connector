package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyBlockAdapter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites.Site;

/**
 * More 1.7.10 coremod places on the modern game ({@link CoremodSites} holds the catalog's first part): block changes in a chunk, the
 * enderman's mask check, keeping the inventory on death, a potion effect being applied, lava setting fire. Values are legacy views.
 */
public final class CoremodSitesWorld {
    private CoremodSitesWorld() {}

    private static final Class<?> CHUNK = legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk.class;
    private static final Class<?> BLOCK = legacyconnector.v1_7_10.net.minecraft.block.Block.class;
    private static final Class<?> WORLD = legacyconnector.v1_7_10.net.minecraft.world.World.class;
    private static final Class<?> LIVING = legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase.class;
    private static final Class<?> PLAYER = legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer.class;
    private static final Class<?> EFFECT = legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect.class;
    private static final String SET_BLOCK = "net/minecraft/world/chunk/Chunk.func_150807_a(IIILnet/minecraft/block/Block;I)Z";
    private static final String SET_META = "net/minecraft/world/chunk/Chunk.func_76589_b(IIII)Z";

    /** Chunk.func_150807_a / setBlockMetadata, before the change. Values: chunk, x and z in the chunk, y, the new block, its metadata. */
    public static final Site SET_BLOCK_PRE = CoremodSites.site("block about to change in a chunk",
            new Class<?>[] {CHUNK, int.class, int.class, int.class, BLOCK, int.class},
            SET_BLOCK + "#after:iload 3", SET_META + "#after:aload 0");

    /** The same, after the change. Values: chunk, x and z in the chunk, y. */
    public static final Site SET_BLOCK_POST = CoremodSites.site("block changed in a chunk", new Class<?>[] {CHUNK, int.class, int.class, int.class},
            SET_BLOCK + "#after:putfield net/minecraft/world/chunk/Chunk.field_76643_l Z",
            SET_META + "#after:putfield net/minecraft/tileentity/TileEntity.field_145847_g I");

    /** EntityEnderman.shouldAttackPlayer, where it checks for a pumpkin: true when the player counts as masked. Values: player, enderman. */
    public static final Site ENDER_MASK = CoremodSites.site("enderman: the player is masked", new Class<?>[] {PLAYER, LIVING},
            "net/minecraft/entity/monster/EntityEnderman.func_70821_d(Lnet/minecraft/entity/player/EntityPlayer;)Z#replace:func_77973_b()Lnet/minecraft/item/Item;")
            .returns(boolean.class);

    /** EntityPlayerMP.onDeath, where it reads the keepInventory game rule: true keeps the inventory. Value: player. */
    public static final Site KEEP_INVENTORY = CoremodSites.site("player keeps the inventory on death", new Class<?>[] {PLAYER},
            "net/minecraft/entity/player/EntityPlayerMP.func_70645_a(Lnet/minecraft/util/DamageSource;)V#replace:func_82736_K()Lnet/minecraft/world/GameRules;")
            .returns(boolean.class);

    /** EntityLivingBase.addPotionEffect, first thing: the hook answers the effect to apply. Values: effect, entity. */
    public static final Site APPLY_EFFECT = CoremodSites.site("potion effect applied", new Class<?>[] {EFFECT, LIVING},
            "net/minecraft/entity/EntityLivingBase.func_70690_d(Lnet/minecraft/potion/PotionEffect;)V#after:aload 1");

    /** BlockStaticLiquid.isFlammable: whether lava sets the block at the position on fire. Values: the liquid, world, x, y, z. */
    public static final Site LAVA_FIRE = CoremodSites.site("lava sets a block on fire", new Class<?>[] {BLOCK, WORLD, int.class, int.class, int.class},
            "net/minecraft/block/BlockStaticLiquid.func_149817_o(Lnet/minecraft/world/World;III)Z#replace:func_147439_a(III)Lnet/minecraft/block/Block;")
            .returns(boolean.class);

    private static final String TICK = "#replace:func_149674_a(Lnet/minecraft/world/World;IIILjava/util/Random;)V";

    /** WorldServer's random block ticks: the hook stands in for the block's tick (DragonAPI's block-tick event). Values: block, world, x, y, z, random. */
    public static final Site RANDOM_TICK = CoremodSites.site("random block tick", new Class<?>[] {BLOCK, WORLD, int.class, int.class, int.class, java.util.Random.class},
            "net/minecraft/world/WorldServer.func_147456_g()V" + TICK).named("NATURAL");

    /** WorldServer's scheduled block ticks, the same (legacy blocks only: a modern block's scheduled tick is no legacy updateTick). */
    public static final Site SCHEDULED_TICK = CoremodSites.site("scheduled block tick", new Class<?>[] {BLOCK, WORLD, int.class, int.class, int.class, java.util.Random.class},
            "net/minecraft/world/WorldServer.func_72955_a(Z)Z" + TICK).named("SCHEDULED");

    /** EntityEnderman.attackEntityFrom, where it decides to dodge by teleporting (indirect hits): true dodges. Values: enderman, source, amount. */
    public static final Site ENDER_DODGE = CoremodSites.site("enderman dodges a hit by teleporting",
            new Class<?>[] {LIVING, legacyconnector.v1_7_10.net.minecraft.util.DamageSource.class, float.class},
            "net/minecraft/entity/monster/EntityEnderman.func_70097_a(Lnet/minecraft/util/DamageSource;F)Z#before:ifeq").returns(boolean.class);

    /** Initialises the class (the start report counts these places). */
    public static void touch() {}

    /** Legacy code runs on the thread that owns the level only (chunk loading and C2ME's workers change chunks too). */
    private static boolean ownThread(Level level) {
        if (level instanceof ServerLevel sl) return sl.getServer().isSameThread();
        return level.isClientSide() && Client.onRenderThread();
    }

    private static final class Client {
        static boolean onRenderThread() {
            return com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread();
        }
    }

    /** {@link #SET_BLOCK_PRE}. */
    public static void blockChanging(LevelChunk chunk, BlockPos pos, BlockState state) {
        Level level = chunk.getLevel();
        if (!SET_BLOCK_PRE.active() || !ownThread(level)) return;
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level);
        SET_BLOCK_PRE.fire(new legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk(world, chunk), pos.getX() & 15, pos.getY(), pos.getZ() & 15,
                BlockBridge.legacyBlock(state), BlockBridge.legacyMeta(state));
    }

    /** {@link #SET_BLOCK_POST}. */
    public static void blockChanged(LevelChunk chunk, BlockPos pos) {
        Level level = chunk.getLevel();
        if (!SET_BLOCK_POST.active() || !ownThread(level)) return;
        var world = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level);
        SET_BLOCK_POST.fire(new legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk(world, chunk), pos.getX() & 15, pos.getY(), pos.getZ() & 15);
    }

    /** {@link #ENDER_MASK}: whether a hook says the player is masked (the enderman then leaves them alone). */
    public static boolean enderMasked(LivingEntity enderman, Player player) {
        if (!ENDER_MASK.active()) return false;
        Object[] a = ENDER_MASK.answer(EntityBridge.wrap(player), EntityBridge.wrap(enderman));
        return a != null && Boolean.TRUE.equals(a[0]);
    }

    /** Players a hook let keep their inventory at their last death, until they respawn. */
    private static final Set<UUID> KEPT = ConcurrentHashMap.newKeySet();

    /** {@link #KEEP_INVENTORY}, asked once per death (when the inventory would drop); the answer holds for the experience and the respawn. */
    public static boolean keepsInventoryOnDeath(Player player) {
        if (player.level().isClientSide || !KEEP_INVENTORY.active()) return false;
        Object[] a = KEEP_INVENTORY.answer(EntityBridge.wrap(player));
        boolean keep = a != null && Boolean.TRUE.equals(a[0]);
        if (keep) KEPT.add(player.getUUID());
        else KEPT.remove(player.getUUID());
        return keep;
    }

    /** Whether a hook let the player keep the inventory at this death (experience drop). */
    public static boolean keptAtDeath(Player player) {
        return KEPT.contains(player.getUUID());
    }

    /** The respawned player takes the inventory over from the dead one: once. */
    public static boolean takeKept(Player dead) {
        return KEPT.remove(dead.getUUID());
    }

    /** {@link #APPLY_EFFECT}: the effect to apply (the given one when no hook changed it). */
    public static MobEffectInstance applyingEffect(LivingEntity entity, MobEffectInstance effect) {
        if (effect == null || !APPLY_EFFECT.active()) return effect;
        var legacy = legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect.mcc$wrap(effect);
        if (legacy == null) return effect;
        Object r = APPLY_EFFECT.modify(0, legacy, EntityBridge.wrap(entity));
        if (r == legacy || !(r instanceof legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect changed)) return effect;
        return changed.mcc$modern();
    }

    /** {@link #RANDOM_TICK} / {@link #SCHEDULED_TICK}: true when a hook ran the tick (the game's own call is then left out). */
    public static boolean blockTick(boolean scheduled, ServerLevel level, BlockPos pos, BlockState state) {
        Site site = scheduled ? SCHEDULED_TICK : RANDOM_TICK;
        if (!site.active()) return false;
        // legacy blocks (their updateTick is the tick), and vanilla blocks' random ticks (the view's updateTick runs randomTick); a modern mod's
        // block, or a vanilla scheduled tick, keeps the game's own call
        boolean legacy = state.getBlock() instanceof LegacyBlockAdapter;
        Object block = BlockBridge.legacyBlock(state);
        if (!(block instanceof legacyconnector.v1_7_10.net.minecraft.block.Block b)) return false;
        if (!legacy && (scheduled || b.mcc$vanilla == null || !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals("minecraft"))) return false;
        return site.stands(b, legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), pos.getX(), pos.getY(), pos.getZ(),
                new java.util.Random(level.random.nextLong()));
    }

    /** {@link #ENDER_DODGE}: the hook's answer (dodge or not), or null to leave it to the game. */
    public static Boolean enderDodges(LivingEntity enderman, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (!ENDER_DODGE.active()) return null;
        Object[] a = ENDER_DODGE.answer(EntityBridge.wrap(enderman), legacyconnector.v1_7_10.net.minecraft.util.DamageSource.mcc$wrap(source), amount);
        return a != null && a[0] instanceof Boolean b ? b : null;
    }

    /** {@link #LAVA_FIRE}: the hook's answer, or null to leave it to the game. */
    public static Boolean lavaIgnites(LevelReader reader, BlockPos pos) {
        if (!(reader instanceof Level level) || !LAVA_FIRE.active() || !ownThread(level)) return null;
        Object[] a = LAVA_FIRE.answer(BlockBridge.legacyBlock(net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState()),
                legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(level), pos.getX(), pos.getY(), pos.getZ());
        return a != null && a[0] instanceof Boolean b ? b : null;
    }
}
