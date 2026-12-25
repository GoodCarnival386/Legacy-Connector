package org.kylebeep.legacyconnector.core;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * An effect an old mod gave as an object of its own class. The old game kept that very object on the entity: it asked the object to merge an
 * effect given again ({@code combine}) and to live one tick ({@code onUpdate}). The game holds this instance instead and asks the mod's object.
 * As in the old game a saved and loaded entity, and the client, have a plain effect.
 */
public final class OwnEffectInstance extends MobEffectInstance {
    /** The mod's object, as the version's shim shows it. */
    public interface Own {
        /** What the old game did when the effect was given again. */
        void merge(MobEffectInstance given);

        /** One tick on the entity; false when the effect is over. */
        boolean live(LivingEntity entity);

        int duration();

        int amplifier();

        boolean ambient();

        boolean visible();

        /** The legacy effect itself. */
        Object effect();
    }

    private final Own own;

    public OwnEffectInstance(Holder<MobEffect> effect, Own own) {
        super(effect, own.duration(), own.amplifier(), own.ambient(), own.visible());
        this.own = own;
    }

    /** The mod's own object behind an effect of the game, or null. */
    public static Object effectOf(MobEffectInstance instance) {
        return instance instanceof OwnEffectInstance o ? o.own.effect() : null;
    }

    /** The old game told the client and the entity after every merge, whatever it changed. */
    @Override
    public boolean update(MobEffectInstance other) {
        own.merge(other);
        take();
        return true;
    }

    @Override
    public boolean tick(LivingEntity entity, Runnable onExpiration) {
        boolean alive = own.live(entity);
        take();
        return alive;
    }

    /** The mod's object holds the state; the game reads these fields when it copies, saves and sends the effect. */
    private void take() {
        duration = own.duration();
        amplifier = own.amplifier();
        ambient = own.ambient();
        visible = own.visible();
        showIcon = own.visible();
    }
}
