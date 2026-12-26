package legacyconnector.v1_12_2.net.minecraft.util;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/** Damage dealt through another entity (an arrow, a fireball) on behalf of its shooter. */
public class EntityDamageSourceIndirect extends EntityDamageSource {
    private final Entity indirectEntity;

    public EntityDamageSourceIndirect(String type, Entity source, Entity indirect) {
        super(type, source);
        this.indirectEntity = indirect;
    }

    @Override
    public Entity getImmediateSource() {
        return damageSourceEntity;
    }

    @Override
    public Entity getTrueSource() {
        return indirectEntity;
    }

    /** Names who shot, or what hit when nobody did. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getDeathMessage(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase victim) {
        Entity named = indirectEntity == null ? damageSourceEntity : indirectEntity;
        return named == null || victim == null ? super.getDeathMessage(victim) : mcc$message(victim, named, indirectEntity);
    }
}
