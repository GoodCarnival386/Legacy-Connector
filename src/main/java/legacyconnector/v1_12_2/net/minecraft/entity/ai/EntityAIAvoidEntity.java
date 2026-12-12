package legacyconnector.v1_12_2.net.minecraft.entity.ai;

/** Runs from nearby entities of a class (the modern avoid goal, filtered by the legacy class). */
public class EntityAIAvoidEntity extends GoalTask1122 {
    protected legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature entity;
    protected Class<?> classToAvoid;
    protected legacyconnector.v1_12_2.net.minecraft.entity.Entity closestLivingEntity;

    public EntityAIAvoidEntity(legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature creature, Class<?> classToAvoid, float avoidDistance, double farSpeed, double nearSpeed) {
        this(creature, classToAvoid, e -> true, avoidDistance, farSpeed, nearSpeed);
    }

    public EntityAIAvoidEntity(legacyconnector.v1_12_2.net.minecraft.entity.EntityCreature creature, Class<?> classToAvoid, com.google.common.base.Predicate<?> selector, float avoidDistance,
            double farSpeed, double nearSpeed) {
        super(creature, 1, pathfinder(m -> new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(m, net.minecraft.world.entity.LivingEntity.class,
                legacyClass(classToAvoid).and(mcc$test(selector)), avoidDistance, farSpeed, nearSpeed,
                net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR::test)));
        this.entity = creature;
        this.classToAvoid = classToAvoid;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static java.util.function.Predicate<net.minecraft.world.entity.LivingEntity> mcc$test(com.google.common.base.Predicate selector) {
        if (selector == null) return e -> true;
        return e -> {
            try {
                return selector.apply(org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(e));
            } catch (RuntimeException | LinkageError ex) {
                return false;
            }
        };
    }


    private static final java.lang.reflect.Field TO_AVOID = toAvoidField();

    private static java.lang.reflect.Field toAvoidField() {
        try {
            var f = net.minecraft.world.entity.ai.goal.AvoidEntityGoal.class.getDeclaredField("toAvoid");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** 1.12.2's task keeps the entity it runs from in {@code closestLivingEntity}; mod subclasses read it in shouldContinueExecuting and updateTask. */
    private void mcc$syncClosest() {
        var g = mcc$goal();
        if (g == null || TO_AVOID == null) return;
        try {
            Object m = TO_AVOID.get(g);
            closestLivingEntity = m instanceof net.minecraft.world.entity.Entity e
                    ? org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122.wrap(e) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            // leave the previous value
        }
    }

    @Override
    public boolean shouldExecute() {
        boolean r = super.shouldExecute();
        mcc$syncClosest();
        return r;
    }

    @Override
    public boolean shouldContinueExecuting() {
        mcc$syncClosest();
        return super.shouldContinueExecuting();
    }

    @Override
    public void resetTask() {
        super.resetTask();
        closestLivingEntity = null;
    }
}
