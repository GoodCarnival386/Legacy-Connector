// Hand-written: signatures from the Forestry 4.x API (tools/gen_forestry_api_1710.py skips it), the defaults serve implementers built against the API before it.
package legacyconnector.v1_7_10.forestry.api.apiculture;

public interface IHiveFrame {
    legacyconnector.v1_7_10.net.minecraft.item.ItemStack frameUsed(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeHousing p0, legacyconnector.v1_7_10.net.minecraft.item.ItemStack p1, legacyconnector.v1_7_10.forestry.api.apiculture.IBee p2, int p3);

    /** Up to Forestry 3.x the frame was the modifier itself. */
    default legacyconnector.v1_7_10.forestry.api.apiculture.IBeeModifier getBeeModifier() {
        return org.kylebeep.legacyconnector.compat.forestry.OldFrameModifier.of(this);
    }

    default java.util.List getFrameTooltip() { return null; }
}
