package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelRabbit;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityRabbit;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/** 1.12.2 rabbit renderer: the coats by type, the killer rabbit's (99) and Toast's. */
public class RenderRabbit extends RenderLiving<EntityRabbit> {
    private static final ResourceLocation BROWN = new ResourceLocation("textures/entity/rabbit/brown.png");
    private static final ResourceLocation WHITE = new ResourceLocation("textures/entity/rabbit/white.png");
    private static final ResourceLocation BLACK = new ResourceLocation("textures/entity/rabbit/black.png");
    private static final ResourceLocation GOLD = new ResourceLocation("textures/entity/rabbit/gold.png");
    private static final ResourceLocation SALT = new ResourceLocation("textures/entity/rabbit/salt.png");
    private static final ResourceLocation WHITE_SPLOTCHED = new ResourceLocation("textures/entity/rabbit/white_splotched.png");
    private static final ResourceLocation TOAST = new ResourceLocation("textures/entity/rabbit/toast.png");
    private static final ResourceLocation CAERBANNOG = new ResourceLocation("textures/entity/rabbit/caerbannog.png");

    public RenderRabbit(RenderManager p_i47196_1_) {
        super(p_i47196_1_, new ModelRabbit(), 0.3F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityRabbit entity) {
        if ("Toast".equals(TextFormatting.getTextWithoutFormattingCodes(entity.getName()))) return TOAST;
        return switch (entity.getRabbitType()) {
            case 1 -> WHITE;
            case 2 -> BLACK;
            case 3 -> WHITE_SPLOTCHED;
            case 4 -> GOLD;
            case 5 -> SALT;
            case 99 -> CAERBANNOG;
            default -> BROWN;
        };
    }
}
