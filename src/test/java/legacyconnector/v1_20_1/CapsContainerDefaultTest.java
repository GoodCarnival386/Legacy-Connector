package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Forge's {@code BaseContainerBlockEntity.getCapability} answered items with an unsided wrapper; {@code BlockEntity.getCapability} below it did not. A
 * super call naming {@code BlockEntity} (a mixin that gives a mod's container its own faces) must not get the wrapper, every other lookup does.
 */
class CapsContainerDefaultTest {
    private static BlockEntityType<Box> boxType;

    static final class Box extends BaseContainerBlockEntity {
        private NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);

        Box(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            super(boxType, pos, state);
        }

        @Override
        protected Component getDefaultName() {
            return Component.literal("box");
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return null;
        }

        @Override
        public int getContainerSize() {
            return items.size();
        }
    }

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        ((net.minecraft.core.MappedRegistry<?>) BuiltInRegistries.BLOCK_ENTITY_TYPE).unfreeze();
        // the type stays in the registry for the tests after this one: on a block none of them asks about
        boxType = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("capsdefaulttest", "box"),
                BlockEntityType.Builder.of(Box::new, Blocks.BARRIER).build(null));
    }

    @Test
    void onlyASuperCallNamingBlockEntitySkipsTheUnsidedWrapper() {
        Box box = new Box(BlockPos.ZERO, Blocks.BARRIER.defaultBlockState());
        Class<?> wrapper = net.neoforged.neoforge.items.wrapper.InvWrapper.class;
        assertInstanceOf(wrapper, Caps1201.superGetCapability(box, ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null));
        assertInstanceOf(wrapper, Caps1201.blockEntityGetCapability(box, ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null));
        assertFalse(Caps1201.superBlockEntityGetCapability(box, ForgeCapabilities.ITEM_HANDLER, null).isPresent());
    }
}
