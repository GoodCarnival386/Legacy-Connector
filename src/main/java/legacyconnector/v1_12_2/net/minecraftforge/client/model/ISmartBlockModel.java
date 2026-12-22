package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;

/** Forge 1.8 (gone in 1.9): a baked block model that picks the model of each (extended) state. {@link IBakedModel#getQuads} asks it. */
public interface ISmartBlockModel extends IBakedModel {
    IBakedModel handleBlockState(IBlockState state);
}
