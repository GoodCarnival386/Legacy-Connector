package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.kylebeep.legacyconnector.v1_12_2.Assets1122;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/**
 * The grip 1.8's LayerHeldItem gave a block drawn by its tile entity renderer (render type 2: chests, machines), on top of the item model's own
 * transform: moved, turned and drawn at 0.375 of the size. Later versions have no such step, so a 1.8 mod's block was held
 * at its full size.
 */
public final class HeldBlockGrip189 {
    private static final Map<Item, Boolean> GRIPPED = new ConcurrentHashMap<>();
    private static final Matrix4fc RIGHT = grip(false), LEFT = grip(true);

    private HeldBlockGrip189() {}

    /** What to put before the item's own transform in the arm, or null when the game's place is right. */
    public static Matrix4fc of(ItemStack stack, HumanoidArm arm) {
        Item item = stack.getItem() instanceof Legacy1122BlockItem b ? b.legacy() : stack.getItem() instanceof Legacy1122Item i ? i.legacy() : null;
        if (item == null || !GRIPPED.computeIfAbsent(item, HeldBlockGrip189::gripped)) return null;
        return arm == HumanoidArm.LEFT ? LEFT : RIGHT;
    }

    private static boolean gripped(Item item) {
        Block block = Block.getBlockFromItem(item); // air for an item that is no block's
        if (block.getRegistryName() == null || !Assets1122.source189(block.getRegistryName().getNamespace())) return false;
        try {
            return block.getRenderType(block.getDefaultState()) == EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
        } catch (RuntimeException | LinkageError e) { // the mod's own code: its block keeps the game's place
            org.slf4j.LoggerFactory.getLogger("LegacyConnector").warn("Render type of {} failed while it was held", block.getRegistryName(), e);
            return false;
        }
    }

    /**
     * 1.8's step between its place in the arm, translate (-1, 7, 1)/16, and the item, seen from today's place in the arm (ItemInHandLayer). 1.8 had no
     * left hand: the mirror image, as the game mirrors a model's transform.
     */
    public static Matrix4f grip(boolean left) {
        Matrix4f now = new Matrix4f().rotateX((float) Math.toRadians(-90)).rotateY((float) Math.toRadians(180)).translate(0.0625F, 0.125F, -0.625F);
        Matrix4f grip = now.invert(new Matrix4f()).translate(-0.0625F, 0.4375F, 0.0625F)
                .translate(0.0F, 0.1875F, -0.3125F).rotateX((float) Math.toRadians(20)).rotateY((float) Math.toRadians(45)).scale(-0.375F, -0.375F, 0.375F)
                .translate(0.0625F, -0.4375F, -0.0625F).mul(now);
        return left ? new Matrix4f().scaling(-1, 1, 1).mul(grip).scale(-1, 1, 1) : grip;
    }
}
