package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySpellcasterIllager;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's illager with one spell. */
public class Caster1122 extends EntitySpellcasterIllager {
    public EntityLivingBase target;
    public int cast;

    public Caster1122(World world) {
        super(world);
    }

    @Override
    public void initEntityAI() {
        tasks.addTask(1, new AICastingApell());
        tasks.addTask(4, new Spell());
    }

    @Override
    public EntityLivingBase getAttackTarget() {
        return target;
    }

    public void tick() {
        tasks.onUpdateTasks();
        updateAITasks();
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {}

    private final class Spell extends AIUseSpell {
        @Override
        public void castSpell() {
            cast++;
        }

        @Override
        public int getCastingTime() {
            return 40;
        }

        @Override
        public int getCastingInterval() {
            return 340;
        }

        @Override
        public SoundEvent getSpellPrepareSound() {
            return null;
        }

        @Override
        public SpellType getSpellType() {
            return SpellType.DISAPPEAR;
        }
    }
}
