package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.BookPages1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Until 1.20.4 {@code signBook} and {@code updateBookContents} wrote a book's pages with {@code updateBookPages(pages, text, stack)}, where mods change how a
 * page is written (another font for a book signed with a mod's ink). 1.21.1 fills the book's component in place. The put-back methods make the old call
 * right after that; a mod's hook on it moves there (S rows of {@code forward/1.20.1/mixin-targets.tsv}). Without one the book stays as the game wrote it.
 * Applied before mods' mixins.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 100)
public abstract class BookPagesLegacy1201Mixin {
    @Shadow
    public ServerPlayer player;

    @WrapOperation(method = "signBook", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;setItem(ILnet/minecraft/world/item/ItemStack;)V"))
    private void lc$signed(Inventory inventory, int slot, ItemStack book, Operation<Void> original, @Local(argsOnly = true) FilteredText title,
            @Local(argsOnly = true) List<FilteredText> pages) {
        original.call(inventory, slot, book);
        this.lc$signBook(title, pages, slot);
    }

    @WrapOperation(method = "updateBookContents", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;set(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object lc$written(ItemStack book, DataComponentType<Object> type, Object content, Operation<Object> original, @Local(argsOnly = true) List<FilteredText> pages,
            @Local(argsOnly = true) int slot) {
        Object before = original.call(book, type, content);
        this.lc$updateBookContents(pages, slot);
        return before;
    }

    @Unique
    public void lc$signBook(FilteredText title, List<FilteredText> pages, int slot) {
        this.updateBookPages(pages, BookPages1201.SIGNED, this.player.getInventory().getItem(slot));
    }

    @Unique
    public void lc$updateBookContents(List<FilteredText> pages, int slot) {
        this.updateBookPages(pages, BookPages1201.WRITTEN, this.player.getInventory().getItem(slot));
    }

    @Unique
    public void updateBookPages(List<FilteredText> pages, UnaryOperator<String> text, ItemStack book) {
        BookPages1201.rewrite(pages, text, book, this.player.isTextFilteringEnabled());
    }
}
