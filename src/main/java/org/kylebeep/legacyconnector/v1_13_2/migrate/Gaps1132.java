package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.kylebeep.legacyconnector.v1_20_1.ClientSpawnFactories1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RecipeCompat;

/** Single members of 1.13.2 that 1.14 and later dropped or changed, each answered from what the game still knows. */
public final class Gaps1132 {
    private static final Map<SignBlockEntity, Integer> EDITED_LINES = Collections.synchronizedMap(new WeakHashMap<>());

    private Gaps1132() {}

    // ---- constructors that had no entity type yet ---------------------------------------------------------------------------------------------

    public static EntityType<Boat> boatType() {
        return EntityType.BOAT;
    }

    public static EntityType<FallingBlockEntity> fallingBlockType() {
        return EntityType.FALLING_BLOCK;
    }

    public static EntityType<Phantom> phantomType() {
        return EntityType.PHANTOM;
    }

    public static int zero() {
        return 0;
    }

    /** A fireball's push, three numbers until 1.20.5. */
    public static Vec3 vector(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    /** The progress numbers of a furnace screen: the furnace's own when the inventory is one, else none. */
    public static ContainerData furnaceData(Container container) {
        return container instanceof AbstractFurnaceBlockEntity furnace ? furnace.dataAccess : new SimpleContainerData(4);
    }

    /** A jar locator's {@code new ModFile(path, locator)}. FML finds jars itself and runs no locator of a mod's. */
    public static net.neoforged.fml.loading.moddiscovery.ModFile locatorModFile(java.nio.file.Path path, ModLocator1132 locator) {
        throw new UnsupportedOperationException("a 1.13 jar locator: FML finds jars itself");
    }

    // ---- recipes, light, scan data ------------------------------------------------------------------------------------------------------------

    /** {@code recipeManager.addRecipe(recipe)}: under the id the recipe names itself. */
    public static void addRecipe(RecipeManager manager, Recipe<?> recipe) {
        List<RecipeHolder<?>> all = new ArrayList<>(manager.getRecipes());
        ResourceLocation id = RecipeCompat.getId(recipe);
        all.removeIf(holder -> holder.id().equals(id));
        all.add(new RecipeHolder<>(id, recipe));
        manager.replaceRecipes(all);
    }

    /** {@code world.setLightFor(type, pos, value)}: the game works light out itself now, from what the blocks there give. */
    public static void setLight(Level level, LightLayer type, BlockPos pos, int value) {
        level.getLightEngine().checkBlock(pos);
    }

    /** {@code scanData.getAnnotations()} was a list. */
    public static List<ModFileScanData.AnnotationData> annotations(ModFileScanData data) {
        return new ArrayList<>(data.getAnnotations());
    }

    // ---- members ------------------------------------------------------------------------------------------------------------------------------

    /** Forge's {@code EntityType.Builder.customSpawning(factory, velocityUpdates)}: the client builds the entity through the factory. */
    public static <T extends Entity> EntityType.Builder<T> customSpawning(EntityType.Builder<T> builder, Function<Object, T> factory,
            boolean velocityUpdates) {
        if (factory == null) return builder;
        ClientSpawnFactories1201.remember(builder, (Object spawn, Object level) -> factory.apply(spawn));
        return builder;
    }

    /** {@code world.isTopSolid(pos)}: something can stand on the block. */
    public static boolean topSolid(Level level, BlockPos pos) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, Direction.UP);
    }

    /** An ocelot could be told to sit while it could still be tamed; it cannot now. */
    public static boolean ocelotSitting(Ocelot ocelot) {
        return false;
    }

    /** Forge's {@code tileEntity.shouldRenderInPass(pass)} of a block entity that says nothing else. */
    public static boolean renderInPass(BlockEntity entity, int pass) {
        return pass == 0;
    }

    public static boolean superRenderInPass(Object entity, int pass) {
        return pass == 0;
    }

    /** {@code targetGoal.taskOwner}, typed as the creature 1.13 had there. */
    public static PathfinderMob goalMob(TargetGoal goal) {
        return (PathfinderMob) goal.mob;
    }

    /** {@code nearestTargetGoal.targetEntitySelector}: what the goal's conditions select by, everything when they name nothing. */
    public static Predicate<LivingEntity> targetSelector(NearestAttackableTargetGoal<?> goal) {
        Predicate<LivingEntity> selector = goal.targetConditions.selector;
        return selector != null ? selector : entity -> true;
    }

    public static Sorter1132 targetSorter(NearestAttackableTargetGoal<?> goal) {
        return new Sorter1132(goal.mob);
    }

    /** {@code tileEntitySign.lineBeingEdited}, -1 while no screen edits the sign. Only the mod's own screen and renderer use it. */
    public static int editedLine(SignBlockEntity sign) {
        return EDITED_LINES.getOrDefault(sign, -1);
    }

    public static void setEditedLine(SignBlockEntity sign, int line) {
        EDITED_LINES.put(sign, line);
    }
}
