package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.block.Block;

/** The snow layer item (1.7.10 class): the damage is the layer count it places. */
public class ItemSnow extends ItemBlockWithMetadata {
    public ItemSnow(Block block, Block iconBlock) {
        super(block, iconBlock);
    }

    /** The vanilla snow layer's item. */
    public ItemSnow(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info, Block block) {
        super(info, block);
    }

    /** Used on snow with fewer than eight layers it adds one. */
    @Override
    public boolean onItemUse(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int side,
            float hitX, float hitY, float hitZ) {
        if (mcc$vanillaShell()) return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
        if (stack.mcc$count() == 0 || !player.canPlayerEdit(x, y, z, side, stack)) return false;
        if (world.getBlock(x, y, z) == legacyconnector.v1_7_10.net.minecraft.init.Blocks.snow_layer) {
            int meta = world.getBlockMetadata(x, y, z);
            int layers = meta & 7;
            var box = blockInstance.getCollisionBoundingBoxFromPool(world, x, y, z); // a single modern layer has none: nothing can stand in it
            if (layers <= 6 && (box == null || world.checkNoEntityCollision(box))
                    && world.setBlockMetadataWithNotify(x, y, z, layers + 1 | meta & -8, 2)) {
                var sound = blockInstance.stepSound;
                world.playSoundEffect(x + 0.5F, y + 0.5F, z + 0.5F, sound.getPlaceSound(), (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
                stack.mcc$setCount(stack.mcc$count() - 1);
                return true;
            }
        }
        return super.onItemUse(stack, player, world, x, y, z, side, hitX, hitY, hitZ);
    }
}
