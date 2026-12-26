package legacyconnector.v1_12_2.net.minecraft.util;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;

/** Damage dealt by an entity (a mob's or player's attack). */
public class EntityDamageSource extends DamageSource {
    protected Entity damageSourceEntity;
    private boolean isThornsDamage;

    public EntityDamageSource(String type, Entity source) {
        super(type);
        this.damageSourceEntity = source;
    }

    public EntityDamageSource setIsThornsDamage() {
        this.isThornsDamage = true;
        return this;
    }

    public boolean getIsThornsDamage() {
        return isThornsDamage;
    }

    @Override
    public Entity getTrueSource() {
        return damageSourceEntity;
    }

    @Override
    public boolean isDifficultyScaled() {
        return damageSourceEntity != null && damageSourceEntity.mcc$entity instanceof net.minecraft.world.entity.LivingEntity
                && !(damageSourceEntity.mcc$entity instanceof net.minecraft.world.entity.player.Player);
    }

    /** "death.attack.&lt;type&gt;" with the victim and the attacker; ".item" and the item too when what the attacker holds has a name of its own. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent getDeathMessage(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase victim) {
        return damageSourceEntity == null || victim == null ? super.getDeathMessage(victim) : mcc$message(victim, damageSourceEntity, damageSourceEntity);
    }

    /** {@code named} is who the message names, {@code holder} whose main hand counts. */
    final legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent mcc$message(legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase victim,
            Entity named, Entity holder) {
        var modern = mcc$gameMessage(victim);
        if (modern != null) return modern;
        var held = holder instanceof legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase living ? living.getHeldItemMainhand()
                : legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY;
        String key = "death.attack." + damageType;
        if (!held.isEmpty() && held.hasDisplayName() && legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.canTranslate(key + ".item")) {
            return new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation(key + ".item", victim.getDisplayName(), named.getDisplayName(),
                    held.getTextComponent());
        }
        return new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation(key, victim.getDisplayName(), named.getDisplayName());
    }
}
