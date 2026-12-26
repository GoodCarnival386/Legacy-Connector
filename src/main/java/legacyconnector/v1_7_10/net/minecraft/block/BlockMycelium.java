package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * Generated shell of the 1.7.10 class {@code net.minecraft.block.BlockMycelium}: correct type hierarchy for {@code instanceof} checks and
 * subclassing, legacy constructors, inherited default behaviour. Vanilla-specific logic is not ported yet.
 * Regenerate with tools/gen_vanilla_shims.py; replace with a hand-written class to add behaviour.
 */
public class BlockMycelium extends legacyconnector.v1_7_10.net.minecraft.block.Block {
    public BlockMycelium(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockMycelium(legacyconnector.v1_7_10.net.minecraft.block.material.Material material) {
        super(material);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabBlock);
        setTickRandomly(true);
    }

    protected BlockMycelium() {
        this(legacyconnector.v1_7_10.net.minecraft.block.material.Material.grass);
    }

    /** As grass: dirt in the dark, spreading to plain dirt nearby in daylight. */
    @Override
    public void updateTick(World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.updateTick(world, x, y, z, random);
            return;
        }
        if (world.isRemote) return;
        if (world.getBlockLightValue(x, y + 1, z) < 4 && world.getBlockLightOpacity(x, y + 1, z) > 2) {
            world.setBlock(x, y, z, Blocks.dirt);
        } else if (world.getBlockLightValue(x, y + 1, z) >= 9) {
            for (int i = 0; i < 4; i++) {
                int bx = x + random.nextInt(3) - 1, by = y + random.nextInt(5) - 3, bz = z + random.nextInt(3) - 1;
                if (world.getBlock(bx, by, bz) == Blocks.dirt && world.getBlockMetadata(bx, by, bz) == 0
                        && world.getBlockLightValue(bx, by + 1, bz) >= 4 && world.getBlockLightOpacity(bx, by + 1, bz) <= 2) {
                    world.setBlock(bx, by, bz, this);
                }
            }
        }
    }

    /** Spores over the top. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        if (random.nextInt(10) == 0) {
            world.spawnParticle("townaura", x + random.nextFloat(), y + 1.1F, z + random.nextFloat(), 0.0D, 0.0D, 0.0D);
        }
    }

    private legacyconnector.v1_7_10.net.minecraft.util.IIcon field_150200_a, field_150199_b;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        blockIcon = register.registerIcon(getTextureName() + "_side");
        field_150200_a = register.registerIcon(getTextureName() + "_top");
        field_150199_b = register.registerIcon("grass_side_snowed");
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        return mcc$sideIcon(world, x, y, z, side);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        if (mcc$vanilla != null || blockIndexInTexture >= 0 || field_150200_a == null) return super.getIcon(side, meta);
        return side == 1 ? field_150200_a : side == 0 ? legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt.getBlockTextureFromSide(side) : blockIcon;
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt.getItemDropped(0, random, fortune);
    }

    /** The side under snow has its own icon. */
    private legacyconnector.v1_7_10.net.minecraft.util.IIcon mcc$sideIcon(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        if (mcc$vanilla != null || blockIndexInTexture >= 0 || field_150200_a == null) return super.getIcon(world, x, y, z, side);
        if (side == 1) return field_150200_a;
        if (side == 0) return legacyconnector.v1_7_10.net.minecraft.init.Blocks.dirt.getBlockTextureFromSide(side);
        legacyconnector.v1_7_10.net.minecraft.block.material.Material above = world.getBlock(x, y + 1, z).getMaterial();
        return above == legacyconnector.v1_7_10.net.minecraft.block.material.Material.snow || above == legacyconnector.v1_7_10.net.minecraft.block.material.Material.craftedSnow ? field_150199_b : blockIcon;
    }
}
