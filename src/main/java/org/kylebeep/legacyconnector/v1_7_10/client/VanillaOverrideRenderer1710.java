package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.Render;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;

/**
 * A 1.7.10 mod that registers a renderer for a vanilla entity class, or puts one into {@code RenderManager.entityRenderMap}: 1.7.10 asked the map at every
 * draw, so the mod's renderer drew that entity from then on. This one stands in for the game's renderer of the type while the mod's is there; the game's
 * draws when the mod's hands the entity on to it or keeps failing. (1.12.2's counterpart: VanillaOverrideRenderer1122.)
 *
 * <p>Only entities 1.7.10 had: a husk or a drowned was no zombie of that game, a wither skeleton and a donkey were a skeleton and a horse. Players have
 * their own way ({@link LegacyPlayerRendererOverride}).
 */
public final class VanillaOverrideRenderer1710 extends LegacyEntityRenderer {
    private final EntityRenderer<Entity> game;
    /** The entity being drawn here; asked for once more from within, it is the game's turn. */
    private Entity drawing;

    private VanillaOverrideRenderer1710(EntityRendererProvider.Context context, EntityRenderer<Entity> game) {
        super(context);
        this.game = game;
    }

    /** By the type's own renderer of today, each holds the one it stands in for. */
    private static final Map<EntityType<?>, VanillaOverrideRenderer1710> MADE = new java.util.HashMap<>();
    /** The 1.7.10 class whose renderer drew a type; {@code Void}: none did. */
    private static final Map<EntityType<?>, Class<?>> CLASSES = new java.util.HashMap<>();

    /** Entity types that came after 1.7.10 and that the layer shows its mods as a class of that game all the same. */
    private static final Set<EntityType<?>> LATER = Set.of(EntityType.HUSK, EntityType.DROWNED, EntityType.STRAY, EntityType.BOGGED, EntityType.LLAMA,
            EntityType.TRADER_LLAMA, EntityType.CAMEL, EntityType.GLOW_SQUID, EntityType.SPECTRAL_ARROW, EntityType.TRIDENT, EntityType.GLOW_ITEM_FRAME,
            EntityType.DRAGON_FIREBALL, EntityType.WIND_CHARGE, EntityType.BREEZE_WIND_CHARGE, EntityType.CHEST_BOAT);

    /** The renderer that draws this entity instead of the game's, or null. */
    @SuppressWarnings("unchecked")
    public static EntityRenderer<?> replaced(Entity entity, Map<EntityType<?>, EntityRenderer<?>> modern) {
        EntityType<?> type = entity.getType();
        Class<?> cls = CLASSES.get(type);
        if (cls == null) {
            var view = classOf(type) ? EntityBridge.wrap(entity) : null;
            Class<?> found = view == null ? null : RenderManager.mcc$vanillaClass(view.getClass());
            CLASSES.put(type, cls = found == null ? Void.class : found);
        }
        if (cls == Void.class) return null;
        Render mods = RenderManager.instance.mcc$replacement(cls);
        if (mods == null || disabled(mods)) return null;
        EntityRenderer<?> now = modern.get(type);
        if (now == null || now instanceof LegacyEntityRenderer) return null;
        VanillaOverrideRenderer1710 made = MADE.get(type);
        if (made == null || made.game != now) {
            var mc = net.minecraft.client.Minecraft.getInstance();
            var dispatcher = mc.getEntityRenderDispatcher();
            made = new VanillaOverrideRenderer1710(new EntityRendererProvider.Context(dispatcher, mc.getItemRenderer(), mc.getBlockRenderer(),
                    dispatcher.getItemInHandRenderer(), mc.getResourceManager(), mc.getEntityModels(), mc.font), (EntityRenderer<Entity>) now);
            MADE.put(type, made);
        }
        return made.drawing == entity ? null : made;
    }

    /** Whether the type is one of the game's that 1.7.10 may have had; a mod's own entity is drawn as its mod wants. */
    static boolean classOf(EntityType<?> type) {
        return type != EntityType.PLAYER && !LATER.contains(type) && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals("minecraft");
    }

    @Override
    protected legacyconnector.v1_7_10.net.minecraft.entity.Entity mcc$legacyOf(Entity entity) {
        return EntityBridge.wrap(entity);
    }

    @Override
    public ResourceLocation getTextureLocation(Entity entity) {
        return game.getTextureLocation(entity);
    }

    @Override
    public boolean shouldRender(Entity entity, Frustum frustum, double camX, double camY, double camZ) {
        return game.shouldRender(entity, frustum, camX, camY, camZ);
    }

    @Override
    public Vec3 getRenderOffset(Entity entity, float partialTicks) {
        return game.getRenderOffset(entity, partialTicks);
    }

    @Override
    public void render(Entity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Entity outer = drawing;
        drawing = entity;
        try {
            super.render(entity, yaw, partialTicks, pose, buffers, light);
        } finally {
            drawing = outer;
        }
    }
}
