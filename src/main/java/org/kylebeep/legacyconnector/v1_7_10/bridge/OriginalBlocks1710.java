package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.core.original.OriginalLane;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockEntity;

/** The 1.7.10 mods' content of a world the original game wrote, by the names the mods registered. */
public final class OriginalBlocks1710 implements OriginalLane {
    @Override
    public BlockState block(String name, int meta) {
        var block = BlockBridge.byName(name);
        return block == null ? null : BlockBridge.toModern(block, meta);
    }

    @Override
    public CompoundTag item(String name, CompoundTag stack, HolderLookup.Provider registries) {
        var item = ItemBridge.byName(name);
        if (item == null) return null;
        // the number the item has now, in a stack that is otherwise the saved one: read as 1.7.10 read it, with its tag and capabilities
        CompoundTag now = stack.copy();
        now.putShort("id", (short) legacyconnector.v1_7_10.net.minecraft.item.Item.getIdFromItem(item));
        ItemStack read = ItemStack.loadItemStackFromNBT(new NBTTagCompound(now));
        if (read == null) return null;
        var modern = ItemStack.mcc$toModern(read);
        return modern.isEmpty() ? null : (CompoundTag) modern.save(registries);
    }

    @Override
    public CompoundTag blockEntity(BlockState state, BlockPos pos, CompoundTag tileEntity) {
        if (!(state.getBlock() instanceof EntityBlock host) || !(host.newBlockEntity(pos, state) instanceof LegacyBlockEntity entity)) return null;
        // a class that is not here would be replaced by the block's default one, and its data dropped
        if (!TileEntityBridge.knows(tileEntity.getString("id"))) return null;
        CompoundTag out = new CompoundTag();
        out.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()).toString());
        out.putInt("x", pos.getX());
        out.putInt("y", pos.getY());
        out.putInt("z", pos.getZ());
        out.put("legacy", tileEntity);
        return out;
    }

    @Override
    public String currentName(boolean block, String name) {
        if (block) {
            var found = BlockBridge.byName(name);
            var current = found == null ? null : BlockBridge.nameOf(found);
            return current == null ? name : current;
        }
        var found = ItemBridge.byName(name);
        var current = found == null ? null : ItemBridge.nameOf(found);
        return current == null ? name : current;
    }
}
