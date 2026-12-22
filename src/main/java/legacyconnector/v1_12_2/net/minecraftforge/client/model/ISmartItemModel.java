package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** Forge 1.8 (gone in 1.9): a baked item model that picks the model of each stack. {@link IBakedModel#getOverrides} asks it. */
public interface ISmartItemModel extends IBakedModel {
    IBakedModel handleItemState(ItemStack stack);
}
