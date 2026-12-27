package testmod1122;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemShears;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraftforge.common.IShearable;

/** A mod's hedge that can be shorn and gives experience when it is broken, and a mod's shears that do the whole work themselves. */
public class Hedge1122 extends Block implements IShearable {
    public final List<String> asked;

    public Hedge1122(List<String> asked) {
        super(Material.LEAVES);
        this.asked = asked;
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, BlockPos pos) {
        asked.add("hedge");
        return false;
    }

    @Override
    public List<ItemStack> onSheared(ItemStack item, IBlockAccess world, BlockPos pos, int fortune) {
        return List.of();
    }

    @Override
    public int getExpDrop(IBlockState state, IBlockAccess world, BlockPos pos, int fortune) {
        return 9;
    }

    public static class Shears extends ItemShears {
        public final List<String> asked;
        public boolean done = true;

        public Shears(List<String> asked) {
            this.asked = asked;
        }

        @Override
        public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, EntityPlayer player) {
            asked.add("shears");
            return done;
        }
    }
}
