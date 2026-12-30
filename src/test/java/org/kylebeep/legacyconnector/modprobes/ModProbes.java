package org.kylebeep.legacyconnector.modprobes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Classes as a mod writes them, with methods 1.21.1 no longer asks. {@code ModJars} loads them again from a jar of their own, so this package holds nothing
 * else and they name no other test class. Counters are read by reflection.
 */
public final class ModProbes {
    private ModProbes() {}

    public static class OldSlot extends Slot {
        public int told;

        public OldSlot() {
            super(null, 0, 0, 0);
        }

        @Override
        public void setByPlayer(ItemStack now) {
            told++;
        }
    }

    public static class BothSlot extends OldSlot {
        @Override
        public void setByPlayer(ItemStack now, ItemStack before) {}
    }

    public static class RatioItem extends Item {
        public RatioItem() {
            super(new Properties().durability(10));
        }

        @Override
        public float getXpRepairRatio(ItemStack stack) {
            return 2.0F;
        }
    }

    public static class Meal extends Item {
        public int used;
        public boolean consume;

        public Meal() {
            super(new Properties());
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            used++;
            return consume ? InteractionResultHolder.consume(null) : InteractionResultHolder.fail(null);
        }
    }

    public static class Fireproof extends Block {
        public Fireproof() {
            super(Properties.of().ignitedByLava());
        }

        @Override
        public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
            return false;
        }
    }

    public static class LongArm extends Cow {
        public LongArm() {
            super(null, null);
        }

        public double getMeleeAttackRangeSqr(LivingEntity target) {
            return 100.0;
        }
    }

    public static class Near extends Cow {
        public Near() {
            super(null, null);
        }

        public double getPerceivedTargetDistanceSquareForMeleeAttack(LivingEntity target) {
            return 0.0;
        }
    }

    /** Both numbers its own: the perceived distance is held against the reach. */
    public static class FarSighted extends LongArm {
        public double getPerceivedTargetDistanceSquareForMeleeAttack(LivingEntity target) {
            return 101.0;
        }
    }

    public static class Swimmer extends GroundPathNavigation {
        public Swimmer(Mob mob, Level level) {
            super(mob, level);
        }

        public boolean isInLiquid() {
            return true;
        }
    }

    public static class Box extends ChestBlockEntity {
        public IItemHandler own;

        public Box() {
            super(BlockPos.ZERO, null);
        }

        public IItemHandler createUnSidedHandler() {
            if (own == null) own = new ItemStackHandler(1);
            return own;
        }
    }
}
