package legacyconnector.v1_6_4.facade.forestry.api.apiculture;

/** Facade of the bridged Forestry API's {@code IBeeRoot} for 1.4.7 and 1.5.2 mods (1.4.7: {@code IBeeInterface}). See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class IBeeRoot {
    private IBeeRoot() {}

    public static boolean isBee(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.isMember(stack);
    }

    public static legacyconnector.v1_7_10.forestry.api.apiculture.IBee getBee(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self,
            legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return self.getMember(stack);
    }

    /** 1.5.2 named the player; the profile of the player of that name in the world, else the offline one. No name: the common tracker. */
    public static legacyconnector.v1_7_10.forestry.api.apiculture.IApiaristTracker getBreedingTracker(legacyconnector.v1_7_10.forestry.api.apiculture.IBeeRoot self,
            legacyconnector.v1_7_10.net.minecraft.world.World world, String player) {
        if (player == null) return self.getBreedingTracker(world, (com.mojang.authlib.GameProfile) null);
        var online = world == null ? null : world.getPlayerEntityByName(player);
        return self.getBreedingTracker(world, online != null ? online.getGameProfile() : legacyconnector.v1_6_4.forward.Forward164.profile(player));
    }
}
