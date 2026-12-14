package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.Item;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Tabs1192;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.19.2 items took their creative tab from {@code Item.Properties.tab(...)}; 1.21.1 items do not keep their Properties. The tab a translated
 * 1.19.2 mod set on the properties ({@link Tabs1192#tab}) is passed to the item made from them here. Returns at once when no 1.19.2 mod set a tab.
 */
@Mixin(Item.class)
public abstract class ItemTab1192Mixin {
    @Inject(method = "<init>", at = @At("TAIL"), require = 0)
    private void legacyconnector$legacyTab(Item.Properties properties, CallbackInfo ci) {
        Tabs1192.onItemCreated((Item) (Object) this, properties);
    }
}
