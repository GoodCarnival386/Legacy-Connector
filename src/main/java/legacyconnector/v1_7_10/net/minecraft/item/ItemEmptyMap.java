package legacyconnector.v1_7_10.net.minecraft.item;

/**
 * The empty map (the 1.7.10 class {@code net.minecraft.item.ItemEmptyMap}, hand-written: do not regenerate): a mod's item of this kind turns into a map of
 * the place it is used at, as the game's does.
 */
public class ItemEmptyMap extends legacyconnector.v1_7_10.net.minecraft.item.ItemMapBase {
    public ItemEmptyMap(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected ItemEmptyMap() {
        super();
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabMisc);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.ItemStack onItemRightClick(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, legacyconnector.v1_7_10.net.minecraft.world.World world, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        if (mcc$vanillaShell()) return super.onItemRightClick(stack, world, player);
        var level = world.mcc$fullLevel();
        if (level == null || world.isRemote) return stack; // the server makes the map and tells the client
        int x = (int) Math.floor(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(player)), z = (int) Math.floor(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(player));
        // the smallest scale; the modern map lies on the same grid (centres at multiples of 128)
        var map = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(net.minecraft.world.item.MapItem.create(level, x, z, (byte) 0, true, false));
        stack.mcc$setCount(stack.mcc$count() - 1);
        if (stack.mcc$count() <= 0) return map;
        if (!player.inventory.addItemStackToInventory(map.copy())) player.dropPlayerItemWithRandomChoice(map, false);
        return stack;
    }
}
