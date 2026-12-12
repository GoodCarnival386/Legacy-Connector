package legacyconnector.v1_7_10.net.minecraft.util;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;

public class EntityDamageSource extends DamageSource {
    protected Entity damageSourceEntity;

    public EntityDamageSource(String type, Entity source) {
        super(type);
        this.damageSourceEntity = source;
        org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesWorld.damageSource(this, type, source); // 1.7.10 coremods hooked the end of the constructor
    }

    @Override
    public Entity getEntity() {
        return damageSourceEntity;
    }
}
