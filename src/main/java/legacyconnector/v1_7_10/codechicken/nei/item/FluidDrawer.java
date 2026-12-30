package legacyconnector.v1_7_10.codechicken.nei.item;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.codechicken.nei.api.IFluidRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** Fluids in tanks of recipe pages. */
public class FluidDrawer {
    private static final int TILE = 16;
    private static final Map<Fluid, IFluidRenderer> RENDERERS = new ConcurrentHashMap<>();

    private FluidDrawer() {}

    /** The side a tank fills towards; {@code AUTO}: up, a gas down. */
    public enum FillDirection {
        AUTO, UP, DOWN, LEFT, RIGHT;

        public boolean isHorizontal() {
            return this == LEFT || this == RIGHT;
        }

        public FillDirection resolve(Fluid fluid) {
            return this != AUTO ? this : fluid.isGaseous() ? DOWN : UP;
        }
    }

    public static void registerFluidRenderer(Fluid fluid, IFluidRenderer renderer) {
        if (renderer == null) RENDERERS.remove(fluid);
        else RENDERERS.put(fluid, renderer);
    }

    /** A tank of no capacity is shown full. */
    public static void drawTank(int x, int y, int width, int height, int capacity, FluidStack stack, boolean flowing, FillDirection direction) {
        if (stack == null || stack.amount <= 0) return;
        Fluid fluid = stack.getFluid();
        FillDirection to = direction.resolve(fluid);
        int length = filled(to.isHorizontal() ? width : height, stack.amount, capacity);
        int w = to.isHorizontal() ? Math.min(width, length) : width;
        int h = to.isHorizontal() ? height : Math.min(height, length);
        GL11.glDisable(GL11.GL_LIGHTING);
        drawFluidArea(fluid, to == FillDirection.LEFT ? x + width - w : x, to == FillDirection.DOWN ? y : y + height - h, w, h, flowing, to);
        GL11.glEnable(GL11.GL_LIGHTING);
    }

    static int filled(int length, int amount, int capacity) {
        return capacity <= 0 ? length : Math.max(1, (int) ((long) length * Math.min(amount, capacity) / capacity));
    }

    /** Tiles the area with the fluid, whole tiles from the side it fills from. */
    public static void drawFluidArea(Fluid fluid, int x, int y, int width, int height, boolean flowing, FillDirection direction) {
        FillDirection to = direction.resolve(fluid);
        boolean fromRight = to == FillDirection.LEFT, fromBottom = to != FillDirection.DOWN;
        IFluidRenderer renderer = RENDERERS.get(fluid);
        IIcon icon = renderer == null ? icon(fluid, flowing) : null;
        if (renderer == null && icon == null) return;
        if (icon != null) {
            int color = fluid.getColor();
            Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
            GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
        for (int dx = 0; dx < width; dx += TILE) {
            for (int dy = 0; dy < height; dy += TILE) {
                int w = Math.min(TILE, width - dx), h = Math.min(TILE, height - dy);
                int left = fromRight ? x + width - dx - w : x + dx, top = fromBottom ? y + height - dy - h : y + dy;
                if (icon == null) renderer.renderFluid(fluid, left, top);
                else tile(icon, left, top, w, h, fromRight, fromBottom);
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private static IIcon icon(Fluid fluid, boolean flowing) {
        IIcon icon = flowing ? fluid.getFlowingIcon() : null;
        if (icon == null) icon = fluid.getStillIcon();
        return icon == null ? FluidRegistry.WATER.getStillIcon() : icon;
    }

    private static void tile(IIcon icon, int x, int y, int w, int h, boolean fromRight, boolean fromBottom) {
        double u0 = icon.getInterpolatedU(fromRight ? TILE - w : 0), u1 = icon.getInterpolatedU(fromRight ? TILE : w);
        double v0 = icon.getInterpolatedV(fromBottom ? TILE - h : 0), v1 = icon.getInterpolatedV(fromBottom ? TILE : h);
        Tessellator t = Tessellator.mcc$get$instance();
        t.startDrawingQuads();
        t.addVertexWithUV(x, y + h, 0, u0, v1);
        t.addVertexWithUV(x + w, y + h, 0, u1, v1);
        t.addVertexWithUV(x + w, y, 0, u1, v0);
        t.addVertexWithUV(x, y, 0, u0, v0);
        t.draw();
    }
}
