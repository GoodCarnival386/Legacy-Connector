package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import com.google.common.collect.ImmutableList;
import java.util.List;
import java.util.function.Function;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.BakedQuad;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.IBakedModel;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ItemOverrideList;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureAtlasSprite;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexFormat;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelPart;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;

/**
 * Baked and unbaked models written against an older Forge, asked through 1.12's methods. 1.8's {@code IBakedModel} had {@code getFaceQuads} and
 * {@code getGeneralQuads}, and a model that depends on the block state or stack was an {@link ISmartBlockModel} / {@link ISmartItemModel}; until
 * 1.11.2 {@code IModel.bake} took Guava's Function and {@code IModelState.apply} Guava's Optional. The 1.12 form's default asks the older form when
 * the model's class has it, and the older form's default asks 1.12's.
 */
public final class Models18 {
    /** Whether a class implements 1.8's quad methods itself. */
    private static final ClassValue<Boolean> QUADS = overrides(IBakedModel.class, "getGeneralQuads");
    private static final ClassValue<Boolean> GUAVA_BAKE = overrides(IModel.class, "bake", IModelState.class, VertexFormat.class, com.google.common.base.Function.class);
    private static final ClassValue<Boolean> BAKE = overrides(IModel.class, "bake", IModelState.class, VertexFormat.class, Function.class);
    private static final ClassValue<Boolean> GUAVA_APPLY = overrides(IModelState.class, "apply", com.google.common.base.Optional.class);
    private static final ClassValue<Boolean> APPLY = overrides(IModelState.class, "apply", java.util.Optional.class);

    private Models18() {}

    private static ClassValue<Boolean> overrides(Class<?> base, String method, Class<?>... parameters) {
        return new ClassValue<>() {
            @Override
            protected Boolean computeValue(Class<?> type) {
                try {
                    return type.getMethod(method, parameters).getDeclaringClass() != base;
                } catch (NoSuchMethodException | RuntimeException | LinkageError e) {
                    return false;
                }
            }
        };
    }

    public static boolean has(Class<?> type) {
        return QUADS.get(type);
    }

    /** What 1.8's block renderer drew: a smart model's answer for the state, then the quads of the side (null: those no side culls). */
    public static List<BakedQuad> quads(IBakedModel model, IBlockState state, EnumFacing side, long rand) {
        if (state != null && model instanceof ISmartBlockModel smart) {
            IBakedModel chosen = smart.handleBlockState(state);
            if (chosen != null && chosen != model) return plain(chosen, state, side, rand);
        }
        return plain(model, null, side, rand);
    }

    private static List<BakedQuad> plain(IBakedModel model, IBlockState state, EnumFacing side, long rand) {
        if (!has(model.getClass())) return state == null ? List.of() : model.getQuads(state, side, rand);
        List<BakedQuad> quads = side == null ? model.getGeneralQuads() : model.getFaceQuads(side);
        return quads == null ? List.of() : quads;
    }

    /** A 1.8 smart item model as 1.12's override list. */
    public static ItemOverrideList overrides(IBakedModel model) {
        if (!(model instanceof ISmartItemModel)) return ItemOverrideList.NONE;
        return new ItemOverrideList(ImmutableList.of()) {
            @Override
            public IBakedModel handleItemState(IBakedModel original, ItemStack stack, World world, EntityLivingBase entity) {
                IBakedModel chosen = original instanceof ISmartItemModel smart ? smart.handleItemState(stack) : original;
                return chosen == null ? original : chosen;
            }
        };
    }

    static IBakedModel bake(IModel model, IModelState state, VertexFormat format, Function<ResourceLocation, TextureAtlasSprite> getter, boolean guavaCall) {
        if (guavaCall && BAKE.get(model.getClass())) return model.bake(state, format, getter);
        if (!guavaCall && GUAVA_BAKE.get(model.getClass())) {
            com.google.common.base.Function<ResourceLocation, TextureAtlasSprite> guava =
                    getter instanceof com.google.common.base.Function<ResourceLocation, TextureAtlasSprite> g ? g : getter::apply;
            return model.bake(state, format, guava);
        }
        return ModelLoaderRegistry.mcc$missingBaked();
    }

    /** {@code IModelState.apply} of a class that has only the Guava form. */
    public static java.util.Optional<legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation> apply(IModelState state, java.util.Optional<? extends IModelPart> part) {
        if (!GUAVA_APPLY.get(state.getClass())) return java.util.Optional.empty();
        var answer = state.apply(com.google.common.base.Optional.<IModelPart>fromNullable(part.orElse(null)));
        return answer == null ? java.util.Optional.empty() : java.util.Optional.ofNullable(answer.orNull());
    }

    /** The Guava form of a class that has only {@code java.util}'s. */
    public static com.google.common.base.Optional<legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation> applyGuava(IModelState state, com.google.common.base.Optional<? extends IModelPart> part) {
        if (!APPLY.get(state.getClass())) return com.google.common.base.Optional.absent();
        java.util.Optional<IModelPart> asked = java.util.Optional.ofNullable(part.orNull());
        return com.google.common.base.Optional.fromNullable(state.apply(asked).orElse(null));
    }
}
