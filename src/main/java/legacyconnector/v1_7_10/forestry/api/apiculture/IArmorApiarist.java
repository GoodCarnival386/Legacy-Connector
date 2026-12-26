// Hand-written: signatures from the Forestry 4.x API (tools/gen_forestry_api_1710.py skips it), the defaults serve implementers built against the API before it.
package legacyconnector.v1_7_10.forestry.api.apiculture;

public interface IArmorApiarist {
    /** Up to Forestry 3.x there was only the player's method. */
    default boolean protectEntity(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase p0, legacyconnector.v1_7_10.net.minecraft.item.ItemStack p1, java.lang.String p2, boolean p3) {
        return p0 instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player && protectPlayer(player, p1, p2, p3);
    }

    /** Deprecated in Forestry 4.x, which asks {@link #protectEntity}. */
    default boolean protectPlayer(legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer p0, legacyconnector.v1_7_10.net.minecraft.item.ItemStack p1, java.lang.String p2, boolean p3) { return false; }
}
