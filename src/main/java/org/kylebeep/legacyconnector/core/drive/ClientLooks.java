package org.kylebeep.legacyconnector.core.drive;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * What the driver looks at in a client and a server cannot see: tooltips, baked models and their sprites, the missing texture on the picture, and
 * which key bindings are the mods'.
 */
final class ClientLooks {
    private static final int MOST_STATES = 32;
    /** So many pixels of the missing texture's magenta are a picture of it: a 16x16 sprite drawn once in a window is 128 at a GUI scale of 1. */
    static final int MISSING_PIXELS = 100;

    private ClientLooks() {}

    /** Tooltip, tooltip picture and model of one item. False when its tooltip threw: drawing it would end the game. */
    static boolean item(DriveReport report, ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        Item item = BuiltInRegistries.ITEM.get(id);
        ItemStack stack;
        try {
            stack = new ItemStack(item);
            stack.getHoverName().getString();
            stack.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.ADVANCED);
            stack.getTooltipImage();
        } catch (RuntimeException | LinkageError e) {
            failed(report, id, "client tooltip", e);
            return false;
        }
        try {
            BakedModel model = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
            boolean missing = model == mc.getModelManager().getMissingModel();
            report.observed("item-model", id.getNamespace(), id.toString(), missing ? "no model" : null);
            if (missing || model.isCustomRenderer()) return true;
            String sprite = null;
            for (BakedModel pass : model.getRenderPasses(stack, false)) {
                if (sprite == null) sprite = missingSprite(pass, null);
            }
            report.observed("item-texture", id.getNamespace(), id.toString(), sprite);
        } catch (RuntimeException | LinkageError e) {
            failed(report, id, "client item model", e);
        }
        return true;
    }

    /** The models of a block's states and their sprites. */
    static void block(DriveReport report, ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        Block block = BuiltInRegistries.BLOCK.get(id);
        try {
            String noModel = null, sprite = null;
            boolean drawn = false;
            for (BlockState state : block.getStateDefinition().getPossibleStates().stream().limit(MOST_STATES).toList()) {
                if (state.getRenderShape() != RenderShape.MODEL) continue;
                drawn = true;
                BakedModel model = mc.getBlockRenderer().getBlockModel(state);
                if (model == mc.getModelManager().getMissingModel()) noModel = "no model for " + state.getValues().values();
                else if (sprite == null) sprite = missingSprite(model, state);
            }
            if (!drawn) return;
            report.observed("block-model", id.getNamespace(), id.toString(), noModel);
            report.observed("block-texture", id.getNamespace(), id.toString(), sprite);
        } catch (RuntimeException | LinkageError e) {
            // a model asked without the block entity's data may throw where the world's mesher, which has it, does not
            if (block instanceof EntityBlock) report.observed("block-model", id.getNamespace(), id.toString(), "asked without data: " + e);
            else failed(report, id, "client block model", e);
        }
    }

    private static void failed(DriveReport report, ResourceLocation id, String step, Throwable t) {
        String line = report.failed(id.getNamespace(), id.toString(), step, t);
        if (line != null) Drive.LOG.warn(line, t);
    }

    /** What to say when a side of the model is drawn with the missing texture, else null. */
    private static String missingSprite(BakedModel model, BlockState state) {
        RandomSource random = RandomSource.create(42);
        for (int i = 0; i <= Direction.values().length; i++) {
            Direction side = i == Direction.values().length ? null : Direction.values()[i];
            for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, null)) {
                if (quad.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                    return "a face with the missing texture" + (side == null ? "" : " (" + side.getName() + ")");
                }
            }
        }
        return null;
    }

    /**
     * Whether a pixel (0xAABBGGRR, as {@link NativeImage} has it) is the missing texture's magenta: no green and red like blue, also where the
     * world's light darkens and tints it.
     */
    static boolean magenta(int abgr) {
        int r = abgr & 0xFF, g = abgr >> 8 & 0xFF, b = abgr >> 16 & 0xFF;
        return g <= 12 && r >= 64 && b >= 64 && Math.abs(r - b) <= 24;
    }

    static int magentaPixels(NativeImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (magenta(image.getPixelRGBA(x, y))) count++;
            }
        }
        return count;
    }

    /** The key bindings that are not the game's own, and not the layer's. */
    static List<KeyMapping> modKeys(Options options) {
        List<KeyMapping> own = new ArrayList<>();
        try {
            for (var field : Options.class.getDeclaredFields()) {
                if (field.getType() != KeyMapping.class && field.getType() != KeyMapping[].class) continue;
                field.setAccessible(true);
                Object value = field.get(options);
                if (value instanceof KeyMapping key) own.add(key);
                else if (value instanceof KeyMapping[] keys) own.addAll(List.of(keys));
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        List<KeyMapping> mods = new ArrayList<>();
        for (KeyMapping key : options.keyMappings) {
            if (!own.contains(key) && !key.getName().contains("legacyconnector") && !key.getName().startsWith("key.jei.")) mods.add(key);
        }
        return mods;
    }

    /** One press or release of a key of the keyboard, as the window reports it. */
    static void key(InputConstants.Key key, boolean down) {
        Minecraft mc = Minecraft.getInstance();
        if (key.getType() == InputConstants.Type.MOUSE) {
            if (down) KeyMapping.click(key);
            KeyMapping.set(key, down);
            return;
        }
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key.getValue(), 0, down ? InputConstants.PRESS : InputConstants.RELEASE, 0);
    }
}
