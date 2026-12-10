package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.core.crossversion.CrossImc;
import org.kylepitcock.legacyconnector.core.crossversion.CrossOreDict;
import org.kylepitcock.legacyconnector.core.crossversion.CrossVersion;

/** The 1.12.2 family's game objects for {@link CrossVersion}. */
public final class CrossVersion1122 {
    private static final String F = "1.12.2";

    private CrossVersion1122() {}

    public static void install() {
        CrossVersion.register(F, "itemstack", legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class, net.minecraft.world.item.ItemStack.class,
                o -> Stacks1122.toModern((legacyconnector.v1_12_2.net.minecraft.item.ItemStack) o),
                o -> Stacks1122.fromModern(modernStack(o)));
        CrossVersion.register(F, "item", legacyconnector.v1_12_2.net.minecraft.item.Item.class, net.minecraft.world.item.Item.class,
                o -> Stacks1122.toModern(new legacyconnector.v1_12_2.net.minecraft.item.ItemStack((legacyconnector.v1_12_2.net.minecraft.item.Item) o)).getItem(),
                o -> Stacks1122.fromModern(modernStack(o)).getItem());
        CrossVersion.register(F, "block", legacyconnector.v1_12_2.net.minecraft.block.Block.class, net.minecraft.world.level.block.Block.class,
                o -> BlockBridge1122.modern((legacyconnector.v1_12_2.net.minecraft.block.Block) o),
                o -> StatesBridge1122.toLegacy(state(o)).getBlock());
        CrossVersion.register(F, "blockstate", legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState.class, BlockState.class,
                o -> StatesBridge1122.toModern((legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState) o),
                o -> StatesBridge1122.toLegacy(state(o)));
        CrossVersion.register(F, "world", legacyconnector.v1_12_2.net.minecraft.world.World.class, net.minecraft.world.level.Level.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.world.World) o).mcc$levelObject(),
                o -> WorldBridge1122.wrap((LevelAccessor) o));
        CrossVersion.register(F, "entity", legacyconnector.v1_12_2.net.minecraft.entity.Entity.class, net.minecraft.world.entity.Entity.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.entity.Entity) o).mcc$entity,
                o -> EntityBridge1122.wrap((net.minecraft.world.entity.Entity) o));
        CrossVersion.register(F, "nbt", legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound.class, net.minecraft.nbt.CompoundTag.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound) o).mcc$modern(),
                o -> new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound((net.minecraft.nbt.CompoundTag) o));
        CrossVersion.register(F, "fluidstack", legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack.class, net.neoforged.neoforge.fluids.FluidStack.class,
                o -> FluidBridge1122.toModern((legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidStack) o),
                o -> FluidBridge1122.fromModern((net.neoforged.neoforge.fluids.FluidStack) o));
        CrossVersion.register(F, "tileentity", legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity.class, net.minecraft.world.level.block.entity.BlockEntity.class,
                o -> ((legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity) o).mcc$host,
                o -> {
                    var be = (net.minecraft.world.level.block.entity.BlockEntity) o;
                    return TileViews1122.view(be.getLevel() == null ? null : WorldBridge1122.wrap(be.getLevel()), be);
                });
        installShared();
    }

    // ---- shared ore dictionary (CrossOreDict) and inter-mod messages (CrossImc) ----

    private static final int WILDCARD = legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE;

    private static void installShared() {
        CrossOreDict.register(F, () -> org.kylepitcock.legacyconnector.core.LegacyMods.hasFamily(F), legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary::mcc$registrations, o -> {
            var s = (legacyconnector.v1_12_2.net.minecraft.item.ItemStack) o;
            if (s.isEmpty()) return null;
            boolean wildcard = s.getMetadata() == WILDCARD;
            return new CrossOreDict.Entry(Stacks1122.toModern(wildcard ? new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(s.getItem(), 1, 0) : s), wildcard);
        });
        CrossImc.register(F, legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLInterModComms::mcc$receive);
    }

    /** Adds what other versions registered under {@code name} to a 1.12.2 lookup result (as 1.12.2 stacks, none twice). */
    public static void addForeignOres(String name, java.util.List<legacyconnector.v1_12_2.net.minecraft.item.ItemStack> out) {
        if (name == null || !CrossOreDict.shared(F)) return;
        var entries = CrossOreDict.foreign(F, name);
        if (entries.isEmpty()) return;
        java.util.Set<Object> have = new java.util.HashSet<>();
        for (var s : out) if (s != null && !s.isEmpty()) have.add(java.util.List.of(s.getItem(), s.getMetadata()));
        for (var e : entries) {
            var s = Stacks1122.fromModern(e.stack().copy());
            if (s == null || s.isEmpty()) continue;
            if (e.wildcard()) s = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(s.getItem(), 1, WILDCARD);
            if (have.add(java.util.List.of(s.getItem(), s.getMetadata()))) out.add(s);
        }
    }

    /** The names other versions registered the item of a 1.12.2 stack under. */
    public static java.util.Set<String> foreignOreNames(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty() || !CrossOreDict.shared(F)) return java.util.Set.of();
        var modern = Stacks1122.toModern(stack.getMetadata() == WILDCARD ? new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(stack.getItem(), 1, 0) : stack);
        return modern.isEmpty() ? java.util.Set.of() : CrossOreDict.foreignNamesOf(F, modern.getItem());
    }

    /** The names other versions registered. */
    public static java.util.Set<String> foreignOreNames() {
        return CrossOreDict.shared(F) ? CrossOreDict.foreignNames(F) : java.util.Set.of();
    }

    static net.minecraft.world.item.ItemStack modernStack(Object o) {
        if (o instanceof net.minecraft.world.item.ItemStack s) return s;
        if (o instanceof net.minecraft.world.level.ItemLike i) return new net.minecraft.world.item.ItemStack(i);
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    static BlockState state(Object o) {
        if (o instanceof BlockState s) return s;
        return ((net.minecraft.world.level.block.Block) o).defaultBlockState();
    }
}
