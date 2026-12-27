package legacyconnector.v1_12_2.net.minecraft.item;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTBase;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 firework star: the tooltip lists its {@code Explosion} tag (the colour of the icon belonged to the vanilla item alone, in {@code ItemColors}). */
public class ItemFireworkCharge extends Item {
    private static final String[] MCC$COLOURS = {"black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray", "pink", "lime", "yellow",
            "lightBlue", "magenta", "orange", "white"};

    /** A value of the stack's {@code Explosion} tag, or null. */
    public static NBTBase getExplosionTag(ItemStack stack, String key) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null || !tag.hasKey("Explosion", 10) ? null : tag.getCompoundTag("Explosion").getTag(key);
    }

    @Override
    public void addInformation(ItemStack stack, World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey("Explosion", 10)) addExplosionInfo(tag.getCompoundTag("Explosion"), tooltip);
    }

    /** Adds what an {@code Explosion} tag says: shape, colours, fade colours, trail, twinkle. */
    public static void addExplosionInfo(NBTTagCompound explosion, List<String> tooltip) {
        byte type = explosion.getByte("Type");
        tooltip.add(I18n.translateToLocal(type >= 0 && type <= 4 ? "item.fireworksCharge.type." + type : "item.fireworksCharge.type").trim());
        int[] colours = explosion.getIntArray("Colors");
        if (colours.length > 0) tooltip.add(mcc$names(colours));
        int[] fade = explosion.getIntArray("FadeColors");
        if (fade.length > 0) tooltip.add(I18n.translateToLocal("item.fireworksCharge.fadeTo") + " " + mcc$names(fade));
        if (explosion.getBoolean("Trail")) tooltip.add(I18n.translateToLocal("item.fireworksCharge.trail"));
        if (explosion.getBoolean("Flicker")) tooltip.add(I18n.translateToLocal("item.fireworksCharge.flicker"));
    }

    private static String mcc$names(int[] colours) {
        StringBuilder out = new StringBuilder();
        for (int colour : colours) {
            String name = "customColor";
            for (int i = 0; i < ItemDye.DYE_COLORS.length; i++) if (ItemDye.DYE_COLORS[i] == colour) name = MCC$COLOURS[i];
            if (out.length() > 0) out.append(", ");
            out.append(I18n.translateToLocal("item.fireworksCharge." + name));
        }
        return out.toString();
    }

    /** 1.8: the second layer has the mean of the explosion's colours, grey without any. */
    @Override
    public int getColorFromItemStack(ItemStack stack, int renderPass) {
        if (renderPass != 1) return super.getColorFromItemStack(stack, renderPass);
        if (!(getExplosionTag(stack, "Colors") instanceof legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagIntArray tag)) return 9079434;
        int[] colours = tag.getIntArray();
        if (colours.length == 1) return colours[0];
        int r = 0, g = 0, b = 0;
        for (int c : colours) {
            r += (c & 16711680) >> 16;
            g += (c & 65280) >> 8;
            b += c & 255;
        }
        return colours.length == 0 ? 9079434 : r / colours.length << 16 | g / colours.length << 8 | b / colours.length; // (none: the original divided by zero)
    }
}
