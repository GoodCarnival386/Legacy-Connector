package legacyconnector.v1_6_4.facade.net.minecraftforge.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.client.IItemRenderer;
import org.junit.jupiter.api.Test;

/** A 1.4.7 item renderer is asked for the one held form it knows. */
class HeldForms147Test {
    @Test
    void theFirstPersonIsTheHeldForm() {
        List<Object> asked = new ArrayList<>();
        IItemRenderer own = new IItemRenderer() {
            @Override
            public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
                return type == ItemRenderType.EQUIPPED;
            }

            @Override
            public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
                return type == ItemRenderType.EQUIPPED && helper == ItemRendererHelper.EQUIPPED_BLOCK;
            }

            @Override
            public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
                asked.add(type);
                asked.add(data.length);
            }
        };
        IItemRenderer held = MinecraftForgeClient.held(own);
        assertTrue(held.handleRenderType(null, IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON));
        assertTrue(held.shouldUseRenderHelper(IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON, null, IItemRenderer.ItemRendererHelper.EQUIPPED_BLOCK));
        assertFalse(held.handleRenderType(null, IItemRenderer.ItemRenderType.ENTITY));
        held.renderItem(IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON, null, 1, 2);
        assertEquals(List.of(IItemRenderer.ItemRenderType.EQUIPPED, 2), asked);
    }
}
