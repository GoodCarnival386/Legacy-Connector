package org.kylebeep.legacyconnector.v1_14_4.migrate;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** The type of the chest a mod's {@link ChestBlock} makes, asked once the block is registered (one of these per block). */
public final class OwnChestType implements Supplier<BlockEntityType<? extends ChestBlockEntity>> {
    private volatile BlockEntityType<? extends ChestBlockEntity> type;

    @Override
    public BlockEntityType<? extends ChestBlockEntity> get() {
        BlockEntityType<? extends ChestBlockEntity> known = type;
        if (known != null) return known;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof ChestBlock chest && chest.blockEntityType == this) return type = typeOf(chest);
        }
        return BlockEntityType.CHEST; // asked before the block is registered
    }

    /** What the block makes; the vanilla chest's for a block whose own is no chest. */
    @SuppressWarnings("unchecked")
    static BlockEntityType<? extends ChestBlockEntity> typeOf(ChestBlock chest) {
        return chest.newBlockEntity(BlockPos.ZERO, chest.defaultBlockState()) instanceof ChestBlockEntity made
                ? (BlockEntityType<? extends ChestBlockEntity>) made.getType() : BlockEntityType.CHEST;
    }
}
