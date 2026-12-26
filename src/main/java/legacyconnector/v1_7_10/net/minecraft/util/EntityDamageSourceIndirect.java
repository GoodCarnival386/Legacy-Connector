package legacyconnector.v1_7_10.net.minecraft.util;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

public class EntityDamageSourceIndirect extends EntityDamageSource {
    private final Entity indirectEntity;

    public EntityDamageSourceIndirect(String type, Entity direct, Entity indirect) {
        super(type, direct);
        this.indirectEntity = indirect;
        org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.damageSourceIndirect(this, type, direct, indirect);
    }

    @Override
    public Entity getSourceOfDamage() {
        return damageSourceEntity;
    }

    @Override
    public Entity getEntity() {
        return indirectEntity;
    }

    /** Names who shot, or what hit when nobody did. */
    @Override
    public IChatComponent getDeathMessage(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase victim) {
        Entity named = indirectEntity == null ? damageSourceEntity : indirectEntity;
        return named == null ? super.getDeathMessage(victim) : mcc$message(victim, named, indirectEntity);
    }
}
