package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.BlockPos;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Vec3i;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import org.joml.Vector3f;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Small 1.16.5 API whose shape 1.17 changed (forward stage A1, {@code forward/1.16.5/mc-calls.tsv}). */
public final class Misc1165 {
    private Misc1165() {}

    /** {@code Mth.sqrt(double)}: 1.17 kept only the float overload (1.16 answered a float for both). */
    public static float sqrt(double value) {
        return (float) Math.sqrt(value);
    }

    /** {@code Inventory.getCarried()}: since 1.17 the stack on the cursor belongs to the open menu. */
    public static ItemStack getCarried(Inventory inventory) {
        return inventory.player.containerMenu.getCarried();
    }

    public static void setCarried(Inventory inventory, ItemStack stack) {
        inventory.player.containerMenu.setCarried(stack);
    }

    /** Forge 36 {@code isAir(world, pos)}: 1.17 decides air by the block's properties only. */
    public static boolean isAir(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isAir();
    }

    public static boolean isAir(Block block, BlockState state, BlockGetter level, BlockPos pos) {
        return state.isAir();
    }

    /** 1.16 {@code Slot.onTake} answered the stack it was given; 1.17's returns nothing. */
    public static ItemStack onTake(Slot slot, net.minecraft.world.entity.player.Player player, ItemStack stack) {
        slot.onTake(player, stack);
        return stack;
    }

    /** Forge 36's {@code IForgeBlock.hasTileEntity(state)} default: an {@code ITileEntityProvider} (1.17: {@code EntityBlock}) has one. */
    public static boolean baseHasTileEntity(Block block, BlockState state) {
        return block instanceof EntityBlock;
    }

    /** {@code block.hasTileEntity(state)}: the block's own override when a legacy class declares one. */
    public static boolean hasTileEntity(Block block, BlockState state) {
        java.lang.reflect.Method m = Harvest1165.override(block.getClass(), "hasTileEntity", BlockState.class);
        if (m == null) return baseHasTileEntity(block, state);
        try {
            return (Boolean) m.invoke(block, state);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Forge 36 {@code Entity.remove(keepData)}: kept data meant the entity was unloaded, not killed. */
    public static void remove(Entity entity, boolean keepData) {
        entity.remove(keepData ? Entity.RemovalReason.UNLOADED_TO_CHUNK : Entity.RemovalReason.DISCARDED);
    }

    /** The 1.16 field {@code Entity.removed}. */
    public static boolean isRemoved(Entity entity) {
        return entity.isRemoved();
    }

    /** A write of {@code Entity.removed = true}: the entity is discarded (1.17 removes with a reason); clearing it is not possible any more. */
    public static void setRemoved(Entity entity, boolean removed) {
        if (removed && !entity.isRemoved()) entity.discard();
    }

    // ------------------------------------------------------------------ menus

    /** 1.16 {@code clicked} answered the clicked slot's stack as it was before the click; 1.17's is void. */
    public static ItemStack clicked(net.minecraft.world.inventory.AbstractContainerMenu menu, int slotId, int button,
            net.minecraft.world.inventory.ClickType type, Player player) {
        ItemStack before = slotId >= 0 && slotId < menu.slots.size() ? menu.slots.get(slotId).getItem().copy() : ItemStack.EMPTY;
        menu.clicked(slotId, button, type, player);
        return before;
    }

    /** The value a {@code super.clicked(...)} answers in a legacy override (the caller rarely uses it). */
    public static ItemStack emptyStack() {
        return ItemStack.EMPTY;
    }

    // ---- batch 4 (2026-12-14): 1.17 API breaks the ATM 6 survey ranks next

    /** {@code CollisionContext.getEntity()}: since 1.17 only an entity's context has an entity (1.16 answered null for the empty one). */
    public static Entity collisionEntity(CollisionContext context) {
        return context instanceof EntityCollisionContext e ? e.getEntity() : null;
    }

    /** {@code DyeColor.getColorValue()}: the colour without alpha (1.21.1's texture diffuse colour carries an opaque alpha byte). */
    public static int dyeColorValue(DyeColor color) {
        return color.getTextureDiffuseColor() & 0xFFFFFF;
    }

    /** {@code RegistryAccess.createRegistry(key)} (1.16's {@code DynamicRegistries.getRegistry}): the registry of the access. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static WritableRegistry writableRegistry(RegistryAccess access, ResourceKey key) {
        Registry r = access.registryOrThrow(key);
        return r instanceof WritableRegistry w ? w : null;
    }

    /** {@code ChunkMap.getPlayers(pos, boundaryOnly)} answered a stream until 1.17. */
    public static Stream<ServerPlayer> players(ChunkMap map, ChunkPos pos, boolean boundaryOnly) {
        return map.getPlayers(pos, boundaryOnly).stream();
    }

    /** {@code LivingEntity.knockback(float, double, double)}: the strength is a double since 1.17. */
    public static void knockback(LivingEntity entity, float strength, double x, double z) {
        entity.knockback(strength, x, z);
    }

    /** {@code ForgeHooks.getBurnTime(stack)}: Forge 37 added the recipe type; null is "any furnace". */
    public static int burnTime(ItemStack stack) {
        return stack.getBurnTime(null);
    }

    /** {@code Vec3i.distSqr(x, y, z, useCenter)}: from the block's centre or its low corner. */
    public static double distSqr(Vec3i pos, double x, double y, double z, boolean useCenter) {
        return useCenter ? pos.distToCenterSqr(x, y, z) : pos.distToLowCornerSqr(x, y, z);
    }

    /** {@code new DustParticleOptions(r, g, b, scale)}: the colour is a vector since 1.17. */
    public static Vector3f vec3f(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    /**
     * The state id of a slot packet built with the 1.16 constructor (1.17 added it). 0 matches no menu's state: the client's next click then carries
     * a stale id and the server answers with a full resync, as for any out-of-date client.
     */
    public static int unknownStateId() {
        return 0;
    }

    /** {@code block.getPickBlock(...)} (Forge 36): Forge 37's {@code getCloneItemStack}, which takes a level reader. */
    public static ItemStack getPickBlock(Block block, BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        if (level instanceof LevelReader reader) return block.getCloneItemStack(state, hit, reader, pos, player);
        return new ItemStack(block);
    }

    /** {@code super.getPickBlock(...)}: Forge's default, the vanilla clone stack (not the override, which would call back here). */
    public static ItemStack getPickBlockDefault(Block block, BlockState state, HitResult hit, BlockGetter level, BlockPos pos, Player player) {
        if (level instanceof LevelReader reader) return state.getBlock().getCloneItemStack(reader, pos, state);
        return new ItemStack(block);
    }

    /** {@code block.removedByPlayer(...)} (Forge 36): Forge's {@code onDestroyedByPlayer} since 1.19, same parameters. */
    public static boolean removedByPlayer(Block block, BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        return block.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    /** {@code super.removedByPlayer(...)}: Forge's default (the block's destroy hook, then the fluid's block in its place). */
    public static boolean removedByPlayerDefault(Block block, BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        block.playerWillDestroy(level, pos, state, player);
        return level.setBlock(pos, fluid.createLegacyBlock(), level.isClientSide ? 11 : 3);
    }

    /** {@code item.showDurabilityBar(stack)} (Forge 36): 1.17's {@code isBarVisible}. */
    public static boolean showDurabilityBar(Item item, ItemStack stack) {
        return item.isBarVisible(stack);
    }

    /** {@code super.showDurabilityBar(stack)}: Forge 36's default. */
    public static boolean showDurabilityBarDefault(Item item, ItemStack stack) {
        return stack.isDamaged();
    }

    /** {@code item.getDurabilityForDisplay(stack)} (Forge 36, 0 = full, 1 = empty): from 1.17's bar width (0 to 13). */
    public static double getDurabilityForDisplay(Item item, ItemStack stack) {
        return 1.0 - item.getBarWidth(stack) / 13.0;
    }

    /** {@code super.getDurabilityForDisplay(stack)}: Forge 36's default, the damage share. */
    public static double getDurabilityForDisplayDefault(Item item, ItemStack stack) {
        return stack.getMaxDamage() <= 0 ? 0.0 : (double) stack.getDamageValue() / stack.getMaxDamage();
    }

    /** A legacy {@code getDurabilityForDisplay} result as 1.17's bar width. */
    public static int barWidth(double durability) {
        return Math.round(13.0F - (float) durability * 13.0F);
    }

    /** {@code item.getRGBDurabilityForDisplay(stack)} (Forge 36): 1.17's {@code getBarColor}. */
    public static int getRGBDurabilityForDisplay(Item item, ItemStack stack) {
        return item.getBarColor(stack);
    }

    /** {@code super.getRGBDurabilityForDisplay(stack)}: Forge 36's default, green to red by the damage share. */
    public static int getRGBDurabilityForDisplayDefault(Item item, ItemStack stack) {
        return Mth.hsvToRgb(Math.max(0.0F, (float) (1.0 - getDurabilityForDisplayDefault(item, stack))) / 3.0F, 1.0F, 1.0F);
    }

    /**
     * {@code DeferredWorkQueue.runLater(work)} (Forge 36, from a parallel setup event): Forge 37 made the queue per event ({@code enqueueWork}). The work
     * runs now, on the caller's thread; the future reports how it ended.
     */
    public static CompletableFuture<Void> runLater(Runnable work) {
        try {
            work.run();
            return CompletableFuture.completedFuture(null);
        } catch (Throwable t) {
            return CompletableFuture.failedFuture(t);
        }
    }

    /** {@code menu.slots} was typed as a plain list until 1.17 (a NonNullList since). */
    public static java.util.List<Slot> slots(net.minecraft.world.inventory.AbstractContainerMenu menu) {
        return menu.slots;
    }

    /** The damage source 1.19.4 added to {@code causeFallDamage}: an ordinary fall. */
    public static net.minecraft.world.damagesource.DamageSource fallSource(Object entity) {
        return ((Entity) entity).damageSources().fall();
    }
}
