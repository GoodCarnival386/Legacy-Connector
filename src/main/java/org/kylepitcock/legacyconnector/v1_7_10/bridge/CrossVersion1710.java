package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.core.crossversion.CrossImc;
import org.kylepitcock.legacyconnector.core.crossversion.CrossOreDict;
import org.kylepitcock.legacyconnector.core.crossversion.CrossVersion;

/** The 1.7.10 family's game objects for {@link CrossVersion} (1.2.5 to 1.6.4 mods use the same classes). */
public final class CrossVersion1710 {
    private static final String F = "1.7.10";

    private CrossVersion1710() {}

    public static void install() {
        CrossVersion.register(F, "itemstack", legacyconnector.v1_7_10.net.minecraft.item.ItemStack.class, net.minecraft.world.item.ItemStack.class,
                o -> ((legacyconnector.v1_7_10.net.minecraft.item.ItemStack) o).mcc$modern(),
                o -> legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(modernStack(o)));
        CrossVersion.register(F, "item", legacyconnector.v1_7_10.net.minecraft.item.Item.class, net.minecraft.world.item.Item.class,
                o -> ItemBridge.toModern((legacyconnector.v1_7_10.net.minecraft.item.Item) o, 1, 0).getItem(),
                o -> {
                    var s = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(modernStack(o));
                    return s == null ? null : s.getItem();
                });
        CrossVersion.register(F, "block", legacyconnector.v1_7_10.net.minecraft.block.Block.class, net.minecraft.world.level.block.Block.class,
                o -> BlockBridge.modernBlock((legacyconnector.v1_7_10.net.minecraft.block.Block) o),
                o -> BlockBridge.legacyBlock(state(o)));
        CrossVersion.register(F, "world", legacyconnector.v1_7_10.net.minecraft.world.World.class, net.minecraft.world.level.Level.class,
                o -> ((legacyconnector.v1_7_10.net.minecraft.world.World) o).mcc$levelObject(),
                o -> legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap((LevelAccessor) o));
        CrossVersion.register(F, "entity", legacyconnector.v1_7_10.net.minecraft.entity.Entity.class, net.minecraft.world.entity.Entity.class,
                o -> ((legacyconnector.v1_7_10.net.minecraft.entity.Entity) o).mcc$entity,
                o -> EntityBridge.wrap((net.minecraft.world.entity.Entity) o));
        CrossVersion.register(F, "nbt", legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound.class, net.minecraft.nbt.CompoundTag.class,
                o -> ((legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound) o).mcc$modern(),
                o -> new legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound((net.minecraft.nbt.CompoundTag) o));
        CrossVersion.register(F, "fluidstack", legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack.class, net.neoforged.neoforge.fluids.FluidStack.class,
                o -> FluidBridge.toModern((legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack) o),
                o -> FluidBridge.fromModern((net.neoforged.neoforge.fluids.FluidStack) o));
        CrossVersion.register(F, "tileentity", legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity.class, net.minecraft.world.level.block.entity.BlockEntity.class,
                o -> ((legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity) o).mcc$host,
                o -> TileEntityBridge.viewOf((net.minecraft.world.level.block.entity.BlockEntity) o));
        installShared();
    }

    // ---- shared ore dictionary (CrossOreDict) and inter-mod messages (CrossImc) ----

    private static void installShared() {
        CrossOreDict.register(F, () -> org.kylepitcock.legacyconnector.core.LegacyMods.hasFamily(F), legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary::mcc$registrations, o -> {
            var s = (legacyconnector.v1_7_10.net.minecraft.item.ItemStack) o;
            if (s.getItem() == null) return null;
            boolean wildcard = s.getItemDamage() == WILDCARD;
            return new CrossOreDict.Entry(ItemBridge.toModern(s.getItem(), 1, wildcard ? 0 : s.getItemDamage()), wildcard);
        });
        CrossImc.register(F, legacyconnector.v1_7_10.cpw.mods.fml.common.event.FMLInterModComms::mcc$receive);
    }

    private static final int WILDCARD = legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE;

    /** Adds what other versions registered under {@code name} to a 1.7.10 lookup result (as 1.7.10 stacks, none twice). */
    public static void addForeignOres(String name, java.util.List<legacyconnector.v1_7_10.net.minecraft.item.ItemStack> out) {
        if (name == null || !CrossOreDict.shared(F)) return;
        var entries = CrossOreDict.foreign(F, name);
        if (entries.isEmpty()) return;
        java.util.Set<Object> have = new java.util.HashSet<>();
        for (var s : out) if (s != null && s.getItem() != null) have.add(java.util.List.of(s.getItem(), s.getItemDamage()));
        for (var e : entries) {
            var s = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(e.stack().copy());
            if (s == null || s.getItem() == null) continue;
            if (e.wildcard()) s.setItemDamage(WILDCARD);
            if (have.add(java.util.List.of(s.getItem(), s.getItemDamage()))) out.add(s);
        }
    }

    /** The names other versions registered the item of a 1.7.10 stack under. */
    public static java.util.Set<String> foreignOreNames(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.getItem() == null || !CrossOreDict.shared(F)) return java.util.Set.of();
        int damage = stack.getItemDamage();
        var modern = ItemBridge.toModern(stack.getItem(), 1, damage == WILDCARD ? 0 : damage);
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
