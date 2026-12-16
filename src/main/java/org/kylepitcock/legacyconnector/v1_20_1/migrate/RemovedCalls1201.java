package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raids;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.MapItemColor;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.common.extensions.IEntityExtension;
import net.neoforged.neoforge.common.extensions.IItemExtension;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Minecraft and NeoForge 1.20.1 methods that 1.21.1 removed or reshaped (mc-calls.tsv rows): each answers what the 1.20.1 method answered, built from
 * the 1.21.1 API that replaced it. Where 1.21.1 needs something the old call did not pass, the value the old method used is supplied (the player's
 * position for a raid, the event's default action or cure).
 */
public final class RemovedCalls1201 {
    private RemovedCalls1201() {}

    // ---- maps ----------------------------------------------------------------------------------------------------------------------------------

    /** {@code ClientboundMapItemDataPacket.getMapId()I}: the map id became a record. */
    public static int getMapId(ClientboundMapItemDataPacket packet) {
        return packet.mapId().id();
    }

    /** {@code MapItem.getSavedData(Integer, Level)}: a null id has no data, as before. */
    public static MapItemSavedData getSavedData(Integer id, Level level) {
        return id == null ? null : net.minecraft.world.item.MapItem.getSavedData(new MapId(id), level);
    }

    /** {@code MapItem.getColor(ItemStack)I}: the map color is a data component (the default color when unset, as the old "MapColor" tag lookup). */
    public static int getMapColor(ItemStack stack) {
        return stack.getOrDefault(DataComponents.MAP_COLOR, MapItemColor.DEFAULT).rgb();
    }

    // ---- scoreboard and chat ---------------------------------------------------------------------------------------------------------------------

    /** {@code Scoreboard.hasObjective(String)Z}. */
    public static boolean hasObjective(Scoreboard board, String name) {
        return board.getObjective(name) != null;
    }

    /** {@code Scoreboard.getDisplayObjective(I)}: display slots became an enum of the same ids. */
    public static Objective getDisplayObjective(Scoreboard board, int slot) {
        DisplaySlot s = DisplaySlot.BY_ID.apply(slot);
        return s == null ? null : board.getDisplayObjective(s);
    }

    /** {@code ClickEvent.Action.getByName(String)}: the action whose serialized name it is, or null. */
    public static ClickEvent.Action clickActionByName(String name) {
        for (ClickEvent.Action a : ClickEvent.Action.values()) if (a.getSerializedName().equals(name)) return a;
        return null;
    }

    /** {@code ComponentUtils.getDisplayName(GameProfile)}: the name, else the id, else "Unknown" (the 1.20.1 order). */
    public static Component profileDisplayName(com.mojang.authlib.GameProfile profile) {
        if (profile.getName() != null) return Component.literal(profile.getName());
        if (profile.getId() != null) return Component.literal(profile.getId().toString());
        return Component.literal("(unknown)");
    }

    // ---- world, items, entities -----------------------------------------------------------------------------------------------------------------

    /** {@code WrittenBookItem.getPageCount(ItemStack)I}: the pages are a data component. */
    public static int bookPageCount(ItemStack stack) {
        WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        return content == null ? 0 : content.pages().size();
    }

    /** {@code AbstractHorse.isWearingArmor()Z}: horse armor is body armor. */
    public static boolean isWearingArmor(AbstractHorse horse) {
        return horse.isWearingBodyArmor();
    }

    /** {@code BlockState.shouldSpawnParticlesOnBreak()Z}: renamed. */
    public static boolean shouldSpawnParticlesOnBreak(BlockState state) {
        return state.shouldSpawnTerrainParticles();
    }

    public static boolean shouldSpawnParticlesOnBreak(net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase state) {
        return state.shouldSpawnTerrainParticles();
    }

    /** {@code Raids.createOrExtendRaid(ServerPlayer)}: 1.21.1 asks for the position, which was the player's. */
    public static Raid createOrExtendRaid(Raids raids, ServerPlayer player) {
        return raids.createOrExtendRaid(player, player.blockPosition());
    }

    /** {@code IItemExtension.isCorrectToolForDrops(ItemStack, BlockState)Z}: the stack-aware check is vanilla's now. */
    public static boolean isCorrectToolForDrops(IItemExtension item, ItemStack stack, BlockState state) {
        return item instanceof Item i ? i.isCorrectToolForDrops(stack, state) : stack.isCorrectToolForDrops(state);
    }

    /** {@code IEntityExtension.serializeNBT()}: the registries come from the running game. */
    public static CompoundTag serializeEntityNBT(IEntityExtension entity) {
        return entity.serializeNBT(MigrateContext.provider());
    }

    /** {@code MerchantOffer.isRequiredItem(ItemStack offered, ItemStack cost)Z}: the offered stack is the cost's item with at least its components. */
    public static boolean isRequiredItem(MerchantOffer offer, ItemStack offered, ItemStack cost) {
        return itemCost(cost).test(offered);
    }

    /** The cost an {@code ItemStack} stood for in a 1.20.1 trade: its item and count (at least one), with its components asked for. */
    public static ItemCost itemCost(ItemStack stack) {
        DataComponentPredicate.Builder b = DataComponentPredicate.builder();
        for (var e : stack.getComponentsPatch().entrySet()) {
            if (e.getValue().isPresent()) addExact(b, e.getKey(), e.getValue().get());
        }
        return new ItemCost(stack.getItemHolder(), Math.max(1, stack.getCount()), b.build());
    }

    @SuppressWarnings("unchecked")
    private static <T> void addExact(DataComponentPredicate.Builder b, net.minecraft.core.component.DataComponentType<T> type, Object value) {
        b.expect(type, (T) value);
    }

    /** The second cost of a 1.20.1 trade: none for an empty stack. */
    public static java.util.Optional<ItemCost> optionalItemCost(ItemStack stack) {
        return stack == null || stack.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(itemCost(stack));
    }

    // ---- constructor arguments ({@code =args} rows: they serve a subclass's super call as well as a plain new) -----------------------------------

    /** {@code new AABB(BlockPos, BlockPos)} is {@code new AABB(a.x, a.y, a.z, b.x, b.y, b.z)}. */
    public static double blockX(BlockPos pos) {
        return pos.getX();
    }

    public static double blockY(BlockPos pos) {
        return pos.getY();
    }

    public static double blockZ(BlockPos pos) {
        return pos.getZ();
    }

    /** {@code new FluidStack(FluidStack other, int amount)}: the other stack's fluid and components with the new amount. */
    public static Holder<net.minecraft.world.level.material.Fluid> fluidHolder(net.neoforged.neoforge.fluids.FluidStack other) {
        return other.getFluidHolder();
    }

    public static net.minecraft.core.component.DataComponentPatch fluidPatch(net.neoforged.neoforge.fluids.FluidStack other) {
        return other.getComponentsPatch();
    }

    // ---- events ----------------------------------------------------------------------------------------------------------------------------------

    /** {@code new LeftClickBlock(Player, BlockPos, Direction)}: the 1.20.1 event was the start of a click. */
    public static PlayerInteractEvent.LeftClickBlock leftClickBlock(Player player, BlockPos pos, Direction face) {
        return new PlayerInteractEvent.LeftClickBlock(player, pos, face, PlayerInteractEvent.LeftClickBlock.Action.START);
    }

    /** {@code new MobEffectEvent.Remove(LivingEntity, MobEffect)}: no cure named, as the 1.20.1 event had none. */
    @SuppressWarnings("unchecked")
    public static MobEffectEvent.Remove effectRemove(LivingEntity entity, MobEffect effect) {
        return new MobEffectEvent.Remove(entity, (Holder<MobEffect>) HolderCompat.holderOf(effect), null);
    }

    /** {@code new MobEffectEvent.Applicable(LivingEntity, MobEffectInstance)}: no source entity, as the 1.20.1 event had none. */
    public static MobEffectEvent.Applicable effectApplicable(LivingEntity entity, MobEffectInstance instance) {
        return new MobEffectEvent.Applicable(entity, instance, (Entity) null);
    }
}
