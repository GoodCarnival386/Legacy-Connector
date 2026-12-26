package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.block.Block;

/** The item of a block with named subtypes: the metadata picks the name that is appended to the unlocalized name. */
public class ItemMultiTexture extends ItemBlock {
    protected final Block field_150941_b;
    /** The same block; the layer's earlier, wrong name for it. */
    protected final Block field_150945_b;
    protected final Mapper field_150946_c;
    /** 1.7.10 {@code field_150942_c}: the subtype names, which mods' own {@code getUnlocalizedName} indexes (Advanced Lightsabers' forcestone). */
    protected final String[] field_150942_c;

    public interface Mapper {
        String func_150783_a(ItemStack stack);
    }

    public ItemMultiTexture(Block block, Block iconBlock, Mapper mapper) {
        this(block, iconBlock, mapper, new String[0]);
    }

    private ItemMultiTexture(Block block, Block iconBlock, Mapper mapper, String[] names) {
        super(block);
        this.field_150941_b = this.field_150945_b = iconBlock;
        this.field_150946_c = mapper;
        this.field_150942_c = names;
        setMaxDamage(0);
        setHasSubtypes(true);
    }

    /** The item of a vanilla block that 1.7.10 gave an ItemMultiTexture (sapling, flowers, logs...): its subtype names, the modern item behind it. */
    public ItemMultiTexture(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info, Block block, String[] names) {
        super(info, block);
        this.field_150941_b = this.field_150945_b = block;
        this.field_150942_c = names;
        this.field_150946_c = stack -> {
            int meta = stack == null ? 0 : stack.getItemDamage();
            return names.length == 0 ? "" : names[meta < 0 || meta >= names.length ? 0 : meta];
        };
    }

    public ItemMultiTexture(Block block, Block iconBlock, String[] names) {
        this(block, iconBlock, stack -> {
            int meta = stack.getItemDamage();
            return names[meta < 0 || meta >= names.length ? 0 : meta]; // a value without a name has the first one
        }, names);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + field_150946_c.func_150783_a(stack);
    }

    /** Side 2 of the block it was made with for its pictures, at the item's damage value; never the item's own icon. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIconFromDamage(int damage) {
        if (mcc$vanilla != null || field_150941_b == null) return super.getIconFromDamage(damage);
        return field_150941_b.getIcon(2, damage);
    }
}
