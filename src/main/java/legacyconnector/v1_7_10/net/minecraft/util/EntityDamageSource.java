package legacyconnector.v1_7_10.net.minecraft.util;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

public class EntityDamageSource extends DamageSource {
    protected Entity damageSourceEntity;

    public EntityDamageSource(String type, Entity source) {
        super(type);
        this.damageSourceEntity = source;
        org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.damageSource(this, type, source); // 1.7.10 coremods hooked the end of the constructor
    }

    @Override
    public Entity getEntity() {
        return damageSourceEntity;
    }

    /** A mob's hit counts the difficulty and a player's does not, by the entity that hits (an arrow's does not either), whatever setDifficultyScaled said. */
    @Override
    public boolean isDifficultyScaled() {
        return damageSourceEntity instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase
                && !(damageSourceEntity instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer);
    }

    /** "death.attack.&lt;type&gt;" with the victim and the attacker; ".item" and the item too when what the attacker holds has a name of its own. */
    @Override
    public IChatComponent getDeathMessage(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase victim) {
        return damageSourceEntity == null ? super.getDeathMessage(victim) : mcc$message(victim, damageSourceEntity, damageSourceEntity);
    }

    /** {@code named} is who the message names, {@code holder} whose hand counts. */
    final IChatComponent mcc$message(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase victim, Entity named, Entity holder) {
        var held = holder instanceof legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase living ? living.getHeldItem() : null;
        String key = "death.attack." + damageType;
        if (held != null && held.hasDisplayName() && StatCollector.canTranslate(key + ".item")) {
            return new ChatComponentTranslation(key + ".item", victim.getFormattedCommandSenderName(), named.getFormattedCommandSenderName(), held.func_151000_E());
        }
        return new ChatComponentTranslation(key, victim.getFormattedCommandSenderName(), named.getFormattedCommandSenderName());
    }
}
