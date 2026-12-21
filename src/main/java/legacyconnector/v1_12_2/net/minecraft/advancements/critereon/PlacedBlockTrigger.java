package legacyconnector.v1_12_2.net.minecraft.advancements.critereon;

import legacyconnector.v1_12_2.net.minecraft.advancements.ICriterionTrigger;
import legacyconnector.v1_12_2.net.minecraft.advancements.PlayerAdvancements;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * Vanilla's placed_block trigger. Mods fire it themselves ({@code CriteriaTriggers.PLACED_BLOCK.trigger(...)}); it fires the modern trigger, whose
 * listeners are the modern advancements. Listeners added here are not used (vanilla advancements listen to the modern trigger).
 */
public class PlacedBlockTrigger implements ICriterionTrigger<PlacedBlockTrigger.Instance> {
    private static final ResourceLocation ID = new ResourceLocation("placed_block");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    public void addListener(PlayerAdvancements playerAdvancementsIn, ICriterionTrigger.Listener<Instance> listener) {
    }

    @Override
    public void removeListener(PlayerAdvancements playerAdvancementsIn, ICriterionTrigger.Listener<Instance> listener) {
    }

    @Override
    public void removeAllListeners(PlayerAdvancements playerAdvancementsIn) {
    }

    @Override
    public Instance deserializeInstance(com.google.gson.JsonObject json, com.google.gson.JsonDeserializationContext context) {
        return (Instance) new Instance().mcc$with(json);
    }

    public void trigger(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP player, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.item.ItemStack item) {
        var sp = player == null ? null : player.mcc$serverPlayer();
        if (sp == null) return;
        net.minecraft.advancements.CriteriaTriggers.PLACED_BLOCK.trigger(sp, pos.mcc$modern(), org.kylepitcock.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(item));
    }

    public static class Instance extends AbstractCriterionInstance {
        public Instance() {
            super(ID);
            mcc$with(null);
        }

        /** 1.12's constructor (its conditions, kept as their 1.12 JSON). */
        public Instance(legacyconnector.v1_12_2.net.minecraft.block.Block block, java.util.Map<?, ?> state, LocationPredicate location, ItemPredicate item) {
            super(ID);
            mcc$with(org.kylepitcock.legacyconnector.v1_12_2.advancement.LegacyJson1122.obj("block", block, "state", org.kylepitcock.legacyconnector.v1_12_2.advancement.LegacyJson1122.state(state), "location", location, "item", item));
        }
    }
}
