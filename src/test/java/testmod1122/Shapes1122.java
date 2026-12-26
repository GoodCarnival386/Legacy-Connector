package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockBreakable;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDeadBush;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoor;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLog;
import legacyconnector.v1_12_2.net.minecraft.block.BlockOre;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPane;
import legacyconnector.v1_12_2.net.minecraft.block.BlockQuartz;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRail;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSkull;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSnow;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStem;
import legacyconnector.v1_12_2.net.minecraft.block.BlockWeb;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Blocks of a mod that extend the game's and add nothing, and somebody who fights. */
public final class Shapes1122 {
    private Shapes1122() {}

    public static final class Snow extends BlockSnow {}

    public static final class Web extends BlockWeb {}

    public static final class Bush extends BlockDeadBush {}

    public static final class Ore extends BlockOre {
        @Override
        public int damageDropped(IBlockState state) {
            return 5;
        }
    }

    public static final class Quartz extends BlockQuartz {}

    public static final class Rail extends BlockRail {}

    public static final class Skull extends BlockSkull {}

    public static final class Door extends BlockDoor {
        public Door() {
            super(Material.WOOD);
        }
    }

    public static final class Stem extends BlockStem {
        public Stem() {
            super(Blocks.PUMPKIN);
        }
    }

    public static final class Log extends BlockLog {
        @Override
        public IBlockState getStateFromMeta(int meta) {
            return getDefaultState().withProperty(LOG_AXIS, EnumAxis.values()[meta & 3]);
        }

        @Override
        public int getMetaFromState(IBlockState state) {
            return state.getValue(LOG_AXIS).ordinal();
        }

        @Override
        public BlockStateContainer createBlockState() {
            return new BlockStateContainer(this, LOG_AXIS);
        }
    }

    public static final class Pane extends BlockPane {
        public Pane() {
            super(Material.GLASS, false);
        }

        public boolean silk() {
            return canSilkHarvest();
        }
    }

    public static final class Glass extends BlockBreakable {
        public Glass(boolean ignoreSimilarity) {
            super(Material.GLASS, ignoreSimilarity);
        }
    }

    /** Made without its constructor. */
    public static final class Fighter extends EntityPlayer {
        public String name;
        public EntityLivingBase foe;
        public ItemStack held;
        public int stats;

        private Fighter(World world) {
            super(world, null);
        }

        public static Fighter make(String name) throws ReflectiveOperationException {
            var fighter = org.kylebeep.legacyconnector.Allocated.of(Fighter.class);
            fighter.name = name;
            fighter.held = ItemStack.EMPTY;
            return fighter;
        }

        @Override
        public ITextComponent getDisplayName() {
            return new TextComponentString(name);
        }

        @Override
        public EntityLivingBase getAttackingEntity() {
            return foe;
        }

        @Override
        public ItemStack getHeldItemMainhand() {
            return held;
        }

        @Override
        public void addStat(legacyconnector.v1_12_2.net.minecraft.stats.StatBase stat) {
            stats++;
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }
}
