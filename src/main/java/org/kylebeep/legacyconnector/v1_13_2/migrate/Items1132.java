package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_16_5.migrate.EntityAi1165;

/** What items, menus and blocks of 1.13.2 inherited from the game and 1.14 took away. */
public final class Items1132 {
    private Items1132() {
    }

    /** Forge 25's {@code ForgeHooks.getGrassSeed(random, fortune)}: a pick of its seed list, whose one entry is wheat (1, with luck up to 2 more per level). */
    public static ItemStack grassSeed(java.util.Random random, int fortune) {
        random.nextInt(100); // the pick by weight
        return new ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS, 1 + random.nextInt(fortune * 2 + 1));
    }

    /** {@code EnumDyeColor.func_204271_a(name)}, a colour by its name: white for a name no colour has. */
    public static net.minecraft.world.item.DyeColor dyeByName(String name) {
        return net.minecraft.world.item.DyeColor.byName(name, net.minecraft.world.item.DyeColor.WHITE);
    }

    /** {@code Item.func_77621_a}: the block the player looks at within five blocks, with {@code fluids} also a fluid's source; null for none. */
    public static HitResult lookedAt(Item item, Level level, Player player, boolean fluids) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(Vec3.directionFromRotation(player.getXRot(), player.getYRot()).scale(Math.max(5.0D, player.blockInteractionRange())));
        return World1132.rayTrace(level, eye, end, fluids ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE, false, false);
    }

    /** A 1.13 bow that says itself what it shoots. */
    public interface Ammo {
        boolean func_185058_h_(ItemStack stack);
    }

    /** {@code ItemBow.isArrow}: any arrow, unless the bow's own class decides. */
    public static boolean isArrow(Item bow, ItemStack stack) {
        return bow instanceof Ammo own ? own.func_185058_h_(stack) : anyArrow(bow, stack);
    }

    /** What the game looks for when such a bow is drawn (off hand, main hand, then the inventory, as {@code ItemBow.findAmmo} did). */
    public static java.util.function.Predicate<ItemStack> ammo(Object bow) {
        return stack -> isArrow((Item) bow, stack);
    }

    public static boolean anyArrow(Item bow, ItemStack stack) {
        return stack.getItem() instanceof ArrowItem;
    }

    /** {@code Container.func_192389_a}: the recipe of a menu's crafting grid goes to its result slot and to the player's client. */
    public static void craftingChanged(AbstractContainerMenu menu, Level level, Player player, Container grid, ResultContainer result) {
        if (grid instanceof CraftingContainer crafting) EntityAi1165.slotChangedCraftingGrid(menu.containerId, level, player, crafting, result);
    }

    /** {@code EntityPlayerMP.sendAllWindowProperties}: every numbered field of the inventory goes to the client. */
    public static void sendFields(ServerPlayer player, AbstractContainerMenu menu, Container inventory) {
        int count = Menus1132.getFieldCount(inventory);
        for (int i = 0; i < count; i++) player.connection.send(new ClientboundContainerSetDataPacket(menu.containerId, i, Menus1132.getField(inventory, i)));
    }

    /** The same asked of any listener. */
    public static void sendFields(ContainerListener listener, AbstractContainerMenu menu, Container inventory) {
        int count = Menus1132.getFieldCount(inventory);
        for (int i = 0; i < count; i++) listener.dataChanged(menu, i, Menus1132.getField(inventory, i));
    }

    /** {@code Block.isCollidable()}: whether a look can meet the block at all; only fire and bubble columns said no. */
    public static boolean isCollidable(Block block) {
        return !(block instanceof BaseFireBlock) && !(block instanceof BubbleColumnBlock);
    }

    /** {@code BlockBeacon.updateColorAsync}: glass told the beacons below it to look again. A beacon of 1.21.1 looks at its column all the time. */
    public static void updateBeacons(Level level, BlockPos pos) {
    }

    /** {@code Chunk.getLight(kind, pos, hasSky)}: a dimension without a sky has no light from it. */
    public static int light(LevelChunk chunk, LightLayer kind, BlockPos pos, boolean sky) {
        return kind == LightLayer.SKY && !sky ? 0 : chunk.getLevel().getBrightness(kind, pos);
    }
}
